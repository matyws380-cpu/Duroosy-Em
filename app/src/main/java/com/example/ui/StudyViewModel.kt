package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.DorryExplanationStyle
import com.example.ai.ExamQuestionMode
import com.example.ai.ExtractedStudyPack
import com.example.ai.GeneratedQuizQuestion
import com.example.ai.QuizDifficultyAr
import com.example.ai.TutorHistoryTurn
import com.example.curriculum.CurriculumProgressStore
import com.example.curriculum.LessonStudyStatus
import com.example.curriculum.StudentCurriculumProgress
import com.example.data.AiTutorLevel
import com.example.data.AppLanguage
import com.example.data.AppNotificationEntity
import com.example.data.AppStorageUsage
import com.example.data.AppThemeStyle
import com.example.data.BacTrack
import com.example.data.BackupManager
import com.example.data.ChecklistStep
import com.example.data.DarkModePreference
import com.example.data.DuroosyDatabase
import com.example.data.EducationCountry
import com.example.data.ErrorNoteEntity
import com.example.data.ExamAttemptEntity
import com.example.data.FetchedYouTubeVideo
import com.example.data.FlashcardEntity
import com.example.data.LessonDifficulty
import com.example.data.LessonEntity
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.MemorizationItemEntity
import com.example.data.MockExamDraftEntity
import com.example.data.PdfBookmarkEntity
import com.example.data.PdfExportHelper
import com.example.data.PdfToolsHelper
import com.example.data.ReflectionNoteEntity
import com.example.data.SpacedReviewRating
import com.example.data.StudyPreferencesRepository
import com.example.data.StudyRepository
import com.example.data.StudySessionEntity
import com.example.data.StudyStage
import com.example.data.StudyUserPreferences
import com.example.data.StudyWeekDay
import com.example.data.SubjectEntity
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.data.TutorChatMessageEntity
import com.example.data.UiDensityMode
import com.example.data.WeeklyClassEntity
import com.example.data.WeeklyClassWithSubject
import com.example.notifications.StudyReminderScheduler
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class NavAndFilterState(
  val activeTab: BottomTab = BottomTab.HOME,
  val overlayRoute: AppOverlayRoute = AppOverlayRoute.NONE,
  val readingFile: SubjectFileEntity? = null,
  val activeCurriculumPdfAssetId: String? = null,
  val returnToPdfLibraryAfterReader: Boolean = false,
  val pdfReaderReturnRoute: AppOverlayRoute? = null,
  val pdfReaderInitialPage1Based: Int? = null,
  val pdfLibraryReturnRoute: AppOverlayRoute = AppOverlayRoute.NONE,
  val lessonReturnRoute: AppOverlayRoute = AppOverlayRoute.CURRICULUM_BROWSER,
  val activeCurriculumLessonId: String? = null,
  val activePdfSubjectFilter: String? = null,
  val videosSubjectId: Long? = null,
  val videosSearchQuery: String = "",
  val selectedSubjectId: Long? = null,
  val flashcardsSubjectId: Long? = null,
  val assistantSubjectId: Long? = null,
  val errorLogSubjectId: Long? = null,
  val photoSolverSubjectId: Long? = null,
  val mockExamSubjectId: Long? = null,
  val showExamRescue: Boolean = false,
  val examRescueSubjectId: Long? = null,
  val selectedScheduleDay: StudyWeekDay = StudyWeekDay.today(),
  val subjectLessonFilter: SubjectLessonFilter = SubjectLessonFilter.PENDING,
  val backlogSearchQuery: String = "",
  val backlogSubjectFilterId: Long? = null,
  val backlogPriorityFilter: LessonPriority? = null,
  val backlogReviewOnly: Boolean = false,
  val isProcessingFile: Boolean = false,
  val message: String? = null,
)

private data class CoreRecordsBundle(
  val subjects: List<SubjectWithLessons>,
  val allLessons: List<LessonWithSubject>,
  val weeklyClasses: List<WeeklyClassWithSubject>,
  val flashcards: List<FlashcardEntity>,
  val files: List<SubjectFileEntity>,
)

private data class ActivityRecordsBundle(
  val errorNotes: List<ErrorNoteEntity>,
  val examAttempts: List<ExamAttemptEntity>,
  val studySessions: List<StudySessionEntity>,
  val preferences: StudyUserPreferences,
)

private data class V4MetaBundle(
  val notifications: List<AppNotificationEntity>,
  val mockExamDraft: MockExamDraftEntity?,
  val chatMessages: List<TutorChatMessageEntity>,
  val memorizationItems: List<MemorizationItemEntity>,
  val reflectionNotes: List<ReflectionNoteEntity>,
)

private data class LiveSessionBundle(
  val focus: FocusTimerState,
  val aiState: AiAssistantUiState,
  val streamingTutor: LiveTutorStream?,
  val isTutorReplying: Boolean,
  val tutorErrorMessage: String?,
  val curriculumProgress: StudentCurriculumProgress = StudentCurriculumProgress(),
)

