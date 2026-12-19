package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import com.example.ai.DorryExplanationStyle
import com.example.ai.QuizDifficultyAr
import com.example.ai.StudyAiService
import com.example.ai.TutorHistoryTurn
import com.example.data.AiTutorLevel
import com.example.data.StudyRepository
import com.example.data.SubjectFileEntity
import com.example.data.YouTubePlaylistHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveTutorStream(
  val subjectId: Long?,
  val message: TutorChatMessage,
)

class StudyAiCoordinator(
  private val repository: StudyRepository,
  private val scope: CoroutineScope,
  private val examCoordinator: StudyExamCoordinator,
  private val appContext: Context? = null,
) {
  private val aiService = StudyAiService()

  private val _aiState = MutableStateFlow<AiAssistantUiState>(AiAssistantUiState.Idle)
  val aiState: StateFlow<AiAssistantUiState> = _aiState.asStateFlow()

  private val _streamingTutor = MutableStateFlow<LiveTutorStream?>(null)
  val streamingTutor: StateFlow<LiveTutorStream?> = _streamingTutor.asStateFlow()

  private val _isTutorReplying = MutableStateFlow(false)
  val isTutorReplying: StateFlow<Boolean> = _isTutorReplying.asStateFlow()

  private val _tutorErrorMessage = MutableStateFlow<String?>(null)
  val tutorErrorMessage: StateFlow<String?> = _tutorErrorMessage.asStateFlow()

  private val _pageAiState = MutableStateFlow<PageAiExplanationState>(PageAiExplanationState.Idle)
  val pageAiState: StateFlow<PageAiExplanationState> = _pageAiState.asStateFlow()

  private var aiJob: Job? = null
  private var chatJob: Job? = null
  private var pageAiJob: Job? = null

  private fun checkOnlineOrThrow(contextOverride: Context? = null) {
    val ctx = (contextOverride ?: appContext)?.applicationContext ?: return
    if (!YouTubePlaylistHelper.isNetworkAvailable(ctx)) {
      throw IllegalStateException("لا يوجد اتصال بالإنترنت حالياً. تحقق من الشبكة وحاول مجدداً.")
    }
  }

  fun resetAiState() {
    aiJob?.cancel()
    _aiState.value = AiAssistantUiState.Idle
  }

  fun onFileDeleted(fileId: Long) {
    val currentAi = _aiState.value
    val currentFileId =
      when (currentAi) {
        is AiAssistantUiState.StreamingSummary -> currentAi.fileId
        is AiAssistantUiState.SummaryReady -> currentAi.fileId
        is AiAssistantUiState.QuizReady -> currentAi.fileId
        is AiAssistantUiState.ExtractReady -> currentAi.fileId
        else -> null
      }
    if (currentFileId == fileId) _aiState.value = AiAssistantUiState.Idle
  }

  fun explainHandoutWithAi(
    subjectName: String,
    file: SubjectFileEntity,
    tutorLevel: AiTutorLevel,
    customQuestion: String? = null,
  ) {
    aiJob?.cancel()
    aiJob =
      scope.launch {
        _aiState.value = AiAssistantUiState.Loading("جاري قراءة الملزمة وتحضير الشرح...")
        try {
          checkOnlineOrThrow()
          val fullText =
            aiService.explainAndSummarizeStream(
              subjectName = subjectName,
              fileTitle = file.title,
              filePath = file.filePath,
              customQuestion = customQuestion,
              tutorLevel = tutorLevel,
            ) { partial ->
              _aiState.value = AiAssistantUiState.StreamingSummary(file.id, file.title, partial)
            }
          if (customQuestion.isNullOrBlank()) repository.saveFileSummary(file.id, fullText)
          _aiState.value = AiAssistantUiState.SummaryReady(file.id, file.title, fullText)
        } catch (e: TimeoutCancellationException) {
          _aiState.value =
            AiAssistantUiState.Error("استغرق التحليل وقتاً أطول من المعتاد. جرب قص صفحات أقل أو أعد المحاولة.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _aiState.value =
            AiAssistantUiState.Error(e.localizedMessage ?: "حدث خطأ أثناء الاتصال بالمساعد الذكي.")
        }
      }
  }

  fun clearTutorError() {
    _tutorErrorMessage.value = null
  }

  fun askTutorChat(
    context: Context,
    subjectId: Long?,
    subjectName: String,
    question: String,
    tutorLevel: AiTutorLevel,
    file: SubjectFileEntity? = null,
    history: List<TutorHistoryTurn> = emptyList(),
    styleHint: DorryExplanationStyle = DorryExplanationStyle.fromKey(null, tutorLevel),
    onFailureRestoreDraft: ((String) -> Unit)? = null,
  ) {
    val q = question.trim()
    if (q.isEmpty() || _isTutorReplying.value) return
    chatJob?.cancel()
    _tutorErrorMessage.value = null
    _isTutorReplying.value = true
    val streamId = System.currentTimeMillis()
    _streamingTutor.value =
      LiveTutorStream(
        subjectId = subjectId,
        message = TutorChatMessage(streamId, isFromStudent = false, text = "دُرّي يفكر الآن...", fileTitle = file?.title),
      )

    chatJob =
      scope.launch {
        try {
          checkOnlineOrThrow(context)
          repository.addTutorMessage(subjectId, "USER", q, file?.title.orEmpty())
          val reply =
            aiService.answerTutorChatStream(
              subjectName = subjectName,
              tutorLevel = tutorLevel,
              question = q,
              file = file,
              history = history,
              styleHint = styleHint,
            ) { partial ->
              _streamingTutor.value =
                LiveTutorStream(
                  subjectId = subjectId,
                  message = TutorChatMessage(streamId, isFromStudent = false, text = partial, fileTitle = file?.title),
                )
            }
          _streamingTutor.value = null
          repository.addTutorMessage(subjectId, "MODEL", reply, file?.title.orEmpty())
        } catch (e: CancellationException) {
          _streamingTutor.value = null
          throw e
        } catch (e: Exception) {
          _streamingTutor.value = null
          val msg = "تعذر الرد الآن: ${e.localizedMessage ?: "تأكد من الاتصال بالإنترنت ثم أعد المحاولة"}"
          _tutorErrorMessage.value = msg
          onFailureRestoreDraft?.invoke(q)
        } finally {
          _isTutorReplying.value = false
        }
      }
  }

  fun clearTutorChat(subjectId: Long?) {
    chatJob?.cancel()
    _streamingTutor.value = null
    _isTutorReplying.value = false
    _tutorErrorMessage.value = null
    scope.launch { repository.clearTutorMessages(subjectId) }
  }

  fun generateQuizFromHandout(
    subjectName: String,
    file: SubjectFileEntity,
    questionCount: Int,
    difficulty: QuizDifficultyAr,
  ) {
    aiJob?.cancel()
    aiJob =
      scope.launch {
        _aiState.value = AiAssistantUiState.Loading("جاري إعداد امتحان من ${file.title}...")
        try {
          checkOnlineOrThrow()
          val questions =
            aiService.generateQuiz(subjectName, file.title, file.filePath, questionCount, difficulty)
          _aiState.value = AiAssistantUiState.QuizReady(file.id, file.title, difficulty, questions)
        } catch (e: TimeoutCancellationException) {
          _aiState.value = AiAssistantUiState.Error("انتهت مهلة إنشاء الامتحان. حاول مرة أخرى.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _aiState.value =
            AiAssistantUiState.Error(e.localizedMessage ?: "تعذر إنشاء الامتحان من هذه الملزمة.")
        }
      }
  }

  fun extractStudyPackFromHandout(subjectName: String, file: SubjectFileEntity) {
    aiJob?.cancel()
    aiJob =
      scope.launch {
        _aiState.value = AiAssistantUiState.Loading("جاري استخراج الدروس وبطاقات المراجعة...")
        try {
          checkOnlineOrThrow()
          val pack = aiService.extractStudyPack(subjectName, file.title, file.filePath)
          _aiState.value = AiAssistantUiState.ExtractReady(file.id, file.title, pack)
        } catch (e: TimeoutCancellationException) {
          _aiState.value = AiAssistantUiState.Error("انتهت مهلة استخراج الدروس. حاول مرة أخرى.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _aiState.value =
            AiAssistantUiState.Error(e.localizedMessage ?: "تعذر استخراج الدروس من الملزمة.")
        }
      }
  }

  fun extractFormulaSheetWithAi(subjectName: String, file: SubjectFileEntity) {
    aiJob?.cancel()
    aiJob =
      scope.launch {
        _aiState.value = AiAssistantUiState.Loading("جاري استخراج ورقة القوانين والتعريفات...")
        try {
          val text =
            examCoordinator.streamFormulaSheet(subjectName, file) { partial ->
              _aiState.value =
                AiAssistantUiState.StreamingSummary(file.id, "قوانين: ${file.title}", partial)
            }
          _aiState.value = AiAssistantUiState.SummaryReady(file.id, "قوانين: ${file.title}", text)
        } catch (e: TimeoutCancellationException) {
          _aiState.value = AiAssistantUiState.Error("انتهت مهلة استخراج القوانين. حاول مرة أخرى.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _aiState.value =
            AiAssistantUiState.Error(e.localizedMessage ?: "تعذر استخراج ورقة القوانين.")
        }
      }
  }

  fun explainPdfPageBitmap(
    subjectName: String,
    fileTitle: String,
    pageNumber: Int,
    pageBitmap: Bitmap,
    tutorLevel: AiTutorLevel,
    customQuestion: String? = null,
  ) {
    pageAiJob?.cancel()
    pageAiJob =
      scope.launch {
        _pageAiState.value = PageAiExplanationState.Loading(pageNumber)
        try {
          checkOnlineOrThrow()
          val fullText =
            aiService.explainPdfPageBitmapStream(
              subjectName = subjectName,
              fileTitle = fileTitle,
              pageNumber = pageNumber,
              pageBitmap = pageBitmap,
              customQuestion = customQuestion,
              tutorLevel = tutorLevel,
            ) { partial ->
              _pageAiState.value = PageAiExplanationState.Streaming(pageNumber, partial)
            }
          _pageAiState.value = PageAiExplanationState.Success(pageNumber, fullText)
        } catch (e: TimeoutCancellationException) {
          _pageAiState.value =
            PageAiExplanationState.Error(pageNumber, "انتهت مهلة شرح الصفحة. حاول مرة أخرى.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _pageAiState.value =
            PageAiExplanationState.Error(pageNumber, e.localizedMessage ?: "تعذر شرح هذه الصفحة.")
        }
      }
  }

  fun resetPageAi() {
    pageAiJob?.cancel()
    _pageAiState.value = PageAiExplanationState.Idle
  }

  fun cancelAll() {
    aiJob?.cancel()
    chatJob?.cancel()
    pageAiJob?.cancel()
  }
}
