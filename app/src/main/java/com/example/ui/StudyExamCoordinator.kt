package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.ai.ExamQuestionMode
import com.example.ai.MockExamQuestion
import com.example.ai.MockExamQuestionType
import com.example.ai.QuizDifficultyAr
import com.example.ai.StudyExamAiService
import com.example.data.ErrorNoteEntity
import com.example.data.ExamAttemptEntity
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonDifficulty
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.MockExamDraftEntity
import com.example.data.PdfToolsHelper
import com.example.data.StudyRepository
import com.example.data.SubjectFileEntity
import com.example.data.YouTubePlaylistHelper
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "StudyExamCoordinator"

class StudyExamCoordinator(
  private val repository: StudyRepository,
  private val scope: CoroutineScope,
  private val onMessage: (String) -> Unit,
  private val appContext: Context? = null,
) {
  private val examAiService = StudyExamAiService()

  private val _photoSolverState = MutableStateFlow<PhotoSolverUiState>(PhotoSolverUiState.Idle)
  val photoSolverState: StateFlow<PhotoSolverUiState> = _photoSolverState.asStateFlow()

  private val _mockExamState = MutableStateFlow<MockExamUiState>(MockExamUiState.Setup)
  val mockExamState: StateFlow<MockExamUiState> = _mockExamState.asStateFlow()

  private val _youtubeState = MutableStateFlow<YouTubeImportUiState>(YouTubeImportUiState.Idle)
  val youtubeState: StateFlow<YouTubeImportUiState> = _youtubeState.asStateFlow()

  private var photoJob: Job? = null
  private var examJob: Job? = null
  private var examTimerJob: Job? = null
  private var ytJob: Job? = null
  private var examDeadlineWallMillis: Long = 0L
  private var activeExamSubjectName: String = ""

  private fun checkOnlineOrThrow(contextOverride: Context? = null) {
    val ctx = (contextOverride ?: appContext)?.applicationContext ?: return
    if (!YouTubePlaylistHelper.isNetworkAvailable(ctx)) {
      throw IllegalStateException("لا يوجد اتصال بالإنترنت حالياً. تحقق من الشبكة وحاول مجدداً.")
    }
  }

  fun resetPhotoSolver() {
    photoJob?.cancel()
    _photoSolverState.value = PhotoSolverUiState.Idle
  }

  fun solvePhotoProblem(
    context: Context,
    subjectName: String,
    imageUri: Uri,
    checkMySolution: Boolean,
    studentNote: String,
  ) {
    photoJob?.cancel()
    photoJob =
      scope.launch {
        _photoSolverState.value =
          PhotoSolverUiState.Loading(
            if (checkMySolution) "جاري فحص خطوات حلك ومراجعتها..."
            else "جاري قراءة المسألة وإعداد الحل المفصل..."
          )
        try {
          checkOnlineOrThrow(context)
          val bitmap =
            PdfToolsHelper.loadBitmapForAi(context.applicationContext, imageUri)
              ?: throw IllegalStateException("تعذر قراءة الصورة المحددة")
          val fullText =
            examAiService.solveOrGradePhotoProblemStream(
              subjectName = subjectName,
              bitmap = bitmap,
              checkMySolution = checkMySolution,
              studentNote = studentNote,
            ) { partial ->
              _photoSolverState.value =
                PhotoSolverUiState.Streaming(text = partial, checkMySolution = checkMySolution)
            }
          _photoSolverState.value =
            PhotoSolverUiState.Success(text = fullText, checkMySolution = checkMySolution)
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "Photo solver timed out", e)
          _photoSolverState.value =
            PhotoSolverUiState.Error("استغرق تحليل الصورة وقتاً طويلاً. جرّب صورة أوضح.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Photo solver failed", e)
          _photoSolverState.value =
            PhotoSolverUiState.Error(e.localizedMessage ?: "تعذر تحليل الصورة حالياً.")
        }
      }
  }

  fun savePhotoNoteToErrorLog(subjectId: Long, questionHint: String, solutionText: String) {
    scope.launch {
      val q = questionHint.trim().ifEmpty { "مسألة مصوّرة من الكراسة" }
      repository.addErrorNote(
        subjectId = subjectId,
        question = q,
        wrongAnswer = "راجع خطوة الحل المصححة",
        correctAnswer = solutionText.take(400),
        explanation = "تم الحفظ من مصحح المسائل بالصورة",
        sourceTitle = "مصحح المسائل بالصورة",
      )
      onMessage("تم حفظ المسألة وحلها في دفتر أخطائك ✓")
    }
  }

  fun resetMockExam() {
    examJob?.cancel()
    examTimerJob?.cancel()
    examDeadlineWallMillis = 0L
    _mockExamState.value = MockExamUiState.Setup
  }

  fun discardSavedExamDraft() {
    resetMockExam()
    scope.launch { repository.clearMockExamDraft() }
  }

  fun startMockExam(
    subjectName: String,
    files: List<SubjectFileEntity>,
    questionCount: Int,
    durationMinutes: Int,
    mode: ExamQuestionMode,
    difficulty: QuizDifficultyAr,
    subjectId: Long = files.firstOrNull()?.subjectId ?: 0L,
    onSubmitAutoOnTimeout: (List<Int?>, List<String>) -> Unit = { _, _ -> },
  ) {
    examJob?.cancel()
    examTimerJob?.cancel()
    activeExamSubjectName = subjectName
    examJob =
      scope.launch {
        _mockExamState.value =
          MockExamUiState.Loading("جاري إعداد بروفة الامتحان من ${files.size} ملازم...")
        try {
          checkOnlineOrThrow()
          val questions =
            examAiService.generateMockExam(
              subjectName = subjectName,
              files = files,
              questionCount = questionCount,
              mode = mode,
              difficulty = difficulty,
            )
          val mins = durationMinutes.coerceIn(5, 120)
          val totalSeconds = mins * 60
          val deadline = System.currentTimeMillis() + totalSeconds * 1000L
          examDeadlineWallMillis = deadline
          val examTitle =
            if (files.size == 1) files.first().title else "بروفة شاملة (${files.size} ملازم)"
          val activeState =
            MockExamUiState.Active(
              subjectId = subjectId,
              examTitle = examTitle,
              mode = mode,
              difficulty = difficulty,
              totalSeconds = totalSeconds,
              remainingSeconds = totalSeconds,
              durationMinutes = mins,
              questions = questions,
            )
          _mockExamState.value = activeState
          persistActiveExamDraft(activeState, subjectName, deadline)
          startExamCountdown(subjectName, deadline, onSubmitAutoOnTimeout)
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "Mock exam generation timed out", e)
          _mockExamState.value =
            MockExamUiState.Error("انتهت مهلة تجهيز الامتحان. جرب اختيار ملزمة أو أسئلة أقل.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Mock exam generation failed", e)
          _mockExamState.value =
            MockExamUiState.Error(e.localizedMessage ?: "تعذر إنشاء بروفة الامتحان.")
        }
      }
  }

  fun resumeSavedExamDraft(
    draft: MockExamDraftEntity,
    onSubmitAutoOnTimeout: (List<Int?>, List<String>) -> Unit = { _, _ -> },
  ) {
    examJob?.cancel()
    examTimerJob?.cancel()
    activeExamSubjectName = draft.subjectName
    runCatching {
      val questions = decodeQuestionsJson(draft.questionsJson)
      if (questions.isEmpty()) throw IllegalStateException("مسودة الامتحان غير مكتملة")
      val mcq = decodeMcqJson(draft.mcqSelectionsJson, questions.size)
      val essays = decodeEssaysJson(draft.essayTextsJson, questions.size)
      val mode = ExamQuestionMode.entries.firstOrNull { it.name == draft.mode } ?: ExamQuestionMode.MIXED
      val diff = QuizDifficultyAr.entries.firstOrNull { it.name == draft.difficulty } ?: QuizDifficultyAr.MEDIUM
      val remSecs = ((draft.deadlineWallMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
      examDeadlineWallMillis = draft.deadlineWallMillis
      val activeState =
        MockExamUiState.Active(
          subjectId = draft.subjectId,
          examTitle = draft.examTitle,
          mode = mode,
          difficulty = diff,
          totalSeconds = draft.totalSeconds,
          remainingSeconds = remSecs,
          durationMinutes = (draft.totalSeconds / 60).coerceAtLeast(1),
          questions = questions,
          mcqSelections = mcq,
          essayTexts = essays,
        )
      _mockExamState.value = activeState
      if (remSecs == 0) {
        onMessage("انتهى وقت الامتحان المحفوظ! جاري التصحيح الآن...")
        submitMockExam(draft.subjectName, mcq, essays)
      } else {
        startExamCountdown(draft.subjectName, draft.deadlineWallMillis, onSubmitAutoOnTimeout)
      }
    }.onFailure {
      Log.e(TAG, "Failed to resume exam draft", it)
      scope.launch { repository.clearMockExamDraft() }
      onMessage("تعذر استكمال المسودة السابقة")
    }
  }

  fun selectExamMcqOption(questionIndex: Int, optionIndex: Int) {
    var updated: MockExamUiState.Active? = null
    _mockExamState.update { state ->
      if (state !is MockExamUiState.Active || questionIndex !in state.mcqSelections.indices) {
        state
      } else {
        val next = state.mcqSelections.toMutableList().apply { set(questionIndex, optionIndex) }
        state.copy(mcqSelections = next).also { updated = it }
      }
    }
    updated?.let { active ->
      scope.launch { persistActiveExamDraft(active, activeExamSubjectName, examDeadlineWallMillis) }
    }
  }

  fun updateExamEssayAnswer(questionIndex: Int, text: String) {
    var updated: MockExamUiState.Active? = null
    _mockExamState.update { state ->
      if (state !is MockExamUiState.Active || questionIndex !in state.essayTexts.indices) {
        state
      } else {
        val next = state.essayTexts.toMutableList().apply { set(questionIndex, text) }
        state.copy(essayTexts = next).also { updated = it }
      }
    }
    updated?.let { active ->
      scope.launch { persistActiveExamDraft(active, activeExamSubjectName, examDeadlineWallMillis) }
    }
  }

  private fun startExamCountdown(
    subjectName: String,
    deadlineWallMillis: Long,
    onTimeout: (List<Int?>, List<String>) -> Unit,
  ) {
    examTimerJob?.cancel()
    examTimerJob =
      scope.launch {
        while (true) {
          val current = _mockExamState.value
          if (current !is MockExamUiState.Active) break
          val rem = ((deadlineWallMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
          _mockExamState.update { state ->
            if (state is MockExamUiState.Active && state.remainingSeconds != rem) {
              state.copy(remainingSeconds = rem)
            } else {
              state
            }
          }
          if (rem == 0) {
            onMessage("انتهى وقت الامتحان! جاري التصحيح تلقائياً...")
            val latest = (_mockExamState.value as? MockExamUiState.Active) ?: current
            onTimeout(latest.mcqSelections, latest.essayTexts)
            submitMockExam(subjectName, latest.mcqSelections, latest.essayTexts)
            break
          }
          delay(500L)
        }
      }
  }

  fun submitMockExam(
    subjectName: String,
    mcqSelections: List<Int?>,
    essayTexts: List<String>,
  ) {
    val active = _mockExamState.value as? MockExamUiState.Active ?: return
    val finalMcq = if (mcqSelections.isEmpty()) active.mcqSelections else mcqSelections
    val finalEssay = if (essayTexts.isEmpty()) active.essayTexts else essayTexts
    examTimerJob?.cancel()
    examJob?.cancel()
    examJob =
      scope.launch {
        val essayInputs =
          active.questions.mapIndexedNotNull { index, q ->
            if (q.type == MockExamQuestionType.ESSAY) {
              Triple(index, q, finalEssay.getOrNull(index).orEmpty())
            } else null
          }

        val gradeMap =
          if (essayInputs.isNotEmpty()) {
            _mockExamState.value =
              MockExamUiState.Grading("جاري تصحيح الأسئلة المقالية بالذكاء الاصطناعي...")
            try {
              checkOnlineOrThrow()
              examAiService.gradeWrittenExamAnswers(subjectName, essayInputs).associateBy { it.index }
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              Log.e(TAG, "Essay grading failed", e)
              _mockExamState.value =
                MockExamUiState.Error(e.localizedMessage ?: "تعذر تصحيح الأسئلة المقالية.")
              return@launch
            }
          } else emptyMap()

        var earnedPoints = 0.0
        var maxPoints = 0.0
        var correctCount = 0
        val weakTopics = mutableListOf<String>()
        active.questions.forEachIndexed { idx, q ->
          if (q.type == MockExamQuestionType.MCQ) {
            maxPoints += 10.0
            if (finalMcq.getOrNull(idx) == q.correctIndex) {
              earnedPoints += 10.0
              correctCount++
            } else {
              weakTopics.add(q.question.take(60))
            }
          } else {
            maxPoints += 10.0
            val pts = gradeMap[idx]?.scoreOutOf10 ?: 0
            earnedPoints += pts.toDouble()
            if (pts >= 6) correctCount++ else weakTopics.add(q.question.take(60))
          }
        }
        val scorePercent =
          if (maxPoints == 0.0) 0 else ((earnedPoints / maxPoints) * 100.0).roundToInt().coerceIn(0, 100)

        if (active.subjectId > 0L) {
          val elapsedMins = ((active.totalSeconds - active.remainingSeconds) / 60).coerceAtLeast(1)
          repository.recordExamAttempt(
            ExamAttemptEntity(
              subjectId = active.subjectId,
              examTitle = active.examTitle,
              scorePercent = scorePercent,
              totalQuestions = active.questions.size,
              correctCount = correctCount,
              durationMinutes = elapsedMins,
              weakTopicsNote = weakTopics.take(3).joinToString(" • "),
            )
          )
        }
        repository.clearMockExamDraft()
        examDeadlineWallMillis = 0L

        _mockExamState.value =
          MockExamUiState.Finished(
            subjectId = active.subjectId,
            examTitle = active.examTitle,
            questions = active.questions,
            mcqSelections = finalMcq,
            essayTexts = finalEssay,
            essayGrades = gradeMap,
            scorePercent = scorePercent,
          )
      }
  }

  fun saveFinishedExamMistakes(subjectId: Long) {
    val finished = _mockExamState.value as? MockExamUiState.Finished ?: return
    val targetSubjectId = if (subjectId > 0L) subjectId else finished.subjectId
    if (targetSubjectId <= 0L) return
    scope.launch {
      val toSave = mutableListOf<ErrorNoteEntity>()
      finished.questions.forEachIndexed { idx, q ->
        if (q.type == MockExamQuestionType.MCQ) {
          val chosen = finished.mcqSelections.getOrNull(idx)
          if (chosen != q.correctIndex) {
            toSave.add(
              ErrorNoteEntity(
                subjectId = targetSubjectId,
                question = q.question,
                wrongAnswer = chosen?.let { q.options.getOrNull(it) }.orEmpty().ifBlank { "لم تُحل" },
                correctAnswer = q.options.getOrNull(q.correctIndex).orEmpty(),
                explanation = q.explanation,
                sourceTitle = finished.examTitle,
              )
            )
          }
        } else {
          val grade = finished.essayGrades[idx]
          if (grade == null || grade.isWeak) {
            toSave.add(
              ErrorNoteEntity(
                subjectId = targetSubjectId,
                question = q.question,
                wrongAnswer =
                  finished.essayTexts.getOrNull(idx).orEmpty().ifBlank { "لم تُكتب إجابة" },
                correctAnswer = q.modelAnswer,
                explanation = grade?.feedback ?: q.explanation,
                sourceTitle = finished.examTitle,
              )
            )
          }
        }
      }
      if (toSave.isEmpty()) {
        onMessage("عاش! إجاباتك كلها ممتازة ومفيش أخطاء تتحفظ")
      } else {
        val count = repository.addErrorNotesBatch(toSave)
        onMessage("تم حفظ $count أخطاء في دفتر أخطائك للمراجعة ✓")
      }
    }
  }

  fun resetYouTubeImport() {
    ytJob?.cancel()
    _youtubeState.value = YouTubeImportUiState.Idle
  }

  fun fetchYouTubeVideos(rawUrl: String) {
    ytJob?.cancel()
    ytJob =
      scope.launch {
        _youtubeState.value = YouTubeImportUiState.Loading
        try {
          checkOnlineOrThrow()
          val videos = YouTubePlaylistHelper.fetchFromYouTubeUrl(rawUrl)
          _youtubeState.value = YouTubeImportUiState.Ready(videos)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "YouTube import failed", e)
          _youtubeState.value =
            YouTubeImportUiState.Error(e.localizedMessage ?: "تعذر جلب الفيديوهات من هذا الرابط")
        }
      }
  }

  fun fetchChannelVideos(channelIdOrUrl: String) {
    ytJob?.cancel()
    ytJob =
      scope.launch {
        _youtubeState.value = YouTubeImportUiState.Loading
        try {
          checkOnlineOrThrow()
          val videos =
            if (channelIdOrUrl.startsWith("UC")) {
              YouTubePlaylistHelper.fetchChannelVideosById(channelIdOrUrl)
            } else {
              YouTubePlaylistHelper.fetchFromYouTubeUrl(channelIdOrUrl)
            }
          _youtubeState.value = YouTubeImportUiState.Ready(videos)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Curated channel fetch failed", e)
          _youtubeState.value =
            YouTubeImportUiState.Error(e.localizedMessage ?: "تعذر تحميل فيديوهات القناة حالياً")
        }
      }
  }

  fun importYouTubeVideosAsLessons(subjectId: Long, videos: List<FetchedYouTubeVideo>) {
    if (videos.isEmpty()) return
    scope.launch {
      var added = 0
      videos.forEach { vid ->
        val id =
          repository.addLesson(
            subjectId = subjectId,
            title = vid.title,
            notes = if (vid.author.isNotBlank()) "قناة: ${vid.author}" else "فيديو شرح مجاني",
            resourceUrl = vid.url,
            pageRef = "فيديو يوتيوب",
            status = LessonStatus.BACKLOG,
            priority = LessonPriority.MEDIUM,
            difficulty = LessonDifficulty.MODERATE,
            estimatedMinutes = 35,
          )
        if (id != null) added++
      }
      _youtubeState.value = YouTubeImportUiState.Idle
      onMessage("تم استيراد $added فيديوهات كدروس في المادة ✓")
    }
  }

  suspend fun streamFormulaSheet(
    subjectName: String,
    file: SubjectFileEntity,
    onPartial: (String) -> Unit,
  ): String {
    checkOnlineOrThrow()
    return examAiService.extractFormulaSheetStream(
      subjectName = subjectName,
      fileTitle = file.title,
      filePath = file.filePath,
      onPartialText = onPartial,
    )
  }

  fun cancelAll() {
    photoJob?.cancel()
    examJob?.cancel()
    examTimerJob?.cancel()
    ytJob?.cancel()
  }

  private suspend fun persistActiveExamDraft(
    active: MockExamUiState.Active,
    subjectName: String,
    deadlineWallMillis: Long,
  ) {
    val qArr =
      JSONArray().apply {
        active.questions.forEach { q ->
          put(
            JSONObject().apply {
              put("type", q.type.name)
              put("question", q.question)
              put("options", JSONArray(q.options))
              put("correctIndex", q.correctIndex)
              put("modelAnswer", q.modelAnswer)
              put("explanation", q.explanation)
            }
          )
        }
      }
    val mcqArr = JSONArray().apply { active.mcqSelections.forEach { put(it ?: -1) } }
    val essayArr = JSONArray(active.essayTexts)
    repository.saveMockExamDraft(
      MockExamDraftEntity(
        subjectId = active.subjectId,
        subjectName = subjectName,
        examTitle = active.examTitle,
        mode = active.mode.name,
        difficulty = active.difficulty.name,
        totalSeconds = active.totalSeconds,
        deadlineWallMillis = deadlineWallMillis,
        questionsJson = qArr.toString(),
        mcqSelectionsJson = mcqArr.toString(),
        essayTextsJson = essayArr.toString(),
      )
    )
  }

  private fun decodeQuestionsJson(json: String): List<MockExamQuestion> {
    val arr = JSONArray(json)
    return (0 until arr.length()).map { i ->
      val obj = arr.getJSONObject(i)
      val optsArr = obj.optJSONArray("options") ?: JSONArray()
      val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
      MockExamQuestion(
        type =
          if (obj.optString("type") == MockExamQuestionType.ESSAY.name) {
            MockExamQuestionType.ESSAY
          } else {
            MockExamQuestionType.MCQ
          },
        question = obj.getString("question"),
        options = opts,
        correctIndex = obj.optInt("correctIndex", 0),
        modelAnswer = obj.optString("modelAnswer", ""),
        explanation = obj.optString("explanation", ""),
      )
    }
  }

  private fun decodeMcqJson(json: String, size: Int): List<Int?> {
    val arr = runCatching { JSONArray(json) }.getOrNull() ?: return List(size) { null }
    return (0 until size).map { i ->
      val v = arr.optInt(i, -1)
      if (v >= 0) v else null
    }
  }

  private fun decodeEssaysJson(json: String, size: Int): List<String> {
    val arr = runCatching { JSONArray(json) }.getOrNull() ?: return List(size) { "" }
    return (0 until size).map { i -> arr.optString(i, "") }
  }
}
