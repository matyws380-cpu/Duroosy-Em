package com.example.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.curriculum.CurriculumBrowserScreen
import com.example.curriculum.LessonStudyScreen
import com.example.curriculum.PdfLibraryScreen
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.LessonStatus
import com.example.data.SubjectEntity
import com.example.data.SubjectFileEntity
import kotlin.math.absoluteValue
import com.example.ui.components.DuroosyAnimatedScreen
import com.example.ui.components.HapticManager
import com.example.ui.components.SoundManager
import com.example.ui.screens.AboutPrivacyScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ErrorLogScreen
import com.example.ui.screens.ExamRescueScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.GradeCalculatorScreen
import com.example.ui.screens.MemorizationHelperScreen
import com.example.ui.screens.MockExamScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.PhotoSolverScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.ReflectionNotesScreen
import com.example.ui.screens.SettingsAndProfileScreen
import com.example.ui.screens.SubjectAssistantScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.SubjectVideosScreen
import com.example.ui.screens.UpdateCenterScreen
import com.example.update.UpdateRepository
import com.example.update.UpdateState
import com.example.update.UpdateStatusDialog
import kotlinx.coroutines.launch

@Composable
fun DuroosyApp(
  uiState: StudyUiState,
  viewModel: StudyViewModel,
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val prefs = uiState.preferences

  LaunchedEffect(uiState.message) {
    val msg = uiState.message
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  // Quiet reminder on next launch if a verified APK was downloaded earlier and awaits install
  LaunchedEffect(prefs.pendingUpdateVersionCode, prefs.updateInstallCancelled) {
    if (
      prefs.pendingUpdateApkPath.isNotBlank() &&
        java.io.File(prefs.pendingUpdateApkPath).exists() &&
        prefs.pendingUpdateVersionCode > com.example.BuildConfig.VERSION_CODE &&
        prefs.updateInstallCancelled
    ) {
      val result =
        snackbarHostState.showSnackbar(
          message = "تحديث دروسي ${prefs.pendingUpdateVersionName} جاهز للتثبيت الآن",
          actionLabel = "تثبيت الآن",
        )
      if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
        viewModel.openOverlay(AppOverlayRoute.UPDATE_CENTER)
      }
    }
  }

  val photoSolverState by viewModel.photoSolverState.collectAsStateWithLifecycle()
  val mockExamState by viewModel.mockExamState.collectAsStateWithLifecycle()
  val youtubeState by viewModel.youtubeState.collectAsStateWithLifecycle()
  val pageAiState by viewModel.pageAiState.collectAsStateWithLifecycle()
  val storageUsage by viewModel.storageUsage.collectAsStateWithLifecycle()

  var showAddSubjectDialog by remember { mutableStateOf(false) }
  var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  var addLessonDefaultSubjectId by remember { mutableStateOf<Long?>(null) }
  var batchAddSubject by remember { mutableStateOf<SubjectEntity?>(null) }
  var editingLesson by remember { mutableStateOf<LessonEntity?>(null) }
  var movingLesson by remember { mutableStateOf<LessonEntity?>(null) }
  var showWeeklyClassDialog by remember { mutableStateOf(false) }
  var showThemeAndBacDialog by remember { mutableStateOf(false) }
  var showYouTubeDialog by remember { mutableStateOf(false) }
  var youtubeDefaultSubjectId by remember { mutableStateOf<Long?>(null) }
  var playingVideo by remember { mutableStateOf<FetchedYouTubeVideo?>(null) }
  var showNotificationsSheet by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
  val activeCurriculumPdfAssetId by viewModel.activeCurriculumPdfAssetId.collectAsStateWithLifecycle()
  val pdfReaderInitialPage1Based by viewModel.pdfReaderInitialPage1Based.collectAsStateWithLifecycle()
  val curriculumProgress by com.example.curriculum.CurriculumProgressStore.progress.collectAsStateWithLifecycle()
  var didRunAutoUpdateCheck by remember { mutableStateOf(false) }

  // Automatic silent update check on app launch (app APK + optional cloud curriculum manifest)
  LaunchedEffect(prefs.hasCompletedOnboarding, prefs.autoCheckUpdates) {
    if (!prefs.hasCompletedOnboarding || didRunAutoUpdateCheck) return@LaunchedEffect
    didRunAutoUpdateCheck = true
    if (prefs.autoCheckUpdates) {
      val result = UpdateRepository.checkForUpdatesDetailed(context.applicationContext, com.example.BuildConfig.VERSION_CODE)
      viewModel.recordUpdateCheck()
      if (result is com.example.update.UpdateCenterState.Available) {
        val info = result.info
        if (result.isForced || info.versionCode > prefs.skippedUpdateVersionCode) {
          updateState = UpdateState.Available(info)
        }
      }
    }
    val cmsResult = com.example.curriculum.CurriculumCmsSync.syncManifestIfAvailable(context.applicationContext)
    if (cmsResult is com.example.curriculum.CmsSyncResult.Updated) {
      snackbarHostState.showSnackbar("تم تحديث المنهج تلقائياً (${cmsResult.versionTag} • ${cmsResult.lessonsCount} درساً)")
    }
  }

  fun completeLessonWithFeedback(lessonId: Long) {
    viewModel.setLessonStatus(lessonId, LessonStatus.DONE)
    SoundManager.playLessonComplete(context, prefs.soundEnabled, prefs.uiSoundsEnabled)
    HapticManager.triggerSuccess(context, prefs.hapticsEnabled)
  }

  fun cycleLessonStatus(lesson: LessonEntity) {
    val next =
      when (lesson.status) {
        LessonStatus.BACKLOG -> LessonStatus.IN_PROGRESS
        LessonStatus.IN_PROGRESS -> LessonStatus.DONE
        LessonStatus.DONE -> LessonStatus.BACKLOG
      }
    if (next == LessonStatus.DONE) {
      completeLessonWithFeedback(lesson.id)
    } else {
      viewModel.setLessonStatus(lesson.id, next)
    }
  }

  if (!prefs.hasCompletedOnboarding && uiState.subjects.isEmpty()) {
    OnboardingScreen(
      initialStep = prefs.onboardingSavedStep,
      initialStudentName = prefs.studentName,
      initialCountry = prefs.country,
      initialStage = prefs.studyStage,
      initialTrack = prefs.bacTrack,
      onStepChange = viewModel::saveOnboardingStep,
      onComplete = viewModel::completeOnboarding,
    )
    return
  }

  DuroosyGlobalDialogs(
    subjects = uiState.subjects.map { it.subject },
    selectedScheduleDay = uiState.selectedScheduleDay,
    currentTheme = prefs.themeStyle,
    currentDarkMode = prefs.darkMode,
    currentTrack = prefs.bacTrack,
    youtubeState = youtubeState,
    showAddSubjectDialog = showAddSubjectDialog,
    editingSubject = editingSubject,
    batchAddSubject = batchAddSubject,
    addLessonDefaultSubjectId = addLessonDefaultSubjectId,
    editingLesson = editingLesson,
    movingLesson = movingLesson,
    showWeeklyClassDialog = showWeeklyClassDialog,
    showThemeAndBacDialog = showThemeAndBacDialog,
    showYouTubeDialog = showYouTubeDialog,
    youtubeDefaultSubjectId = youtubeDefaultSubjectId,
    playingVideo = playingVideo,
    onDismissSubjectDialog = {
      showAddSubjectDialog = false
      editingSubject = null
    },
    onSaveSubject = { name, colorIndex, iconKey, targetNote, examDateMillis ->
      val current = editingSubject
      if (current == null) {
        viewModel.addSubject(name, colorIndex, iconKey, targetNote, examDateMillis)
      } else {
        viewModel.updateSubject(
          current.copy(
            name = name,
            colorIndex = colorIndex,
            iconKey = iconKey,
            targetNote = targetNote,
            examDateMillis = examDateMillis,
          )
        )
      }
      showAddSubjectDialog = false
      editingSubject = null
    },
    onDismissBatchAdd = { batchAddSubject = null },
    onConfirmBatchAdd = { subjectId, rawLines, status, priority, estimatedMinutes ->
      viewModel.addLessonsBatch(subjectId, rawLines, status, priority, estimatedMinutes)
      batchAddSubject = null
    },
    onDismissLessonDialog = {
      addLessonDefaultSubjectId = null
      editingLesson = null
    },
    onSaveLesson = {
      subjectId, title, notes, resourceUrl, pageRef, status, priority, difficulty, estimatedMinutes, isPinnedToday ->
      val current = editingLesson
      if (current == null) {
        viewModel.addLesson(
          subjectId, title, notes, resourceUrl, pageRef, status, priority, difficulty, estimatedMinutes, isPinnedToday
        )
      } else {
        viewModel.updateLesson(
          current.copy(
            subjectId = subjectId,
            title = title,
            notes = notes,
            resourceUrl = resourceUrl,
            pageRef = pageRef,
            status = status,
            priority = priority,
            difficulty = difficulty,
            estimatedMinutes = estimatedMinutes,
            isPinnedToday = isPinnedToday,
          )
        )
      }
      addLessonDefaultSubjectId = null
      editingLesson = null
    },
    onDismissMoveLesson = { movingLesson = null },
    onConfirmMoveLesson = { lessonId, newSubjectId ->
      viewModel.moveLessonToSubject(lessonId, newSubjectId)
      movingLesson = null
    },
    onDismissWeeklyClass = { showWeeklyClassDialog = false },
    onSaveWeeklyClass = { subjectId, dayIndex, hour, minute, locationNote ->
      viewModel.addWeeklyClass(subjectId, dayIndex, hour, minute, locationNote)
      showWeeklyClassDialog = false
    },
    onSelectTheme = viewModel::setThemeStyle,
    onSelectDarkMode = viewModel::setDarkMode,
    onApplyTrack = viewModel::applyBacTrack,
    onDismissThemeBac = { showThemeAndBacDialog = false },
    onFetchYouTube = viewModel::fetchYouTubeVideos,
    onImportYouTube = { sid, videos ->
      viewModel.importYouTubeVideosAsLessons(sid, videos)
      showYouTubeDialog = false
    },
    onDismissYouTube = {
      viewModel.resetYouTubeImport()
      showYouTubeDialog = false
    },
    onDismissVideoPlayer = { playingVideo = null },
  )

  if (showNotificationsSheet) {
    NotificationsInboxSheet(
      notifications = uiState.appNotifications,
      onMarkAllRead = viewModel::markAllNotificationsRead,
      onClearAll = viewModel::clearNotifications,
      onDismiss = { showNotificationsSheet = false },
    )
  }

  UpdateStatusDialog(
    state = updateState,
    onDownload = { info ->
      updateState = UpdateState.Downloading(info, 0)
      scope.launch {
        runCatching {
          UpdateRepository.downloadAndVerifyApk(context.applicationContext, info) { pct ->
            updateState = UpdateState.Downloading(info, pct)
          }
        }.onSuccess { file ->
          updateState = UpdateState.ReadyToInstall(info, file.absolutePath)
        }.onFailure { err ->
          updateState = UpdateState.Error(err.localizedMessage ?: "تعذر تنزيل التحديث")
        }
      }
    },
    onSkipVersion = { versionCode ->
      viewModel.skipUpdateVersion(versionCode)
      updateState = UpdateState.Idle
    },
    onDismiss = { updateState = UpdateState.Idle },
    onOpenUpdateCenter = {
      updateState = UpdateState.Idle
      viewModel.openOverlay(AppOverlayRoute.UPDATE_CENTER)
    },
    onRetryCheck = {
      updateState = UpdateState.Checking
      scope.launch {
        updateState = UpdateRepository.checkForUpdates(com.example.BuildConfig.VERSION_CODE)
        viewModel.recordUpdateCheck()
      }
    },
  )

  val focusLesson = uiState.focusTimer.lessonWithSubject
  val photoSolverSubject = uiState.photoSolverSubject
  val mockExamSubject = uiState.mockExamSubject
  val errorLogSubject = uiState.errorLogSubject
  val assistantSubject = uiState.assistantSubject
  val flashcardsSubject = uiState.flashcardsSubject
  val selectedSubject = uiState.selectedSubject
  val readingFile = uiState.readingFile
  val videosSubjectId = uiState.videosSubjectId

  val routeKey =
    when {
      focusLesson != null -> "FOCUS_${focusLesson.lesson.id}"
      uiState.overlayRoute == AppOverlayRoute.PDF_READER && readingFile != null -> "PDF_READER_${readingFile.id}"
      uiState.overlayRoute == AppOverlayRoute.SUBJECT_VIDEOS -> "SUBJECT_VIDEOS_${videosSubjectId ?: 0L}"
      uiState.overlayRoute == AppOverlayRoute.ACHIEVEMENTS -> "ACHIEVEMENTS"
      uiState.overlayRoute == AppOverlayRoute.SETTINGS -> "SETTINGS"
      uiState.overlayRoute == AppOverlayRoute.GRADE_CALCULATOR -> "GRADE_CALCULATOR"
      uiState.overlayRoute == AppOverlayRoute.ABOUT_PRIVACY -> "ABOUT_PRIVACY"
      uiState.overlayRoute == AppOverlayRoute.GLOBAL_FLASHCARDS -> "GLOBAL_FLASHCARDS"
      uiState.overlayRoute == AppOverlayRoute.GLOBAL_ERROR_LOG -> "GLOBAL_ERROR_LOG"
      uiState.overlayRoute == AppOverlayRoute.GLOBAL_MOCK_EXAM -> "GLOBAL_MOCK_EXAM"
      uiState.overlayRoute == AppOverlayRoute.GLOBAL_AI_LIBRARY -> "GLOBAL_AI_LIBRARY"
      uiState.overlayRoute == AppOverlayRoute.MEMORIZATION -> "MEMORIZATION"
      uiState.overlayRoute == AppOverlayRoute.REFLECTIONS -> "REFLECTIONS"
      uiState.overlayRoute == AppOverlayRoute.QUESTION_BANK -> "QUESTION_BANK"
      uiState.overlayRoute == AppOverlayRoute.UPDATE_CENTER -> "UPDATE_CENTER"
      uiState.overlayRoute == AppOverlayRoute.COMMUNITY || uiState.overlayRoute == AppOverlayRoute.COMMUNITY_ADMIN -> "COMMUNITY"
      uiState.overlayRoute == AppOverlayRoute.CURRICULUM_BROWSER -> "CURRICULUM_BROWSER"
      uiState.overlayRoute == AppOverlayRoute.PDF_LIBRARY -> "PDF_LIBRARY_${uiState.activePdfSubjectFilter.orEmpty()}"
      uiState.overlayRoute == AppOverlayRoute.LESSON_STUDY && uiState.activeCurriculumLessonId != null -> "LESSON_STUDY_${uiState.activeCurriculumLessonId}"
      uiState.showExamRescue -> "EXAM_RESCUE"
      photoSolverSubject != null -> "PHOTO_SOLVER_${photoSolverSubject.subject.id}"
      mockExamSubject != null -> "MOCK_EXAM_${mockExamSubject.subject.id}"
      errorLogSubject != null -> "ERROR_LOG_${errorLogSubject.subject.id}"
      assistantSubject != null -> "ASSISTANT_${assistantSubject.subject.id}"
      flashcardsSubject != null -> "FLASHCARDS_${flashcardsSubject.subject.id}"
      selectedSubject != null -> "SUBJECT_${selectedSubject.subject.id}"
      else -> "MAIN"
    }

  DuroosyAnimatedScreen(
    targetState = routeKey,
    contentKey = { it },
    modifier = Modifier.fillMaxSize(),
  ) { targetRoute ->
    when {
      targetRoute.startsWith("FOCUS_") && focusLesson != null -> {
        FocusTimerScreen(
          focusState = uiState.focusTimer,
          vibrateOnTimerEnd = prefs.vibrateOnTimerEnd,
          soundEnabled = prefs.soundEnabled,
          ambientVolume = prefs.ambientVolume,
          onAmbientVolumeChange = { vol ->
            viewModel.setAudioAndHaptics(prefs.soundEnabled, prefs.uiSoundsEnabled, vol, prefs.hapticsEnabled)
          },
          hapticsEnabled = prefs.hapticsEnabled,
          onSelectDurationMinutes = viewModel::setFocusDurationMinutes,
          onAddMinutesDelta = viewModel::addFocusMinutesDelta,
          onToggleRunning = viewModel::toggleFocusRunning,
          onReset = viewModel::resetFocusTimer,
          onCompleteLesson = viewModel::completeFocusedLesson,
          onExit = viewModel::exitFocusSession,
        )
      }

      targetRoute.startsWith("PDF_READER_") && readingFile != null -> {
        val subjName =
          uiState.subjects.firstOrNull { it.subject.id == readingFile.subjectId }?.subject?.name ?: "الكتاب الرسمي"
        val roomBookmark by viewModel.observePdfBookmark(readingFile.id).collectAsStateWithLifecycle(initialValue = null)
        val officialAssetId = activeCurriculumPdfAssetId
        val officialBookmark =
          officialAssetId?.let { assetId ->
            curriculumProgress.pdfBookmarks[assetId]?.let { bm ->
              val notesObj = org.json.JSONObject()
              bm.pageNotes.forEach { (p, note) -> notesObj.put(p.toString(), note) }
              com.example.data.PdfBookmarkEntity(
                fileId = readingFile.id,
                lastPage = bm.lastPage,
                bookmarkedPagesCsv = bm.bookmarkedPages.sorted().joinToString(","),
                pageNotesJson = notesObj.toString(),
                updatedAt = bm.updatedAtMillis,
              )
            }
          }
        PdfReaderScreen(
          file = readingFile,
          subjectName = subjName,
          bookmark = if (officialAssetId != null) officialBookmark else roomBookmark,
          pageAiState = pageAiState,
          allowBookmarksOverride = officialAssetId != null,
          initialPageOverride1Based = pdfReaderInitialPage1Based,
          onSaveBookmark = { updated ->
            if (officialAssetId != null) {
              val pages =
                updated.bookmarkedPagesCsv
                  .split(",")
                  .mapNotNull { it.trim().toIntOrNull() }
                  .toSet()
              val notesMap = mutableMapOf<Int, String>()
              runCatching {
                val obj = org.json.JSONObject(updated.pageNotesJson)
                val keys = obj.keys()
                while (keys.hasNext()) {
                  val k = keys.next()
                  val page = k.toIntOrNull() ?: continue
                  val text = obj.optString(k, "").trim()
                  if (text.isNotEmpty()) notesMap[page] = text
                }
              }
              scope.launch {
                com.example.curriculum.CurriculumProgressStore.savePdfBookmark(
                  context = context,
                  assetId = officialAssetId,
                  lastPage = updated.lastPage,
                  bookmarkedPages = pages,
                  pageNotes = notesMap,
                )
              }
            } else {
              viewModel.savePdfBookmark(updated)
            }
          },
          onExplainPageBitmap = { pageNum, bmp, q ->
            viewModel.explainPdfPageBitmap(subjName, readingFile.title, pageNum, bmp, q)
          },
          onResetPageAi = viewModel::resetPageAi,
          onBack = viewModel::closePdfReader,
          onAskTutorOnPage = { file, pageNumber ->
            viewModel.selectTab(BottomTab.TUTOR)
            viewModel.askTutorChat(
              context = context,
              subjectName = subjName,
              question = "اشرح لي صفحة رقم $pageNumber من ملزمة ${file.title} بأسلوب واضح ومنظم",
              file = file,
            )
          },
        )
      }

      targetRoute.startsWith("SUBJECT_VIDEOS_") -> {
        SubjectVideosScreen(
          subjects = uiState.subjects,
          initialSubjectId = videosSubjectId,
          initialSearchQuery = uiState.videosSearchQuery,
          youtubeState = youtubeState,
          onBack = viewModel::closeSubjectVideos,
          onFetchChannelVideos = viewModel::fetchCuratedChannelVideos,
          onFetchUrlVideos = viewModel::fetchYouTubeVideos,
          onImportVideoAsLesson = { sid, video -> viewModel.importYouTubeVideosAsLessons(sid, listOf(video)) },
          onPlayVideoInApp = { video -> playingVideo = video },
        )
      }

      targetRoute == "ACHIEVEMENTS" -> {
        AchievementsScreen(uiState = uiState, onBack = viewModel::closeOverlay)
      }

      targetRoute == "SETTINGS" -> {
        SettingsAndProfileScreen(
          uiState = uiState,
          storageUsage = storageUsage,
          onBack = viewModel::closeOverlay,
          onSetStudentName = viewModel::setStudentName,
          onSetThemeStyle = viewModel::setThemeStyle,
          onSetDarkMode = viewModel::setDarkMode,
          onSetAiTutorLevel = viewModel::setAiTutorLevel,
          onSetCurriculumRegion = viewModel::setCurriculumRegion,
          onOpenTrackSelector = { showThemeAndBacDialog = true },
          onUpdateDailyGoal = viewModel::updateDailyGoal,
          onSetAutoPlanHours = viewModel::setAutoPlanHoursPerDay,
          onSetDefaultFocusMinutes = viewModel::setDefaultFocusMinutes,
          onSetVibrate = viewModel::setVibrateOnTimerEnd,
          onUpdateReminder = { enabled, hour, minute ->
            viewModel.updateReminderSettings(context, enabled, hour, minute)
          },
          onExportBackupUri = { uri -> viewModel.exportBackupJson(context, uri) },
          onRestoreBackupUri = { uri -> viewModel.restoreBackupJson(context, uri) },
          onSetUiPreferences = viewModel::setUiPreferences,
          onSetAppLanguage = viewModel::setAppLanguage,
          onSetAudioAndHaptics = viewModel::setAudioAndHaptics,
          onSetQuietHours = viewModel::setQuietHours,
          onSetRestWeekDays = viewModel::setRestWeekDays,
          onToggleHomeSectionVisibility = viewModel::toggleHomeSectionVisibility,
          onRefreshStorageUsage = { viewModel.refreshStorageUsage(context) },
          onClearExportCache = { viewModel.clearExportCache(context) },
          onDeleteAllData = { viewModel.deleteAllUserData(context) },
          onSetDynamicColorEnabled = viewModel::setDynamicColorEnabled,
          onSetAiVoiceSpeed = viewModel::setAiVoiceSpeed,
          onCheckForUpdates = {
            viewModel.openOverlay(AppOverlayRoute.UPDATE_CENTER)
          },
          onOpenCommunity = { viewModel.openOverlay(AppOverlayRoute.COMMUNITY) },
          onUpdateSettingsChange = viewModel::setUpdateSettings,
          onPickCustomBackground = { uri -> viewModel.setCustomBackgroundImage(context, uri) },
          onClearCustomBackground = { viewModel.clearCustomBackgroundImage(context) },
          onSetCustomBackgroundStyle = viewModel::setCustomBackgroundStyle,
          onOpenGradeCalculator = { viewModel.openOverlay(AppOverlayRoute.GRADE_CALCULATOR) },
          onOpenAboutPrivacy = { viewModel.openOverlay(AppOverlayRoute.ABOUT_PRIVACY) },
        )
      }

      targetRoute == "UPDATE_CENTER" -> {
        UpdateCenterScreen(
          prefs = prefs,
          onBack = viewModel::closeOverlay,
          onRecordCheck = viewModel::recordUpdateCheck,
          onUpdateSettingsChange = viewModel::setUpdateSettings,
          onMarkInstallCancelled = viewModel::setUpdateInstallCancelled,
          onClearPendingUpdate = viewModel::clearPendingUpdateState,
          onOpenBackupExport = { viewModel.openOverlay(AppOverlayRoute.SETTINGS) },
        )
      }

      targetRoute == "COMMUNITY" -> {
        CommunityScreen(
          studentNameFallback = prefs.studentName,
          notificationsEnabled = prefs.updateNotificationsEnabled,
          onBack = viewModel::closeOverlay,
          onShowMessage = viewModel::showFeedback,
        )
      }

      targetRoute == "CURRICULUM_BROWSER" -> {
        CurriculumBrowserScreen(
          onOpenLesson = { lessonId ->
            viewModel.openCurriculumLesson(lessonId, returnRoute = AppOverlayRoute.CURRICULUM_BROWSER)
          },
          onOpenPdfLibrary = { subjId ->
            viewModel.openPdfLibrary(subjId, returnRoute = AppOverlayRoute.CURRICULUM_BROWSER)
          },
          onBack = viewModel::closeOverlay,
        )
      }

      targetRoute.startsWith("PDF_LIBRARY_") -> {
        PdfLibraryScreen(
          initialSubjectId = uiState.activePdfSubjectFilter,
          onOpenDownloadedPdf = { asset, localPath, sizeBytes ->
            val transientId = -((asset.assetId.hashCode().toLong().absoluteValue) + 1L)
            val entity =
              SubjectFileEntity(
                id = transientId,
                subjectId = 0L,
                title = asset.title,
                filePath = localPath,
                pageCount = 1,
                sizeBytes = sizeBytes,
                sourceType = "OFFICIAL_CURRICULUM_PDF",
              )
            viewModel.openOfficialCurriculumPdf(asset.assetId, entity)
          },
          onBack = viewModel::navigateBackFromPdfLibrary,
        )
      }

      targetRoute.startsWith("LESSON_STUDY_") && uiState.activeCurriculumLessonId != null -> {
        LessonStudyScreen(
          lessonId = requireNotNull(uiState.activeCurriculumLessonId),
          onNavigateToLesson = { nextId -> viewModel.openCurriculumLesson(nextId, returnRoute = AppOverlayRoute.CURRICULUM_BROWSER) },
          onOpenPdfLibrary = { subjId ->
            viewModel.openPdfLibrary(subjId, returnRoute = AppOverlayRoute.LESSON_STUDY)
          },
          onOpenPdfAssetDirectly = { asset, localPath, sizeBytes, initialPage ->
            val transientId = -((asset.assetId.hashCode().toLong().absoluteValue) + 1L)
            val entity =
              SubjectFileEntity(
                id = transientId,
                subjectId = 0L,
                title = asset.title,
                filePath = localPath,
                pageCount = 1,
                sizeBytes = sizeBytes,
                sourceType = "OFFICIAL_CURRICULUM_PDF",
              )
            viewModel.openOfficialCurriculumPdf(
              assetId = asset.assetId,
              file = entity,
              returnRoute = AppOverlayRoute.LESSON_STUDY,
              initialPage1Based = initialPage,
            )
          },
          onOpenInAppVideoSearch = { query ->
            val matchedSubject =
              uiState.subjects.firstOrNull { g ->
                query.contains(g.subject.name, ignoreCase = true) ||
                  g.subject.name.contains(query.take(6), ignoreCase = true)
              } ?: uiState.subjects.firstOrNull()
            viewModel.openSubjectVideos(matchedSubject?.subject?.id ?: 0L, initialQuery = query)
          },
          onAskDorry = { subjectTitle, lessonTitle, summaryHint ->
            viewModel.askDorryAboutLesson(context, subjectTitle, lessonTitle, summaryHint)
          },
          onBack = viewModel::navigateBackFromCurriculumLesson,
        )
      }

      targetRoute == "GRADE_CALCULATOR" -> {
        GradeCalculatorScreen(
          uiState = uiState,
          onBack = { viewModel.openOverlay(AppOverlayRoute.SETTINGS) },
          onUpdateSubjectGrade = viewModel::updateSubjectGrade,
        )
      }

      targetRoute == "ABOUT_PRIVACY" -> {
        AboutPrivacyScreen(onBack = { viewModel.openOverlay(AppOverlayRoute.SETTINGS) })
      }

      targetRoute == "GLOBAL_FLASHCARDS" || (targetRoute.startsWith("FLASHCARDS_") && flashcardsSubject != null) -> {
        FlashcardsScreen(
          subjectGroup = flashcardsSubject,
          allSubjects = uiState.subjects,
          allFlashcards = uiState.allFlashcards,
          onBack = viewModel::closeFlashcards,
          onAddFlashcard = viewModel::addFlashcard,
          onUpdateFlashcard = viewModel::updateFlashcard,
          onReviewSm2 = viewModel::reviewFlashcardSm2,
          onDeleteFlashcard = viewModel::deleteFlashcard,
        )
      }

      targetRoute == "GLOBAL_ERROR_LOG" || (targetRoute.startsWith("ERROR_LOG_") && errorLogSubject != null) -> {
        ErrorLogScreen(
          subjectGroup = errorLogSubject,
          allSubjects = uiState.subjects,
          allErrorNotes = uiState.allErrorNotes,
          onBack = viewModel::closeErrorLog,
          onAddManualError = viewModel::addManualErrorNote,
          onToggleResolved = viewModel::toggleErrorNoteResolved,
          onMarkErrorNoteReviewed = viewModel::markErrorNoteReviewed,
          onDeleteNote = viewModel::deleteErrorNote,
          onExportErrorsPdf = { title, lines -> viewModel.shareTextAsPdf(context, title, lines) },
        )
      }

      targetRoute == "GLOBAL_MOCK_EXAM" || (targetRoute.startsWith("MOCK_EXAM_") && mockExamSubject != null) -> {
        MockExamScreen(
          subjectGroup = mockExamSubject,
          allSubjects = uiState.subjects,
          allExamAttempts = uiState.allExamAttempts,
          mockExamState = mockExamState,
          mockExamDraft = uiState.mockExamDraft,
          onBack = viewModel::closeMockExam,
          onOpenAssistant = { sid ->
            viewModel.closeMockExam()
            viewModel.openAssistant(sid)
          },
          onResumeDraft = { draft -> viewModel.resumeSavedExamDraft(draft) },
          onDiscardDraft = viewModel::discardSavedExamDraft,
          onStartExam = { sid, sName, files, count, durationMins, mode, difficulty ->
            viewModel.startMockExam(
              subjectName = sName,
              files = files,
              questionCount = count,
              durationMinutes = durationMins,
              mode = mode,
              difficulty = difficulty,
              subjectId = sid,
            )
          },
          onSelectMcqOption = viewModel::selectExamMcqOption,
          onUpdateEssayAnswer = viewModel::updateExamEssayAnswer,
          onSubmitExam = viewModel::submitMockExam,
          onSaveMistakes = viewModel::saveMockExamWeaknesses,
          onResetExam = viewModel::resetMockExam,
          onExportResultPdf = { title, lines -> viewModel.shareTextAsPdf(context, title, lines) },
        )
      }

      targetRoute == "GLOBAL_AI_LIBRARY" || (targetRoute.startsWith("ASSISTANT_") && assistantSubject != null) -> {
        SubjectAssistantScreen(
          subjectGroup = assistantSubject,
          allSubjects = uiState.subjects,
          allFiles = uiState.allFiles,
          aiState = uiState.aiState,
          tutorLevel = prefs.aiTutorLevel,
          tutorChatMessages = uiState.tutorChatMessages,
          isTutorReplying = uiState.isTutorReplying,
          isProcessingFile = uiState.isProcessingFile,
          showBackArrow = true,
          onBack = viewModel::closeAssistant,
          onSetTutorLevel = viewModel::setAiTutorLevel,
          onAskTutorChat = { subjName, question, file -> viewModel.askTutorChat(context, subjName, question, file) },
          onClearTutorChat = viewModel::clearTutorChat,
          onOpenPdfReader = viewModel::openPdfReader,
          onOpenPhotoSolver = viewModel::openPhotoSolver,
          onOpenMockExam = viewModel::openMockExam,
          onImportTrimmedPdf = { sid, uri, title, start, end -> viewModel.importTrimmedPdf(context, sid, uri, title, start, end) },
          onConvertImagesToPdf = { sid, uris, title -> viewModel.convertImagesToSubjectPdf(context, sid, uris, title) },
          onDeleteFile = viewModel::deleteSubjectFile,
          onExplainFile = viewModel::explainHandoutWithAi,
          onGenerateQuiz = viewModel::generateQuizFromHandout,
          onExtractStudyPack = viewModel::extractStudyPackFromHandout,
          onExtractFormulaSheet = viewModel::extractFormulaSheetWithAi,
          onSaveExtractedPack = viewModel::saveExtractedStudyPack,
          onSaveQuizMistakes = viewModel::saveQuizMistakesToErrorLog,
          onResetAiState = viewModel::resetAiState,
          onShowFeedback = viewModel::showFeedback,
          tutorErrorMessage = uiState.tutorErrorMessage,
          aiStyleHint = prefs.aiStyleHint,
          aiVoiceSpeed = prefs.aiVoiceSpeed,
          onSetAiStyleHint = viewModel::setAiStyleHint,
          onSaveReplyAsNote = { sid, title, body ->
            viewModel.addReflectionNote(sid, title, body, "")
          },
          onDismissTutorError = viewModel::clearTutorError,
        )
      }

      targetRoute == "MEMORIZATION" -> {
        MemorizationHelperScreen(
          uiState = uiState,
          onBack = viewModel::closeOverlay,
          onAddItem = viewModel::addMemorizationItem,
          onUpdateItem = viewModel::updateMemorizationItem,
          onDeleteItem = viewModel::deleteMemorizationItem,
        )
      }

      targetRoute == "REFLECTIONS" -> {
        ReflectionNotesScreen(
          uiState = uiState,
          onBack = viewModel::closeOverlay,
          onAddNote = viewModel::addReflectionNote,
          onDeleteNote = viewModel::deleteReflectionNote,
        )
      }

      targetRoute == "QUESTION_BANK" -> {
        QuestionBankScreen(
          uiState = uiState,
          onBack = viewModel::closeOverlay,
          onOpenFlashcards = { viewModel.openOverlay(AppOverlayRoute.GLOBAL_FLASHCARDS) },
          onOpenErrorLog = { viewModel.openOverlay(AppOverlayRoute.GLOBAL_ERROR_LOG) },
        )
      }

      targetRoute == "EXAM_RESCUE" -> {
        ExamRescueScreen(
          uiState = uiState,
          initialSubjectId = uiState.examRescueSubjectId,
          onBack = viewModel::closeExamRescue,
          onPinDayOneLessons = viewModel::pinRescueDayLessons,
          onOpenMockExam = { subjId ->
            viewModel.closeExamRescue()
            viewModel.openMockExam(subjId)
          },
          onExportRescuePdf = { title, lines -> viewModel.shareTextAsPdf(context, title, lines) },
        )
      }

      targetRoute.startsWith("PHOTO_SOLVER_") && photoSolverSubject != null -> {
        PhotoSolverScreen(
          subjectGroup = photoSolverSubject,
          photoSolverState = photoSolverState,
          onBack = viewModel::closePhotoSolver,
          onAnalyzePhoto = { uri, checkMySolution, note ->
            viewModel.solvePhotoProblem(context, photoSolverSubject.subject.name, uri, checkMySolution, note)
          },
          onSaveToErrorLog = { hint, solution ->
            viewModel.savePhotoMistakeToErrorLog(photoSolverSubject.subject.id, hint, solution)
          },
          onResetState = viewModel::resetPhotoSolver,
        )
      }

      targetRoute.startsWith("SUBJECT_") && selectedSubject != null -> {
        SubjectDetailScreen(
          subjectGroup = selectedSubject,
          activeFilter = uiState.subjectLessonFilter,
          onFilterChange = viewModel::setSubjectLessonFilter,
          onBack = viewModel::closeSubject,
          onOpenFlashcards = { viewModel.openFlashcards(selectedSubject.subject.id) },
          onOpenAssistant = { viewModel.openAssistant(selectedSubject.subject.id) },
          onOpenErrorLog = { viewModel.openErrorLog(selectedSubject.subject.id) },
          onOpenPhotoSolver = { viewModel.openPhotoSolver(selectedSubject.subject.id) },
          onOpenMockExam = { viewModel.openMockExam(selectedSubject.subject.id) },
          onOpenSubjectVideos = { viewModel.openSubjectVideos(selectedSubject.subject.id) },
          onOpenYouTubeImport = {
            youtubeDefaultSubjectId = selectedSubject.subject.id
            viewModel.resetYouTubeImport()
            showYouTubeDialog = true
          },
          onOpenExamRescue = { viewModel.openExamRescue(selectedSubject.subject.id) },
          onOpenPdfReader = viewModel::openPdfReader,
          onPlayVideo = { video -> playingVideo = video },
          onAddLesson = { addLessonDefaultSubjectId = selectedSubject.subject.id },
          onBatchAddLessons = { batchAddSubject = selectedSubject.subject },
          onEditSubject = { editingSubject = selectedSubject.subject },
          onDeleteSubject = { viewModel.deleteSubject(selectedSubject.subject) },
          onCycleLessonStatus = ::cycleLessonStatus,
          onMarkLessonDone = ::completeLessonWithFeedback,
          onTogglePinToday = viewModel::togglePinnedToday,
          onToggleReview = viewModel::toggleNeedsReview,
          onToggleChecklistStep = viewModel::toggleChecklistStep,
          onStartFocus = viewModel::startFocusSession,
          onEditLesson = { editingLesson = it },
          onDeleteLesson = viewModel::deleteLesson,
          onDuplicateLesson = viewModel::duplicateLesson,
          onMoveLessonToSubject = { movingLesson = it },
          onArchiveLesson = { lesson -> viewModel.setLessonArchived(lesson.id, true) },
        )
      }

      else -> {
        DuroosyMainTabScaffold(
          uiState = uiState,
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          onOpenNotifications = { showNotificationsSheet = true },
          onOpenThemeAndBac = { showThemeAndBacDialog = true },
          onOpenAddSubject = { showAddSubjectDialog = true },
          onOpenAddLessonDefault = { addLessonDefaultSubjectId = it },
          onEditLesson = { editingLesson = it },
          onMoveLesson = { movingLesson = it },
          onOpenWeeklyClass = { showWeeklyClassDialog = true },
          onPlayVideo = { playingVideo = it },
          onCycleLessonStatus = ::cycleLessonStatus,
          onCompleteLessonWithFeedback = ::completeLessonWithFeedback,
        )
      }
    }
  }
}
