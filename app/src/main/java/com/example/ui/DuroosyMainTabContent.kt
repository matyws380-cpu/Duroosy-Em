package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BacTrack
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.LessonStatus
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyTabContent
import com.example.ui.components.HapticManager
import com.example.ui.components.SoundManager
import com.example.ui.screens.BacklogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SubjectAssistantScreen
import com.example.ui.screens.TodayPlanScreen
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuroosyMainTabScaffold(
  uiState: StudyUiState,
  viewModel: StudyViewModel,
  snackbarHostState: SnackbarHostState,
  onOpenNotifications: () -> Unit,
  onOpenThemeAndBac: () -> Unit,
  onOpenAddSubject: () -> Unit,
  onOpenAddLessonDefault: (Long) -> Unit,
  onEditLesson: (LessonEntity) -> Unit,
  onMoveLesson: (LessonEntity) -> Unit,
  onOpenWeeklyClass: () -> Unit,
  onPlayVideo: (FetchedYouTubeVideo) -> Unit,
  onCycleLessonStatus: (LessonEntity) -> Unit,
  onCompleteLessonWithFeedback: (Long) -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val prefs = uiState.preferences
  val scope = rememberCoroutineScope()
  val drawerState = rememberDrawerState(DrawerValue.Closed)

  fun handleSelectTab(tab: BottomTab) {
    SoundManager.playUiTap(context, prefs.soundEnabled, prefs.uiSoundsEnabled)
    HapticManager.triggerLightTap(view, prefs.hapticsEnabled)
    viewModel.selectTab(tab)
  }

  fun executeNextBestAction(action: NextBestAction) {
    when (action.type) {
      NextBestActionType.URGENT_EXAM_RESCUE -> viewModel.openExamRescue(action.subjectId)
      NextBestActionType.DUE_FLASHCARDS -> {
        val sid = action.subjectId
        if (sid != null) viewModel.openFlashcards(sid)
        else viewModel.openOverlay(AppOverlayRoute.GLOBAL_FLASHCARDS)
      }
      NextBestActionType.UNRESOLVED_ERRORS -> {
        val sid = action.subjectId
        if (sid != null) viewModel.openErrorLog(sid)
        else viewModel.openOverlay(AppOverlayRoute.GLOBAL_ERROR_LOG)
      }
      NextBestActionType.START_FOCUS_LESSON -> {
        val lws = action.lessonWithSubject ?: uiState.pendingLessons.firstOrNull()
        if (lws != null) viewModel.startFocusSession(lws) else viewModel.selectTab(BottomTab.TODAY)
      }
      NextBestActionType.ADD_FIRST_LESSONS -> {
        if (uiState.subjects.isEmpty()) onOpenAddSubject()
        else onOpenAddLessonDefault(uiState.subjects.first().subject.id)
      }
    }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      DuroosyDrawerContent(
        uiState = uiState,
        onOpenNotifications = {
          scope.launch { drawerState.close() }
          onOpenNotifications()
        },
        onOpenOverlay = { route ->
          scope.launch { drawerState.close() }
          viewModel.openOverlay(route)
        },
        onOpenExamRescue = {
          scope.launch { drawerState.close() }
          viewModel.openExamRescue()
        },
      )
    },
  ) {
    CosmicBackground {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp
        val pendingCount = uiState.pendingLessons.size
        val todayRemainingCount = uiState.todayPlanLessons.size

        Scaffold(
          containerColor = Color.Transparent,
          contentColor = MaterialTheme.colorScheme.onBackground,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          topBar = {
            TopAppBar(
              navigationIcon = {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("drawer_menu_button"),
                ) {
                  Icon(Icons.Filled.Menu, contentDescription = "القائمة الجانبية")
                }
              },
              title = {
                Column {
                  Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  if (prefs.bacTrack != BacTrack.NONE) {
                    Text(
                      text = prefs.bacTrack.labelAr,
                      style = MaterialTheme.typography.labelSmall,
                      color = CosmicCyan,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              },
              actions = {
                IconButton(
                  onClick = onOpenNotifications,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_notifications_btn"),
                ) {
                  BadgedBox(
                    badge = {
                      if (uiState.unreadNotificationsCount > 0) {
                        Badge { Text("${uiState.unreadNotificationsCount}") }
                      }
                    }
                  ) {
                    Icon(Icons.Filled.Notifications, contentDescription = "الإشعارات")
                  }
                }
                IconButton(
                  onClick = { viewModel.openExamRescue() },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_rescue_btn"),
                ) {
                  Icon(Icons.Filled.Bolt, contentDescription = "منقذ الامتحانات", tint = CosmicMagenta)
                }
                IconButton(
                  onClick = onOpenThemeAndBac,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_theme_btn"),
                ) {
                  Icon(Icons.Filled.Palette, contentDescription = "تغيير الثيم أو الشعبة", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                  onClick = { viewModel.openOverlay(AppOverlayRoute.SETTINGS) },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_settings_btn"),
                ) {
                  Icon(Icons.Filled.Settings, contentDescription = "الإعدادات")
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = Color.Transparent,
                  titleContentColor = MaterialTheme.colorScheme.onBackground,
                  navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                  actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
          },
          bottomBar = {
            if (!useNavRail) {
              DuroosyBottomBar(
                activeTab = uiState.activeTab,
                todayRemainingCount = todayRemainingCount,
                pendingCount = pendingCount,
                onSelectTab = ::handleSelectTab,
              )
            }
          },
          floatingActionButton = {
            if (uiState.activeTab == BottomTab.HOME || uiState.activeTab == BottomTab.TODAY || uiState.activeTab == BottomTab.BACKLOG) {
              ExtendedFloatingActionButton(
                onClick = {
                  if (uiState.subjects.isEmpty()) onOpenAddSubject()
                  else onOpenAddLessonDefault(uiState.subjects.first().subject.id)
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = {
                  Text(
                    if (uiState.subjects.isEmpty()) stringResource(R.string.add_subject_btn)
                    else stringResource(R.string.add_lesson_btn)
                  )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("main_fab"),
              )
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useNavRail) {
              DuroosyNavRail(
                activeTab = uiState.activeTab,
                todayRemainingCount = todayRemainingCount,
                pendingCount = pendingCount,
                onSelectTab = ::handleSelectTab,
              )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              DuroosyTabContent(
                targetTab = uiState.activeTab,
                tabOrder = { it.ordinal },
                modifier = Modifier.fillMaxSize(),
              ) { tab ->
                when (tab) {
                  BottomTab.HOME -> {
                    HomeScreen(
                      uiState = uiState,
                      onSelectSubject = viewModel::openSubject,
                      onAddSubjectClick = onOpenAddSubject,
                      onAddPresetSubject = { name, colorIndex, iconKey ->
                        viewModel.addSubject(name, colorIndex, iconKey, "")
                      },
                      onStartFocus = viewModel::startFocusSession,
                      onMarkLessonDone = { lesson -> onCompleteLessonWithFeedback(lesson.id) },
                      onOpenExamRescue = { viewModel.openExamRescue() },
                      onNavigateTab = ::handleSelectTab,
                      onNavigateOverlay = { route ->
                        if (route == AppOverlayRoute.SUBJECT_VIDEOS) {
                          val sid = uiState.subjects.firstOrNull()?.subject?.id
                          if (sid != null) viewModel.openSubjectVideos(sid)
                          else viewModel.showFeedback("أضف مادة أولاً لتصفح الفيديوهات")
                        } else {
                          viewModel.openOverlay(route)
                        }
                      },
                      onOpenSubjectVideos = viewModel::openSubjectVideos,
                      onOpenAchievements = { viewModel.openOverlay(AppOverlayRoute.ACHIEVEMENTS) },
                      onOpenNotifications = onOpenNotifications,
                      onExecuteNextBestAction = ::executeNextBestAction,
                      onContinueCurriculumLesson = { lessonId ->
                        viewModel.openCurriculumLesson(lessonId, returnRoute = AppOverlayRoute.NONE)
                      },
                    )
                  }

                  BottomTab.TODAY -> {
                    TodayPlanScreen(
                      uiState = uiState,
                      onSelectDay = viewModel::selectScheduleDay,
                      onAddWeeklyClass = onOpenWeeklyClass,
                      onDeleteWeeklyClass = viewModel::deleteWeeklyClass,
                      onMarkClassAttended = viewModel::markClassAttended,
                      onSendClassToBacklog = viewModel::sendClassToBacklog,
                      onCycleLessonStatus = onCycleLessonStatus,
                      onMarkLessonDone = { lesson -> onCompleteLessonWithFeedback(lesson.id) },
                      onTogglePinToday = viewModel::togglePinnedToday,
                      onToggleReview = viewModel::toggleNeedsReview,
                      onToggleChecklistStep = viewModel::toggleChecklistStep,
                      onStartFocus = viewModel::startFocusSession,
                      onEditLesson = onEditLesson,
                      onDeleteLesson = viewModel::deleteLesson,
                      onDuplicateLesson = viewModel::duplicateLesson,
                      onMoveLessonToSubject = onMoveLesson,
                      onArchiveLesson = { lesson -> viewModel.setLessonArchived(lesson.id, true) },
                      onOpenExamRescue = { viewModel.openExamRescue() },
                      onSetAutoPlanHours = viewModel::setAutoPlanHoursPerDay,
                      onPinSmartDayLessons = viewModel::pinRescueDayLessons,
                      onRebalanceMissed = viewModel::rebalanceMissedBacklog,
                      onExportPlanPdf = { title, lines -> viewModel.shareTextAsPdf(context, title, lines) },
                      onPlayVideo = onPlayVideo,
                      onOpenSubjectVideos = viewModel::openSubjectVideos,
                    )
                  }

                  BottomTab.BACKLOG -> {
                    BacklogScreen(
                      uiState = uiState,
                      onSearchQueryChange = viewModel::setBacklogSearchQuery,
                      onSelectSubjectFilter = viewModel::setBacklogSubjectFilter,
                      onSelectPriorityFilter = viewModel::setBacklogPriorityFilter,
                      onToggleReviewOnly = viewModel::toggleBacklogReviewOnly,
                      onCycleStatus = onCycleLessonStatus,
                      onMarkDone = { lesson -> onCompleteLessonWithFeedback(lesson.id) },
                      onTogglePinToday = viewModel::togglePinnedToday,
                      onToggleReview = viewModel::toggleNeedsReview,
                      onToggleChecklistStep = viewModel::toggleChecklistStep,
                      onStartFocus = viewModel::startFocusSession,
                      onEditLesson = onEditLesson,
                      onDeleteLesson = viewModel::deleteLesson,
                      onDuplicateLesson = viewModel::duplicateLesson,
                      onMoveLessonToSubject = onMoveLesson,
                      onArchiveLesson = { lesson -> viewModel.setLessonArchived(lesson.id, true) },
                      onAddLessonClick = {
                        if (uiState.subjects.isEmpty()) onOpenAddSubject()
                        else onOpenAddLessonDefault(uiState.subjects.first().subject.id)
                      },
                      onOpenExamRescue = { viewModel.openExamRescue() },
                      onPlayVideo = onPlayVideo,
                      onOpenSubjectVideos = viewModel::openSubjectVideos,
                    )
                  }

                  BottomTab.TUTOR -> {
                    SubjectAssistantScreen(
                      subjectGroup = null,
                      allSubjects = uiState.subjects,
                      allFiles = uiState.allFiles,
                      aiState = uiState.aiState,
                      tutorLevel = prefs.aiTutorLevel,
                      tutorChatMessages = uiState.tutorChatMessages,
                      isTutorReplying = uiState.isTutorReplying,
                      isProcessingFile = uiState.isProcessingFile,
                      showBackArrow = false,
                      onBack = {},
                      onSetTutorLevel = viewModel::setAiTutorLevel,
                      onAskTutorChat = { subjName, question, file ->
                        viewModel.askTutorChat(context, subjName, question, file)
                      },
                      onClearTutorChat = viewModel::clearTutorChat,
                      onOpenPdfReader = viewModel::openPdfReader,
                      onOpenPhotoSolver = viewModel::openPhotoSolver,
                      onOpenMockExam = viewModel::openMockExam,
                      onImportTrimmedPdf = { sid, uri, title, start, end ->
                        viewModel.importTrimmedPdf(context, sid, uri, title, start, end)
                      },
                      onConvertImagesToPdf = { sid, uris, title ->
                        viewModel.convertImagesToSubjectPdf(context, sid, uris, title)
                      },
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

                  BottomTab.PROGRESS -> {
                    ProgressScreen(
                      uiState = uiState,
                      onSelectSubject = viewModel::openSubject,
                      onOpenAchievements = { viewModel.openOverlay(AppOverlayRoute.ACHIEVEMENTS) },
                      onOpenGradeCalculator = { viewModel.openOverlay(AppOverlayRoute.GRADE_CALCULATOR) },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