class StudyViewModel(
  private val repository: StudyRepository,
  private val preferencesRepository: StudyPreferencesRepository,
  private val database: DuroosyDatabase? = null,
  private val appContext: Context? = null,
) : ViewModel() {

  private val navAndFilter = MutableStateFlow(NavAndFilterState())
  private val _storageUsage = MutableStateFlow<AppStorageUsage?>(null)
  val storageUsage: StateFlow<AppStorageUsage?> = _storageUsage.asStateFlow()

  private val focusController =
    FocusTimerController(
      repository = repository,
      preferencesRepository = preferencesRepository,
      scope = viewModelScope,
      onMessage = { showMessage(it) },
    )

  private val examCoordinator =
    StudyExamCoordinator(
      repository = repository,
      scope = viewModelScope,
      onMessage = { showMessage(it) },
      appContext = appContext,
    )

  private val aiCoordinator =
    StudyAiCoordinator(
      repository = repository,
      scope = viewModelScope,
      examCoordinator = examCoordinator,
      appContext = appContext,
    )

  val photoSolverState: StateFlow<PhotoSolverUiState> = examCoordinator.photoSolverState
  val mockExamState: StateFlow<MockExamUiState> = examCoordinator.mockExamState
  val youtubeState: StateFlow<YouTubeImportUiState> = examCoordinator.youtubeState
  val pageAiState: StateFlow<PageAiExplanationState> = aiCoordinator.pageAiState

  init {
    if (appContext != null) {
      viewModelScope.launch { CurriculumProgressStore.load(appContext.applicationContext) }
    }
    viewModelScope.launch {
      combine(preferencesRepository.preferences, repository.allLessonsWithSubjects) { prefs, lessons ->
        prefs to lessons
      }.collect { (prefs, lessons) ->
        focusController.restoreIfNeeded(prefs, lessons)
      }
    }
  }

  private val coreBundle =
    combine(
      repository.subjectsWithLessons,
      repository.allLessonsWithSubjects,
      repository.weeklyClassesWithSubjects,
      repository.allFlashcards,
      repository.allFiles,
    ) { subjects, allLessons, weeklyClasses, flashcards, files ->
      CoreRecordsBundle(subjects, allLessons, weeklyClasses, flashcards, files)
    }

  private val activityBundle =
    combine(
      repository.allErrorNotes,
      repository.allExamAttempts,
      repository.allStudySessions,
      preferencesRepository.preferences,
    ) { errorNotes, examAttempts, studySessions, prefs ->
      ActivityRecordsBundle(errorNotes, examAttempts, studySessions, prefs)
    }

  private val v4MetaBundle =
    combine(
      repository.appNotifications,
      repository.mockExamDraft,
      repository.tutorMessages,
      repository.memorizationItems,
      repository.reflectionNotes,
    ) { notifications, draft, chatMessages, memItems, refNotes ->
      V4MetaBundle(notifications, draft, chatMessages, memItems, refNotes)
    }

  private val liveBundle =
    combine(
      combine(
        focusController.focusState,
        aiCoordinator.aiState,
        aiCoordinator.streamingTutor,
        aiCoordinator.isTutorReplying,
        aiCoordinator.tutorErrorMessage,
      ) { focus, ai, streaming, replying, errorMsg ->
        LiveSessionBundle(focus, ai, streaming, replying, errorMsg)
      },
      CurriculumProgressStore.progress,
    ) { session, curriculumProgress ->
      session.copy(curriculumProgress = curriculumProgress)
    }

  val uiState: StateFlow<StudyUiState> =
    combine(coreBundle, activityBundle, v4MetaBundle, navAndFilter, liveBundle) {
        core,
        activity,
        meta,
        nav,
        live ->
        val chatScopeSubjectId = nav.assistantSubjectId ?: nav.selectedSubjectId
        val persistedChat =
          meta.chatMessages
            .filter { it.subjectId == chatScopeSubjectId }
            .map { msg ->
              TutorChatMessage(
                id = msg.id,
                isFromStudent = msg.role == "USER",
                text = msg.text,
                fileTitle = msg.attachmentTitle.ifBlank { null },
              )
            }
        val activeStream =
          live.streamingTutor?.takeIf { it.subjectId == chatScopeSubjectId }?.message
        val combinedChat = if (activeStream != null) persistedChat + activeStream else persistedChat

        StudyUiState(
          subjects = core.subjects,
          allLessons = core.allLessons,
          weeklyClasses = core.weeklyClasses,
          allFlashcards = core.flashcards,
          allFiles = core.files,
          allErrorNotes = activity.errorNotes,
          allExamAttempts = activity.examAttempts,
          allStudySessions = activity.studySessions,
          appNotifications = meta.notifications,
          memorizationItems = meta.memorizationItems,
          reflectionNotes = meta.reflectionNotes,
          mockExamDraft = meta.mockExamDraft,
          preferences = activity.preferences,
          activeTab = nav.activeTab,
          overlayRoute = nav.overlayRoute,
          readingFile = nav.readingFile,
          videosSubjectId = nav.videosSubjectId,
          videosSearchQuery = nav.videosSearchQuery,
          activeCurriculumLessonId = nav.activeCurriculumLessonId,
          activePdfSubjectFilter = nav.activePdfSubjectFilter,
          lastOpenedCurriculumLessonId = live.curriculumProgress.lastOpenedLessonId,
          curriculumCompletedLessonsCount =
            live.curriculumProgress.lessons.values.count { it.status == LessonStudyStatus.COMPLETED },
          curriculumQuizAttemptsCount =
            live.curriculumProgress.lessons.values.sumOf { it.attemptsCount },
          selectedSubjectId = nav.selectedSubjectId,
          flashcardsSubjectId = nav.flashcardsSubjectId,
          assistantSubjectId = nav.assistantSubjectId,
          errorLogSubjectId = nav.errorLogSubjectId,
          photoSolverSubjectId = nav.photoSolverSubjectId,
          mockExamSubjectId = nav.mockExamSubjectId,
          showExamRescue = nav.showExamRescue,
          examRescueSubjectId = nav.examRescueSubjectId,
          selectedScheduleDay = nav.selectedScheduleDay,
          subjectLessonFilter = nav.subjectLessonFilter,
          backlogSearchQuery = nav.backlogSearchQuery,
          backlogSubjectFilterId = nav.backlogSubjectFilterId,
          backlogPriorityFilter = nav.backlogPriorityFilter,
          backlogReviewOnly = nav.backlogReviewOnly,
          focusTimer = live.focus,
          aiState = live.aiState,
          tutorChatMessages = combinedChat,
          isTutorReplying = live.isTutorReplying,
          tutorErrorMessage = live.tutorErrorMessage,
          isProcessingFile = nav.isProcessingFile,
          message = nav.message,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyUiState(),
      )

  fun selectTab(tab: BottomTab) {
    navAndFilter.update {
      it.copy(
        activeTab = tab,
        overlayRoute = AppOverlayRoute.NONE,
        readingFile = null,
        videosSubjectId = null,
        selectedSubjectId = null,
        flashcardsSubjectId = null,
        assistantSubjectId = null,
        errorLogSubjectId = null,
        photoSolverSubjectId = null,
        mockExamSubjectId = null,
        showExamRescue = false,
      )
    }
  }

  fun openOverlay(route: AppOverlayRoute) {
    navAndFilter.update {
      it.copy(
        overlayRoute = route,
        selectedSubjectId = null,
        flashcardsSubjectId = null,
        assistantSubjectId = null,
        errorLogSubjectId = null,
        photoSolverSubjectId = null,
        mockExamSubjectId = null,
        showExamRescue = false,
      )
    }
  }

  fun closeOverlay() {
    navAndFilter.update {
      it.copy(overlayRoute = AppOverlayRoute.NONE, readingFile = null, videosSubjectId = null)
    }
  }

  val activeCurriculumPdfAssetId: StateFlow<String?> =
    MutableStateFlow<String?>(null).also { stateFlow ->
      viewModelScope.launch {
        navAndFilter.collect { stateFlow.value = it.activeCurriculumPdfAssetId }
      }
    }

  val pdfReaderInitialPage1Based: StateFlow<Int?> =
    MutableStateFlow<Int?>(null).also { stateFlow ->
      viewModelScope.launch {
        navAndFilter.collect { stateFlow.value = it.pdfReaderInitialPage1Based }
      }
    }

  fun openPdfReader(file: SubjectFileEntity) {
    aiCoordinator.resetPageAi()
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.PDF_READER,
        readingFile = file,
        activeCurriculumPdfAssetId = null,
        returnToPdfLibraryAfterReader = false,
        pdfReaderReturnRoute = null,
        pdfReaderInitialPage1Based = null,
      )
    }
  }

  fun openOfficialCurriculumPdf(
    assetId: String,
    file: SubjectFileEntity,
    returnRoute: AppOverlayRoute = AppOverlayRoute.PDF_LIBRARY,
    initialPage1Based: Int? = null,
  ) {
    aiCoordinator.resetPageAi()
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.PDF_READER,
        readingFile = file,
        activeCurriculumPdfAssetId = assetId,
        returnToPdfLibraryAfterReader = returnRoute == AppOverlayRoute.PDF_LIBRARY,
        pdfReaderReturnRoute = returnRoute,
        pdfReaderInitialPage1Based = initialPage1Based?.takeIf { p -> p >= 1 },
      )
    }
  }

  fun closePdfReader() {
    aiCoordinator.resetPageAi()
    navAndFilter.update {
      val explicitReturn = it.pdfReaderReturnRoute
      val backToLibrary = it.returnToPdfLibraryAfterReader
      it.copy(
        overlayRoute =
          when {
            explicitReturn != null && explicitReturn != AppOverlayRoute.NONE -> explicitReturn
            backToLibrary -> AppOverlayRoute.PDF_LIBRARY
            it.assistantSubjectId != null -> AppOverlayRoute.NONE
            else -> AppOverlayRoute.GLOBAL_AI_LIBRARY
          },
        readingFile = null,
        activeCurriculumPdfAssetId = null,
        returnToPdfLibraryAfterReader = false,
        pdfReaderReturnRoute = null,
        pdfReaderInitialPage1Based = null,
      )
    }
  }

  fun openCurriculumLesson(lessonId: String, returnRoute: AppOverlayRoute = AppOverlayRoute.CURRICULUM_BROWSER) {
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.LESSON_STUDY,
        activeCurriculumLessonId = lessonId,
        lessonReturnRoute = returnRoute,
      )
    }
  }

  fun navigateBackFromCurriculumLesson() {
    navAndFilter.update {
      val target = it.lessonReturnRoute
      it.copy(
        overlayRoute = if (target == AppOverlayRoute.LESSON_STUDY) AppOverlayRoute.CURRICULUM_BROWSER else target,
        activeCurriculumLessonId = if (target == AppOverlayRoute.NONE) null else it.activeCurriculumLessonId,
      )
    }
  }

  fun openPdfLibrary(subjectId: String?, returnRoute: AppOverlayRoute = AppOverlayRoute.NONE) {
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.PDF_LIBRARY,
        activePdfSubjectFilter = subjectId,
        pdfLibraryReturnRoute = returnRoute,
      )
    }
  }

  fun navigateBackFromPdfLibrary() {
    navAndFilter.update {
      val target = it.pdfLibraryReturnRoute
      it.copy(
        overlayRoute = target,
        activePdfSubjectFilter = null,
        pdfLibraryReturnRoute = AppOverlayRoute.NONE,
      )
    }
  }

  fun openSubjectVideos(subjectId: Long, initialQuery: String = "") {
    examCoordinator.resetYouTubeImport()
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.SUBJECT_VIDEOS,
        videosSubjectId = subjectId,
        videosSearchQuery = initialQuery,
      )
    }
  }

  fun closeSubjectVideos() {
    examCoordinator.resetYouTubeImport()
    navAndFilter.update {
      val returnToLesson = it.activeCurriculumLessonId != null && it.videosSearchQuery.isNotBlank()
      it.copy(
        overlayRoute = if (returnToLesson) AppOverlayRoute.LESSON_STUDY else AppOverlayRoute.NONE,
        videosSubjectId = null,
        videosSearchQuery = "",
      )
    }
  }

  fun askDorryAboutLesson(context: Context, subjectTitle: String, lessonTitle: String, summaryHint: String) {
    val prompt =
      buildString {
        append("أنت مساعد تعليمي موثوق داخل دُرُوسي. اشرح لي درس «").append(lessonTitle).append("» من مادة ").append(subjectTitle)
        append(" بأسلوب بسيط وواضح باللهجة المصرية المبسطة مع مثال محلول خطوة بخطوة وسؤالين للتدريب.")
        append("\nتعليمات مهمة: اعتمد على المعلومات الموثّقة المرفقة أدناه، وإذا لم تجد معلومة في المصدر فاذكر ذلك بوضوح ولا تخترع أرقام صفحات أو نصوصاً رسمية.")
        if (summaryHint.isNotBlank()) {
          append("\nالمحتوى الموثّق للدرس:\n").append(summaryHint.take(900))
        }
      }
    selectTab(BottomTab.TUTOR)
    askTutorChat(context = context, subjectName = subjectTitle, question = prompt, file = null)
  }

  fun openSubject(subjectId: Long) {
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.NONE,
        selectedSubjectId = subjectId,
        flashcardsSubjectId = null,
        assistantSubjectId = null,
        errorLogSubjectId = null,
        photoSolverSubjectId = null,
        mockExamSubjectId = null,
        showExamRescue = false,
        subjectLessonFilter = SubjectLessonFilter.PENDING,
      )
    }
  }

  fun closeSubject() {
    navAndFilter.update {
      it.copy(
        overlayRoute = AppOverlayRoute.NONE,
        selectedSubjectId = null,
        flashcardsSubjectId = null,
        assistantSubjectId = null,
        errorLogSubjectId = null,
        photoSolverSubjectId = null,
        mockExamSubjectId = null,
        showExamRescue = false,
      )
    }
  }

  fun openFlashcards(subjectId: Long) =
    navAndFilter.update { it.copy(overlayRoute = AppOverlayRoute.NONE, flashcardsSubjectId = subjectId) }

  fun closeFlashcards() =
    navAndFilter.update { it.copy(flashcardsSubjectId = null, overlayRoute = AppOverlayRoute.NONE) }

  fun openAssistant(subjectId: Long) {
    aiCoordinator.resetAiState()
    navAndFilter.update { it.copy(overlayRoute = AppOverlayRoute.NONE, assistantSubjectId = subjectId) }
  }

  fun closeAssistant() {
    aiCoordinator.resetAiState()
    navAndFilter.update { it.copy(assistantSubjectId = null, overlayRoute = AppOverlayRoute.NONE) }
  }

  fun openErrorLog(subjectId: Long) =
    navAndFilter.update { it.copy(overlayRoute = AppOverlayRoute.NONE, errorLogSubjectId = subjectId) }

  fun closeErrorLog() =
    navAndFilter.update { it.copy(errorLogSubjectId = null, overlayRoute = AppOverlayRoute.NONE) }

  fun openPhotoSolver(subjectId: Long) {
    examCoordinator.resetPhotoSolver()
    navAndFilter.update { it.copy(photoSolverSubjectId = subjectId) }
  }

  fun closePhotoSolver() {
    examCoordinator.resetPhotoSolver()
    navAndFilter.update { it.copy(photoSolverSubjectId = null) }
  }

  fun openMockExam(subjectId: Long) {
    examCoordinator.resetMockExam()
    navAndFilter.update { it.copy(overlayRoute = AppOverlayRoute.NONE, mockExamSubjectId = subjectId) }
  }

  fun closeMockExam() {
    examCoordinator.resetMockExam()
    navAndFilter.update { it.copy(mockExamSubjectId = null, overlayRoute = AppOverlayRoute.NONE) }
  }

  fun openExamRescue(subjectId: Long? = null) =
    navAndFilter.update { it.copy(showExamRescue = true, examRescueSubjectId = subjectId) }

  fun closeExamRescue() =
    navAndFilter.update { it.copy(showExamRescue = false, examRescueSubjectId = null) }

  fun selectScheduleDay(day: StudyWeekDay) = navAndFilter.update { it.copy(selectedScheduleDay = day) }
  fun setSubjectLessonFilter(filter: SubjectLessonFilter) = navAndFilter.update { it.copy(subjectLessonFilter = filter) }
  fun setBacklogSearchQuery(query: String) = navAndFilter.update { it.copy(backlogSearchQuery = query) }
  fun setBacklogSubjectFilter(subjectId: Long?) = navAndFilter.update { it.copy(backlogSubjectFilterId = subjectId) }
  fun setBacklogPriorityFilter(priority: LessonPriority?) = navAndFilter.update { it.copy(backlogPriorityFilter = priority) }
  fun toggleBacklogReviewOnly() = navAndFilter.update { it.copy(backlogReviewOnly = !it.backlogReviewOnly) }
  fun clearMessage() = navAndFilter.update { it.copy(message = null) }
  fun showFeedback(text: String) = showMessage(text)

  fun saveOnboardingStep(step: Int) {
    viewModelScope.launch { preferencesRepository.setOnboardingSavedStep(step) }
  }

  fun completeOnboarding(
    studentName: String,
    country: EducationCountry,
    stage: StudyStage,
    track: BacTrack,
    alsoAddSubjects: Boolean,
    dailyGoal: Int = 3,
    autoPlanHours: Int = 4,
    restWeekDaysCsv: String = "",
    themeStyle: AppThemeStyle = AppThemeStyle.COSMIC_VIOLET,
    darkMode: DarkModePreference = DarkModePreference.DARK,
    uiDensity: UiDensityMode = UiDensityMode.COMFORTABLE,
  ) {
    viewModelScope.launch {
      preferencesRepository.setStudentName(studentName)
      preferencesRepository.setCurriculumRegion(country, stage)
      preferencesRepository.setBacTrack(track)
      preferencesRepository.setDailyLessonGoal(dailyGoal)
      preferencesRepository.setAutoPlanHoursPerDay(autoPlanHours)
      preferencesRepository.setRestWeekDaysCsv(restWeekDaysCsv)
      preferencesRepository.setThemeStyle(themeStyle)
      preferencesRepository.setDarkMode(darkMode)
      preferencesRepository.setUiPreferences(uiDensity, uiState.value.preferences.fontScale, uiState.value.preferences.reduceMotion)
      if (alsoAddSubjects && track.seeds.isNotEmpty()) {
        track.seeds.forEach { seed ->
          repository.addSubject(seed.name, seed.colorIndex, seed.iconKey, track.labelAr, isExcludedFromTotal = seed.isExcludedFromTotal)
        }
      }
      preferencesRepository.setHasCompletedOnboarding(true)
      repository.logNotification("WELCOME", "مرحباً بك في دروسي 5.0", "تم تجهيز خطتك الدراسية ودُرّي AI بنجاح.")
      showMessage("أهلاً بك يا $studentName في دروسي 5.0!")
    }
  }

  fun setStudentName(name: String) { viewModelScope.launch { preferencesRepository.setStudentName(name) } }
  fun setAiTutorLevel(level: AiTutorLevel) {
    viewModelScope.launch {
      preferencesRepository.setAiTutorLevel(level)
      showMessage("تم ضبط مستوى الشرح: ${level.labelAr}")
    }
  }
  fun setCurriculumRegion(country: EducationCountry, stage: StudyStage) {
    viewModelScope.launch { preferencesRepository.setCurriculumRegion(country, stage) }
  }
  fun setAutoPlanHoursPerDay(hours: Int) { viewModelScope.launch { preferencesRepository.setAutoPlanHoursPerDay(hours) } }
  fun setDefaultFocusMinutes(minutes: Int) { viewModelScope.launch { preferencesRepository.setDefaultFocusMinutes(minutes) } }
  fun updateDailyGoal(delta: Int) {
    viewModelScope.launch {
      val next = (uiState.value.preferences.dailyLessonGoal + delta).coerceIn(1, 15)
      preferencesRepository.setDailyLessonGoal(next)
    }
  }
  fun setVibrateOnTimerEnd(enabled: Boolean) { viewModelScope.launch { preferencesRepository.setVibrateOnTimerEnd(enabled) } }
  fun setThemeStyle(style: AppThemeStyle) { viewModelScope.launch { preferencesRepository.setThemeStyle(style) } }
  fun setDarkMode(mode: DarkModePreference) { viewModelScope.launch { preferencesRepository.setDarkMode(mode) } }

  fun setUiPreferences(density: UiDensityMode, fontScale: Float, reduceMotion: Boolean) {
    viewModelScope.launch { preferencesRepository.setUiPreferences(density, fontScale, reduceMotion) }
  }

  fun setAppLanguage(language: AppLanguage) {
    viewModelScope.launch { preferencesRepository.setAppLanguage(language) }
  }

  fun setAudioAndHaptics(soundEnabled: Boolean, uiSoundsEnabled: Boolean, ambientVolume: Float, hapticsEnabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setAudioAndHaptics(soundEnabled, uiSoundsEnabled, ambientVolume, hapticsEnabled)
    }
  }

  fun setQuietHours(enabled: Boolean, startHour: Int, endHour: Int) {
    viewModelScope.launch { preferencesRepository.setQuietHours(enabled, startHour, endHour) }
  }

  fun setRestWeekDays(days: Set<Int>) {
    val csv = days.sorted().joinToString(",")
    viewModelScope.launch { preferencesRepository.setRestWeekDaysCsv(csv) }
  }

  fun toggleHomeSectionVisibility(sectionId: String) {
    val current = uiState.value.preferences.homeHiddenSectionsSet.toMutableSet()
    if (!current.add(sectionId)) current.remove(sectionId)
    viewModelScope.launch { preferencesRepository.setHomeHiddenSectionsCsv(current.joinToString(",")) }
  }

  fun updateReminderSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
    viewModelScope.launch {
      preferencesRepository.setReminderSettings(enabled, hour, minute)
      if (enabled) {
        StudyReminderScheduler.scheduleDaily(context.applicationContext, hour, minute)
        showMessage("تم تفعيل التذكير اليومي الساعة %02d:%02d".format(Locale.US, hour, minute))
      } else {
        StudyReminderScheduler.cancel(context.applicationContext)
        showMessage("تم إيقاف التذكير اليومي")
      }
    }
  }

  fun addSubject(name: String, colorIndex: Int, iconKey: String, targetNote: String, examDateMillis: Long? = null, isExcludedFromTotal: Boolean = false) {
    viewModelScope.launch {
      val id = repository.addSubject(name, colorIndex, iconKey, targetNote, examDateMillis, isExcludedFromTotal)
      showMessage(if (id == null) "المادة موجودة بالفعل أو الاسم غير صالح" else "تمت إضافة المادة بنجاح")
    }
  }

  fun updateSubject(subject: SubjectEntity) {
    viewModelScope.launch {
      if (subject.name.trim().isEmpty()) return@launch
      repository.updateSubject(subject)
      showMessage("تم تحديث بيانات المادة")
    }
  }

  fun setSubjectArchived(subjectId: Long, archived: Boolean) {
    viewModelScope.launch {
      repository.setSubjectArchived(subjectId, archived)
      showMessage(if (archived) "تمت أرشفة المادة" else "تمت استعادة المادة")
    }
  }

  fun updateSubjectGrade(subject: SubjectEntity, currentGrade: Double?, maxGrade: Double, isExcluded: Boolean) {
    viewModelScope.launch {
      repository.updateSubjectGrade(subject, currentGrade, maxGrade, isExcluded)
      showMessage("تم تحديث درجة ${subject.name}")
    }
  }

  fun deleteSubject(subject: SubjectEntity) {
    viewModelScope.launch {
      repository.deleteSubject(subject)
      navAndFilter.update { c ->
        c.copy(
          selectedSubjectId = if (c.selectedSubjectId == subject.id) null else c.selectedSubjectId,
          flashcardsSubjectId = if (c.flashcardsSubjectId == subject.id) null else c.flashcardsSubjectId,
          assistantSubjectId = if (c.assistantSubjectId == subject.id) null else c.assistantSubjectId,
          errorLogSubjectId = if (c.errorLogSubjectId == subject.id) null else c.errorLogSubjectId,
          videosSubjectId = if (c.videosSubjectId == subject.id) null else c.videosSubjectId,
          message = "تم حذف المادة",
        )
      }
    }
  }

  fun addLesson(
    subjectId: Long, title: String, notes: String, resourceUrl: String, pageRef: String,
    status: LessonStatus, priority: LessonPriority, difficulty: LessonDifficulty, estimatedMinutes: Int, isPinnedToday: Boolean = false,
  ) {
    viewModelScope.launch {
      val id = repository.addLesson(subjectId, title, notes, resourceUrl, pageRef, status, priority, difficulty, estimatedMinutes, isPinnedToday)
      if (id != null) showMessage(if (status == LessonStatus.DONE) "تم تسجيل الدرس كمُنجز" else "تمت إضافة الدرس لقائمة المتابعة")
    }
  }

  fun addLessonsBatch(subjectId: Long, rawLines: String, status: LessonStatus, priority: LessonPriority, estimatedMinutes: Int) {
    viewModelScope.launch {
      val lines = rawLines.lines().map { it.trim() }.filter { it.isNotEmpty() }
      val inserted = repository.addLessonsBatch(subjectId, lines, status, priority, estimatedMinutes)
      if (inserted > 0) showMessage("تمت إضافة $inserted دروس دفعة واحدة")
    }
  }

  fun updateLesson(lesson: LessonEntity) {
    viewModelScope.launch {
      if (lesson.title.trim().isEmpty()) return@launch
      repository.updateLesson(lesson)
      showMessage("تم تعديل الدرس")
    }
  }

  fun duplicateLesson(lesson: LessonEntity) {
    viewModelScope.launch {
      if (repository.duplicateLesson(lesson) != null) showMessage("تم نسخ الدرس بنجاح ✓")
    }
  }

  fun moveLessonToSubject(lessonId: Long, newSubjectId: Long) {
    viewModelScope.launch {
      repository.moveLessonToSubject(lessonId, newSubjectId)
      showMessage("تم نقل الدرس إلى المادة المختارة ✓")
    }
  }

  fun setLessonArchived(lessonId: Long, archived: Boolean) {
    viewModelScope.launch {
      repository.setLessonArchived(lessonId, archived)
      showMessage(if (archived) "تمت أرشفة الدرس" else "تمت استعادة الدرس")
    }
  }

  fun setLessonStatus(lessonId: Long, status: LessonStatus) {
    viewModelScope.launch {
      repository.setLessonStatus(lessonId, status)
      showMessage(
        when (status) {
          LessonStatus.DONE -> "عاش! تم تسجيل الدرس مُنجز"
          LessonStatus.IN_PROGRESS -> "بالتوفيق! الدرس في وضع المذاكرة"
          LessonStatus.BACKLOG -> "تم نقل الدرس لقائمة المتراكم"
        }
      )
    }
  }

  fun togglePinnedToday(lesson: LessonEntity) {
    viewModelScope.launch {
      val next = !lesson.isPinnedToday
      repository.setPinnedToday(lesson.id, next)
      showMessage(if (next) "تم تثبيت الدرس في خطة اليوم" else "تمت إزالة التثبيت من خطة اليوم")
    }
  }

  fun toggleNeedsReview(lesson: LessonEntity) {
    viewModelScope.launch {
      val next = !lesson.needsReview
      repository.setNeedsReview(lesson.id, next)
      showMessage(if (next) "تمت إضافته لقائمة المراجعة" else "تمت إزالته من المراجعة")
    }
  }

  fun toggleChecklistStep(lesson: LessonEntity, step: ChecklistStep) {
    viewModelScope.launch { repository.toggleChecklistStep(lesson, step) }
  }

  fun deleteLesson(lesson: LessonEntity) {
    viewModelScope.launch { repository.deleteLesson(lesson); showMessage("تم حذف الدرس") }
  }

  fun rebalanceMissedBacklog() {
    val state = uiState.value
    val candidates = state.pendingLessons.filter { !it.lesson.isPinnedToday }
    if (candidates.isEmpty()) {
      showMessage("لا توجد دروس متأخرة بحاجة لإعادة توزيع")
      return
    }
    val budgetMins = state.preferences.autoPlanHoursPerDay.coerceIn(1, 12) * 60
    val selectedIds = mutableListOf<Long>()
    var used = state.todayPlanLessons.filter { it.lesson.isPinnedToday }.sumOf { it.lesson.estimatedMinutes }
    for (item in candidates) {
      if (used + item.lesson.estimatedMinutes <= budgetMins || selectedIds.isEmpty()) {
        selectedIds.add(item.lesson.id)
        used += item.lesson.estimatedMinutes
        if (selectedIds.size >= 4) break
      }
    }
    viewModelScope.launch {
      selectedIds.forEach { repository.setPinnedToday(it, true) }
      showMessage("تمت جدولة ${selectedIds.size} دروس أولوية ضمن خطة اليوم ✓")
    }
  }

  fun addWeeklyClass(subjectId: Long, dayIndex: Int, startHour: Int, startMinute: Int, locationNote: String) {
    viewModelScope.launch {
      repository.addWeeklyClass(subjectId, dayIndex, startHour, startMinute, locationNote)
      showMessage("تمت إضافة الحصة للجدول الأسبوعي")
    }
  }

  fun deleteWeeklyClass(weeklyClass: WeeklyClassEntity) {
    viewModelScope.launch { repository.deleteWeeklyClass(weeklyClass); showMessage("تم حذف الحصة من الجدول") }
  }

  fun markClassAttended(item: WeeklyClassWithSubject) {
    viewModelScope.launch {
      repository.markWeeklyClassChecked(item.weeklyClass.id, uiState.value.todayDateKey)
      val dayLabel = StudyWeekDay.fromIndex(item.weeklyClass.dayIndex).labelAr
      repository.addLesson(item.subject.id, "حصة ${item.subject.name} ($dayLabel)", item.weeklyClass.locationNote, "", "", LessonStatus.DONE, LessonPriority.NORMAL, LessonDifficulty.MODERATE, 45)
      showMessage("عاش! تم تسجيل الحصة كمُنجزة")
    }
  }

  fun sendClassToBacklog(item: WeeklyClassWithSubject) {
    viewModelScope.launch {
      repository.markWeeklyClassChecked(item.weeklyClass.id, uiState.value.todayDateKey)
      val dayLabel = StudyWeekDay.fromIndex(item.weeklyClass.dayIndex).labelAr
      repository.addLesson(item.subject.id, "حصة ${item.subject.name} ($dayLabel)", item.weeklyClass.locationNote, "", "", LessonStatus.BACKLOG, LessonPriority.URGENT, LessonDifficulty.MODERATE, 45, isPinnedToday = true)
      showMessage("تمت إضافة الحصة إلى المتراكم عشان ما تنساهاش")
    }
  }

  fun addFlashcard(subjectId: Long, question: String, answer: String) {
    viewModelScope.launch { if (repository.addFlashcard(subjectId, question, answer) != null) showMessage("تمت إضافة بطاقة المراجعة") }
  }
  fun updateFlashcard(card: FlashcardEntity) {
    viewModelScope.launch {
      if (card.question.trim().isEmpty() || card.answer.trim().isEmpty()) return@launch
      repository.updateFlashcard(card)
      showMessage("تم تحديث البطاقة")
    }
  }
  fun setFlashcardNeedsPractice(cardId: Long, needsPractice: Boolean) {
    viewModelScope.launch { repository.setFlashcardNeedsPractice(cardId, needsPractice) }
  }
  fun reviewFlashcardSm2(card: FlashcardEntity, rating: SpacedReviewRating) {
    viewModelScope.launch { repository.reviewFlashcardSm2(card, rating) }
  }
  fun deleteFlashcard(card: FlashcardEntity) {
    viewModelScope.launch { repository.deleteFlashcard(card); showMessage("تم حذف البطاقة") }
  }

  fun startFocusSession(lessonWithSubject: LessonWithSubject) =
    focusController.startSession(lessonWithSubject, uiState.value.preferences.defaultFocusMinutes)
  fun setFocusDurationMinutes(minutes: Int) = focusController.setDurationMinutes(minutes)
  fun addFocusMinutesDelta(deltaMinutes: Int) = focusController.addMinutesDelta(deltaMinutes)
  fun toggleFocusRunning() = focusController.toggleRunning()
  fun resetFocusTimer() = focusController.resetTimer()
  fun completeFocusedLesson() = focusController.completeFocusedLesson()
  fun exitFocusSession() = focusController.exitSession()

  fun importTrimmedPdf(context: Context, subjectId: Long, uri: Uri, title: String, startPage1Based: Int, endPage1Based: Int) {
    viewModelScope.launch {
      navAndFilter.update { it.copy(isProcessingFile = true) }
      try {
        val created = PdfToolsHelper.trimPdfToInternalFile(context.applicationContext, uri, startPage1Based, endPage1Based)
        val cleanTitle = title.trim().ifEmpty { "ملزمة (${startPage1Based}-${endPage1Based})" }
        repository.addSubjectFile(subjectId, cleanTitle, created.filePath, created.pageCount, created.sizeBytes, "PDF_TRIM")
        showMessage("تم حفظ الملزمة (${created.pageCount} صفحة) بنجاح")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("StudyViewModel", "Failed to trim PDF", e)
        showMessage(e.localizedMessage ?: "تعذر معالجة ملف PDF")
      } finally {
        navAndFilter.update { it.copy(isProcessingFile = false) }
      }
    }
  }

  fun convertImagesToSubjectPdf(context: Context, subjectId: Long, uris: List<Uri>, title: String) {
    viewModelScope.launch {
      navAndFilter.update { it.copy(isProcessingFile = true) }
      try {
        val created = PdfToolsHelper.imagesToInternalPdf(context.applicationContext, uris)
        val cleanTitle = title.trim().ifEmpty { "صور ملزمة (${created.pageCount} صفحات)" }
        repository.addSubjectFile(subjectId, cleanTitle, created.filePath, created.pageCount, created.sizeBytes, "IMAGES_PDF")
        showMessage("تم تحويل ${created.pageCount} صور إلى PDF وحفظها في المادة")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("StudyViewModel", "Failed to convert images to PDF", e)
        showMessage(e.localizedMessage ?: "تعذر تحويل الصور إلى PDF")
      } finally {
        navAndFilter.update { it.copy(isProcessingFile = false) }
      }
    }
  }

  fun deleteSubjectFile(file: SubjectFileEntity) {
    viewModelScope.launch {
      repository.deleteSubjectFile(file)
      aiCoordinator.onFileDeleted(file.id)
      showMessage("تم حذف الملزمة")
    }
  }

  fun observePdfBookmark(fileId: Long): Flow<PdfBookmarkEntity?> = repository.observePdfBookmark(fileId)
  fun savePdfBookmark(bookmark: PdfBookmarkEntity) { viewModelScope.launch { repository.savePdfBookmark(bookmark) } }

  fun explainPdfPageBitmap(subjectName: String, fileTitle: String, pageNumber: Int, pageBitmap: Bitmap, customQuestion: String? = null) =
    aiCoordinator.explainPdfPageBitmap(subjectName, fileTitle, pageNumber, pageBitmap, uiState.value.preferences.aiTutorLevel, customQuestion)
  fun resetPageAi() = aiCoordinator.resetPageAi()

  fun resetAiState() = aiCoordinator.resetAiState()
  fun explainHandoutWithAi(subjectName: String, file: SubjectFileEntity, customQuestion: String? = null) =
    aiCoordinator.explainHandoutWithAi(subjectName, file, uiState.value.preferences.aiTutorLevel, customQuestion)
  fun askTutorChat(
    context: Context,
    subjectName: String,
    question: String,
    file: SubjectFileEntity? = null,
    onFailureRestoreDraft: ((String) -> Unit)? = null,
  ) {
    val sid = navAndFilter.value.assistantSubjectId ?: navAndFilter.value.selectedSubjectId
    val prefs = uiState.value.preferences
    val history =
      uiState.value.tutorChatMessages
        .map { msg -> TutorHistoryTurn(isFromStudent = msg.isFromStudent, text = msg.text) }
    val styleHint = DorryExplanationStyle.fromKey(prefs.aiStyleHint, prefs.aiTutorLevel)
    aiCoordinator.askTutorChat(
      context = context,
      subjectId = sid,
      subjectName = subjectName,
      question = question,
      tutorLevel = prefs.aiTutorLevel,
      file = file,
      history = history,
      styleHint = styleHint,
      onFailureRestoreDraft = onFailureRestoreDraft,
    )
  }
  fun clearTutorError() = aiCoordinator.clearTutorError()
  fun clearTutorChat() {
    val sid = navAndFilter.value.assistantSubjectId ?: navAndFilter.value.selectedSubjectId
    aiCoordinator.clearTutorChat(sid)
  }
  fun setDynamicColorEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
  }
  fun setCustomBackgroundImage(context: Context, uri: Uri) {
    viewModelScope.launch {
      val savedPath = com.example.ui.theme.CustomBackgroundStorage.importFromUri(context.applicationContext, uri)
      if (savedPath != null) {
        preferencesRepository.setCustomBackgroundPath(savedPath)
        showMessage("تم تعيين صورة الخلفية بنجاح ✓")
      } else {
        showMessage("تعذر قراءة الصورة المختارة")
      }
    }
  }
  fun clearCustomBackgroundImage(context: Context) {
    viewModelScope.launch {
      com.example.ui.theme.CustomBackgroundStorage.clear(context.applicationContext)
      preferencesRepository.setCustomBackgroundPath("")
      showMessage("تمت استعادة خلفية الثيم")
    }
  }
  fun setCustomBackgroundStyle(dimAlpha: Float, cardOpacity: Float) {
    viewModelScope.launch {
      preferencesRepository.setCustomBackgroundStyle(dimAlpha, cardOpacity)
    }
  }
  fun setAiStyleHint(style: DorryExplanationStyle) {
    viewModelScope.launch { preferencesRepository.setAiStyleHint(style.name) }
  }
  fun setAiVoiceSpeed(speed: Float) {
    viewModelScope.launch { preferencesRepository.setAiVoiceSpeed(speed) }
  }
  fun recordUpdateCheck() {
    viewModelScope.launch { preferencesRepository.setLastUpdateCheckMillis(System.currentTimeMillis()) }
  }
  fun skipUpdateVersion(versionCode: Int) {
    viewModelScope.launch { preferencesRepository.setSkippedUpdateVersionCode(versionCode) }
  }
  fun setUpdateSettings(
    autoCheck: Boolean,
    autoDownload: Boolean,
    wifiOnly: Boolean,
    notificationsEnabled: Boolean,
  ) {
    viewModelScope.launch {
      preferencesRepository.setUpdateSettings(autoCheck, autoDownload, wifiOnly, notificationsEnabled)
      appContext?.let { com.example.update.UpdateScheduler.schedulePeriodicCheck(it, autoCheck, wifiOnly) }
    }
  }
  fun setUpdateInstallCancelled(cancelled: Boolean) {
    viewModelScope.launch { preferencesRepository.setUpdateInstallCancelled(cancelled) }
  }
  fun clearPendingUpdateState() {
    viewModelScope.launch { preferencesRepository.clearPendingUpdateState() }
  }
  fun addMemorizationItem(subjectId: Long?, title: String, contentText: String, category: String, totalSegments: Int) {
    viewModelScope.launch {
      if (repository.addMemorizationItem(subjectId, title, contentText, category, totalSegments) > 0L) {
        showMessage("تمت إضافة نص جديد إلى مساعد الحفظ")
      }
    }
  }
  fun updateMemorizationItem(item: MemorizationItemEntity) {
    viewModelScope.launch { repository.updateMemorizationItem(item) }
  }
  fun deleteMemorizationItem(item: MemorizationItemEntity) {
    viewModelScope.launch {
      repository.deleteMemorizationItem(item)
      showMessage("تم حذف العنصر من مساعد الحفظ")
    }
  }
  fun addReflectionNote(subjectId: Long?, title: String, body: String, keyTakeaway: String) {
    viewModelScope.launch {
      if (repository.addReflectionNote(subjectId, title, body, keyTakeaway) > 0L) {
        showMessage("تم حفظ الملاحظة في تدبر وفهم")
      }
    }
  }
  fun deleteReflectionNote(note: ReflectionNoteEntity) {
    viewModelScope.launch {
      repository.deleteReflectionNote(note)
      showMessage("تم حذف الملاحظة")
    }
  }
  fun generateQuizFromHandout(subjectName: String, file: SubjectFileEntity, questionCount: Int, difficulty: QuizDifficultyAr) =
    aiCoordinator.generateQuizFromHandout(subjectName, file, questionCount, difficulty)
  fun extractStudyPackFromHandout(subjectName: String, file: SubjectFileEntity) =
    aiCoordinator.extractStudyPackFromHandout(subjectName, file)
  fun extractFormulaSheetWithAi(subjectName: String, file: SubjectFileEntity) =
    aiCoordinator.extractFormulaSheetWithAi(subjectName, file)

  fun saveExtractedStudyPack(subjectId: Long, fileTitle: String, pack: ExtractedStudyPack) {
    viewModelScope.launch {
      var savedLessons = 0
      pack.lessons.forEach { draft ->
        val difficulty = LessonDifficulty.entries.firstOrNull { it.name == draft.difficulty } ?: LessonDifficulty.MODERATE
        val id = repository.addLesson(subjectId, draft.title, draft.notes, "", fileTitle, LessonStatus.BACKLOG, LessonPriority.MEDIUM, difficulty, draft.estimatedMinutes)
        if (id != null) savedLessons++
      }
      val savedCards = repository.addFlashcardsBatch(subjectId, pack.flashcards.map { it.question to it.answer })
      showMessage("تمت إضافة $savedLessons دروس و$savedCards بطاقة مراجعة للمادة!")
    }
  }

  fun saveQuizMistakesToErrorLog(subjectId: Long, sourceTitle: String, mistakes: List<Triple<GeneratedQuizQuestion, String, String>>) {
    if (mistakes.isEmpty()) return
    viewModelScope.launch {
      val entities = mistakes.map { (q, wrong, correct) -> ErrorNoteEntity(subjectId = subjectId, question = q.question, wrongAnswer = wrong, correctAnswer = correct, explanation = q.explanation, sourceTitle = sourceTitle) }
      val count = repository.addErrorNotesBatch(entities)
      showMessage("تم حفظ $count أخطاء في دفتر أخطائك للمراجعة")
    }
  }

  fun addManualErrorNote(subjectId: Long, question: String, wrongAnswer: String, correctAnswer: String, explanation: String) {
    viewModelScope.launch {
      if (repository.addErrorNote(subjectId, question, wrongAnswer, correctAnswer, explanation, "إضافة يدوية") != null) {
        showMessage("تمت إضافة الخطأ إلى دفتر أخطائك")
      }
    }
  }
  fun toggleErrorNoteResolved(note: ErrorNoteEntity) { viewModelScope.launch { repository.setErrorNoteResolved(note.id, !note.isResolved) } }
  fun markErrorNoteReviewed(note: ErrorNoteEntity, resolved: Boolean) { viewModelScope.launch { repository.markErrorNoteReviewed(note, resolved) } }
  fun deleteErrorNote(note: ErrorNoteEntity) { viewModelScope.launch { repository.deleteErrorNote(note); showMessage("تم حذف الملاحظة من دفتر الأخطاء") } }

  fun applyBacTrack(track: BacTrack, alsoAddSubjects: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setBacTrack(track)
      if (alsoAddSubjects && track.seeds.isNotEmpty()) {
        var added = 0
        track.seeds.forEach { seed ->
          if (repository.addSubject(seed.name, seed.colorIndex, seed.iconKey, track.labelAr, isExcludedFromTotal = seed.isExcludedFromTotal) != null) added++
        }
        showMessage(if (added > 0) "تم تفعيل ${track.labelAr} وإضافة $added مواد" else "تم تفعيل ${track.labelAr}")
      } else {
        showMessage("تم اختيار: ${track.labelAr}")
      }
    }
  }

  fun solvePhotoProblem(context: Context, subjectName: String, imageUri: Uri, checkMySolution: Boolean, studentNote: String) =
    examCoordinator.solvePhotoProblem(context, subjectName, imageUri, checkMySolution, studentNote)
  fun resetPhotoSolver() = examCoordinator.resetPhotoSolver()
  fun savePhotoMistakeToErrorLog(subjectId: Long, questionHint: String, solutionText: String) =
    examCoordinator.savePhotoNoteToErrorLog(subjectId, questionHint, solutionText)
  fun startMockExam(subjectName: String, files: List<SubjectFileEntity>, questionCount: Int, durationMinutes: Int, mode: ExamQuestionMode, difficulty: QuizDifficultyAr, subjectId: Long = files.firstOrNull()?.subjectId ?: 0L, onSubmitAutoOnTimeout: (List<Int?>, List<String>) -> Unit = { _, _ -> }) =
    examCoordinator.startMockExam(subjectName, files, questionCount, durationMinutes, mode, difficulty, subjectId, onSubmitAutoOnTimeout)
  fun resumeSavedExamDraft(draft: MockExamDraftEntity, onSubmitAutoOnTimeout: (List<Int?>, List<String>) -> Unit = { _, _ -> }) =
    examCoordinator.resumeSavedExamDraft(draft, onSubmitAutoOnTimeout)
  fun discardSavedExamDraft() = examCoordinator.discardSavedExamDraft()
  fun selectExamMcqOption(questionIndex: Int, optionIndex: Int) = examCoordinator.selectExamMcqOption(questionIndex, optionIndex)
  fun updateExamEssayAnswer(questionIndex: Int, text: String) = examCoordinator.updateExamEssayAnswer(questionIndex, text)
  fun submitMockExam(subjectName: String, mcqSelections: List<Int?>, essayTexts: List<String>) = examCoordinator.submitMockExam(subjectName, mcqSelections, essayTexts)
  fun saveMockExamWeaknesses(subjectId: Long) = examCoordinator.saveFinishedExamMistakes(subjectId)
  fun resetMockExam() = examCoordinator.resetMockExam()
  fun fetchYouTubeVideos(rawUrl: String) = examCoordinator.fetchYouTubeVideos(rawUrl)
  fun fetchCuratedChannelVideos(channelIdOrUrl: String) = examCoordinator.fetchChannelVideos(channelIdOrUrl)
  fun importYouTubeVideosAsLessons(subjectId: Long, videos: List<FetchedYouTubeVideo>) = examCoordinator.importYouTubeVideosAsLessons(subjectId, videos)
  fun resetYouTubeImport() = examCoordinator.resetYouTubeImport()

  fun pinRescueDayLessons(lessonIds: List<Long>) {
    if (lessonIds.isEmpty()) return
    viewModelScope.launch {
      lessonIds.forEach { repository.setPinnedToday(it, true) }
      showMessage("تم تثبيت ${lessonIds.size} دروس اليوم الأول في خطة اليوم ✓")
    }
  }

  fun markAllNotificationsRead() { viewModelScope.launch { repository.markAllNotificationsRead() } }
  fun clearNotifications() { viewModelScope.launch { repository.clearNotifications(); showMessage("تم مسح سجل الإشعارات") } }

  fun refreshStorageUsage(context: Context) {
    viewModelScope.launch { _storageUsage.value = repository.calculateStorageUsage(context.applicationContext) }
  }

  fun clearExportCache(context: Context) {
    viewModelScope.launch {
      val count = repository.clearExportCache(context.applicationContext)
      _storageUsage.value = repository.calculateStorageUsage(context.applicationContext)
      showMessage(if (count > 0) "تم تنظيف $count ملفات مؤقتة ✓" else "ذاكرة التصدير نظيفة بالفعل")
    }
  }

  fun deleteAllUserData(context: Context) {
    val db = database ?: return
    viewModelScope.launch {
      focusController.exitSession()
      examCoordinator.cancelAll()
      aiCoordinator.cancelAll()
      StudyReminderScheduler.cancel(context.applicationContext)
      repository.deleteAllUserData(context.applicationContext, db, preferencesRepository)
      _storageUsage.value = repository.calculateStorageUsage(context.applicationContext)
      navAndFilter.value = NavAndFilterState(message = "تم حذف جميع البيانات وإعادة ضبط التطبيق")
    }
  }

  fun exportBackupJson(context: Context, uri: Uri) {
    val db = database ?: run { showMessage("تعذر الوصول لقاعدة البيانات"); return }
    viewModelScope.launch {
      try {
        BackupManager.exportToUri(context.applicationContext, uri, db, preferencesRepository)
        showMessage("تم تصدير النسخة الاحتياطية بنجاح ✓")
      } catch (e: Exception) {
        Log.e("StudyViewModel", "Backup export failed", e)
        showMessage(e.localizedMessage ?: "تعذر حفظ النسخة الاحتياطية")
      }
    }
  }

  fun restoreBackupJson(context: Context, uri: Uri) {
    val db = database ?: run { showMessage("تعذر الوصول لقاعدة البيانات"); return }
    viewModelScope.launch {
      try {
        val summary = BackupManager.restoreFromUri(context.applicationContext, uri, db, preferencesRepository)
        val restored = preferencesRepository.preferences.first()
        if (restored.reminderEnabled) {
          StudyReminderScheduler.scheduleDaily(context.applicationContext, restored.reminderHour, restored.reminderMinute)
        } else {
          StudyReminderScheduler.cancel(context.applicationContext)
        }
        val filesSuffix = if (summary.filesCount > 0) " • ${summary.filesCount} ملفات PDF" else ""
        showMessage("تمت الاستعادة ✓ (${summary.subjectsCount} مواد • ${summary.lessonsCount} دروس • ${summary.flashcardsCount} بطاقات$filesSuffix)")
      } catch (e: Exception) {
        Log.e("StudyViewModel", "Backup restore failed", e)
        showMessage(e.localizedMessage ?: "ملف النسخة الاحتياطية غير صالح")
      }
    }
  }

  fun shareTextAsPdf(context: Context, title: String, lines: List<String>) {
    viewModelScope.launch {
      try {
        PdfExportHelper.exportTextAndShare(context, title, lines)
      } catch (e: Exception) {
        Log.e("StudyViewModel", "PDF export failed", e)
        showMessage(e.localizedMessage ?: "تعذر تصدير ملف PDF")
      }
    }
  }

  private fun showMessage(text: String) = navAndFilter.update { it.copy(message = text) }

  override fun onCleared() {
    super.onCleared()
    focusController.cancel()
    aiCoordinator.cancelAll()
    examCoordinator.cancelAll()
  }

  companion object {
    fun factory(
      repository: StudyRepository,
      preferencesRepository: StudyPreferencesRepository,
      database: DuroosyDatabase? = null,
      appContext: Context? = null,
    ): ViewModelProvider.Factory = viewModelFactory {
      initializer { StudyViewModel(repository, preferencesRepository, database, appContext) }
    }
  }
}
