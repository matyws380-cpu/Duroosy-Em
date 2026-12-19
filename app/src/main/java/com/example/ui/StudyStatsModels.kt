package com.example.ui

import com.example.ai.ExtractedStudyPack
import com.example.ai.GeneratedQuizQuestion
import com.example.ai.QuizDifficultyAr
import com.example.data.AppNotificationEntity
import com.example.data.ErrorNoteEntity
import com.example.data.ExamAttemptEntity
import com.example.data.FlashcardEntity
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.MemorizationItemEntity
import com.example.data.MockExamDraftEntity
import com.example.data.ReflectionNoteEntity
import com.example.data.StudySessionEntity
import com.example.data.StudyUserPreferences
import com.example.data.StudyWeekDay
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.data.WeeklyClassWithSubject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class BottomTab {
  HOME,
  TODAY,
  BACKLOG,
  TUTOR,
  PROGRESS,
}

enum class AppOverlayRoute {
  NONE,
  GLOBAL_FLASHCARDS,
  GLOBAL_ERROR_LOG,
  GLOBAL_MOCK_EXAM,
  GLOBAL_AI_LIBRARY,
  PDF_READER,
  SUBJECT_VIDEOS,
  ACHIEVEMENTS,
  SETTINGS,
  GRADE_CALCULATOR,
  ABOUT_PRIVACY,
  MEMORIZATION,
  REFLECTIONS,
  QUESTION_BANK,
  UPDATE_CENTER,
  COMMUNITY,
  COMMUNITY_ADMIN,
  CURRICULUM_BROWSER,
  PDF_LIBRARY,
  LESSON_STUDY,
}

enum class SubjectLessonFilter(val labelAr: String) {
  PENDING("المتراكم"),
  DONE("المُنجز"),
  REVIEW("للمراجعة"),
  ALL("الكل"),
}

data class DailyCompletionStat(
  val labelAr: String,
  val count: Int,
  val studyMinutes: Int,
  val isToday: Boolean,
)

data class StudyBadge(
  val id: String,
  val titleAr: String,
  val descAr: String,
  val unlocked: Boolean,
)

data class DailyQuestItem(
  val titleAr: String,
  val progressText: String,
  val fraction: Float,
  val completed: Boolean,
)

data class SmartDayPlan(
  val dayOffset: Int,
  val labelAr: String,
  val lessons: List<LessonWithSubject>,
  val totalMinutes: Int,
  val isRestDay: Boolean = false,
)

data class FocusTimerState(
  val lessonWithSubject: LessonWithSubject? = null,
  val totalSeconds: Int = 25 * 60,
  val remainingSeconds: Int = 25 * 60,
  val isRunning: Boolean = false,
  val completionSignal: Int = 0,
)

sealed interface AiAssistantUiState {
  data object Idle : AiAssistantUiState
  data class Loading(val statusText: String) : AiAssistantUiState
  data class StreamingSummary(val fileId: Long, val fileTitle: String, val text: String) : AiAssistantUiState
  data class SummaryReady(val fileId: Long, val fileTitle: String, val text: String) : AiAssistantUiState
  data class QuizReady(
    val fileId: Long,
    val fileTitle: String,
    val difficulty: QuizDifficultyAr,
    val questions: List<GeneratedQuizQuestion>,
  ) : AiAssistantUiState
  data class ExtractReady(
    val fileId: Long,
    val fileTitle: String,
    val pack: ExtractedStudyPack,
  ) : AiAssistantUiState
  data class Error(val message: String) : AiAssistantUiState
}

data class StudyUiState(
  val subjects: List<SubjectWithLessons> = emptyList(),
  val allLessons: List<LessonWithSubject> = emptyList(),
  val weeklyClasses: List<WeeklyClassWithSubject> = emptyList(),
  val allFlashcards: List<FlashcardEntity> = emptyList(),
  val allFiles: List<SubjectFileEntity> = emptyList(),
  val allErrorNotes: List<ErrorNoteEntity> = emptyList(),
  val allExamAttempts: List<ExamAttemptEntity> = emptyList(),
  val allStudySessions: List<StudySessionEntity> = emptyList(),
  val appNotifications: List<AppNotificationEntity> = emptyList(),
  val memorizationItems: List<MemorizationItemEntity> = emptyList(),
  val reflectionNotes: List<ReflectionNoteEntity> = emptyList(),
  val mockExamDraft: MockExamDraftEntity? = null,
  val preferences: StudyUserPreferences = StudyUserPreferences(),
  val activeTab: BottomTab = BottomTab.HOME,
  val overlayRoute: AppOverlayRoute = AppOverlayRoute.NONE,
  val readingFile: SubjectFileEntity? = null,
  val videosSubjectId: Long? = null,
  val videosSearchQuery: String = "",
  val activeCurriculumLessonId: String? = null,
  val activePdfSubjectFilter: String? = null,
  val lastOpenedCurriculumLessonId: String? = null,
  val curriculumCompletedLessonsCount: Int = 0,
  val curriculumQuizAttemptsCount: Int = 0,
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
  val focusTimer: FocusTimerState = FocusTimerState(),
  val aiState: AiAssistantUiState = AiAssistantUiState.Idle,
  val tutorChatMessages: List<TutorChatMessage> = emptyList(),
  val isTutorReplying: Boolean = false,
  val tutorErrorMessage: String? = null,
  val isProcessingFile: Boolean = false,
  val message: String? = null,
) {
  val unreadNotificationsCount: Int
    get() = appNotifications.count { !it.isRead }

  val totalLessonsCount: Int
    get() = allLessons.size

  val doneLessonsCount: Int
    get() = allLessons.count { it.lesson.status == LessonStatus.DONE }

  val backlogLessonsCount: Int
    get() = allLessons.count { it.lesson.status == LessonStatus.BACKLOG }

  val inProgressLessonsCount: Int
    get() = allLessons.count { it.lesson.status == LessonStatus.IN_PROGRESS }

  val needsReviewCount: Int
    get() = allLessons.count { it.lesson.needsReview }

  val dueFlashcardsCount: Int
    get() = allFlashcards.count { it.isDueNow() }

  val unresolvedErrorNotesCount: Int
    get() = allErrorNotes.count { !it.isResolved }

  val todayDateKey: String
    get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  val todayClasses: List<WeeklyClassWithSubject>
    get() {
      val todayIdx = StudyWeekDay.today().index
      return weeklyClasses.filter { it.weeklyClass.dayIndex == todayIdx }
    }

  val pendingTodayClasses: List<WeeklyClassWithSubject>
    get() {
      val key = todayDateKey
      return todayClasses.filter { it.weeklyClass.lastCheckedDateKey != key }
    }

  val upcomingExams: List<SubjectWithLessons>
    get() =
      subjects
        .filter { group ->
          val days = group.subject.daysUntilExam()
          days != null && days >= 0
        }
        .sortedBy { it.subject.examDateMillis }

  val pendingLessons: List<LessonWithSubject>
    get() =
      allLessons
        .filter { it.lesson.status != LessonStatus.DONE }
        .sortedWith(
          compareByDescending<LessonWithSubject> { if (it.lesson.isPinnedToday) 1 else 0 }
            .thenByDescending { if (it.lesson.status == LessonStatus.IN_PROGRESS) 1 else 0 }
            .thenByDescending { item ->
              val examDays = item.subject.daysUntilExam()
              val examBoost =
                when {
                  examDays == null || examDays < 0 -> 0
                  examDays <= 3 -> 3
                  examDays <= 7 -> 2
                  examDays <= 14 -> 1
                  else -> 0
                }
              item.lesson.priority.weight + examBoost
            }
            .thenBy { it.lesson.createdAt }
        )

  val priorityCatchUpLessons: List<LessonWithSubject>
    get() = pendingLessons.take(3)

  val todayCompletedLessons: List<LessonWithSubject>
    get() {
      val startOfDay = startOfDayMillis(0)
      return allLessons.filter { item ->
        item.lesson.status == LessonStatus.DONE && (item.lesson.completedAt ?: 0L) >= startOfDay
      }
    }

  val todayCompletedCount: Int
    get() = todayCompletedLessons.size

  val todayPlanLessons: List<LessonWithSubject>
    get() {
      val pinned = pendingLessons.filter { it.lesson.isPinnedToday }
      val remainingGoal = (preferences.dailyLessonGoal - todayCompletedCount).coerceAtLeast(0)
      val autoSlots = (remainingGoal - pinned.size).coerceAtLeast(0)
      val autoSuggested = pendingLessons.filter { !it.lesson.isPinnedToday }.take(autoSlots)
      return pinned + autoSuggested
    }

  val todayPlanMinutes: Int
    get() = todayPlanLessons.sumOf { it.lesson.estimatedMinutes }

  val smartAutoSchedule: List<SmartDayPlan>
    get() =
      PlannerEngine.buildSchedule(
        pending = pendingLessons,
        hoursPerDay = preferences.autoPlanHoursPerDay,
        restWeekDaysSet = preferences.restWeekDaysSet,
        horizon = PlanningHorizon.WEEKLY,
      )

  val smartMonthlySchedule: List<SmartDayPlan>
    get() =
      PlannerEngine.buildSchedule(
        pending = pendingLessons,
        hoursPerDay = preferences.autoPlanHoursPerDay,
        restWeekDaysSet = preferences.restWeekDaysSet,
        horizon = PlanningHorizon.MONTHLY,
      )

  val nextBestAction: NextBestAction
    get() =
      PlannerEngine.recommendNextBestAction(
        pendingLessons = pendingLessons,
        upcomingExams = upcomingExams,
        dueFlashcardsCount = dueFlashcardsCount,
        unresolvedErrorsCount = unresolvedErrorNotesCount,
        errorLogSubjectId =
          allErrorNotes.firstOrNull { !it.isResolved }?.subjectId ?: subjects.firstOrNull()?.subject?.id,
        flashcardSubjectId =
          allFlashcards.firstOrNull { it.isDueNow() }?.subjectId ?: subjects.firstOrNull()?.subject?.id,
      )

  val totalStudySessionMinutes: Int
    get() = allStudySessions.sumOf { it.durationMinutes }

  val todayFocusMinutes: Int
    get() {
      val start = startOfDayMillis(0)
      return allStudySessions.filter { it.createdAt >= start }.sumOf { it.durationMinutes }
    }

  val weeklyStats: List<DailyCompletionStat>
    get() {
      val dayNames = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")
      return (6 downTo 0).map { daysAgo ->
        val dayStart = startOfDayMillis(-daysAgo)
        val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)
        val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
        val dayOfWeekIndex = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val count =
          allLessons.count { item ->
            val completed = item.lesson.completedAt
            item.lesson.status == LessonStatus.DONE &&
              completed != null &&
              completed >= dayStart &&
              completed < dayEnd
          }
        val sessionMins =
          allStudySessions
            .filter { it.createdAt >= dayStart && it.createdAt < dayEnd }
            .sumOf { it.durationMinutes }
        val fallbackMins =
          if (sessionMins > 0) sessionMins
          else
            allLessons
              .filter {
                val c = it.lesson.completedAt
                it.lesson.status == LessonStatus.DONE && c != null && c >= dayStart && c < dayEnd
              }
              .sumOf { it.lesson.estimatedMinutes }
        DailyCompletionStat(
          labelAr = if (daysAgo == 0) "اليوم" else dayNames[dayOfWeekIndex],
          count = count,
          studyMinutes = fallbackMins,
          isToday = daysAgo == 0,
        )
      }
    }

  private val completedDayNumbers: Set<Long>
    get() =
      (allLessons.mapNotNull {
        if (it.lesson.status == LessonStatus.DONE) it.lesson.completedAt else null
      } + allStudySessions.map { it.createdAt })
        .map { ts -> dayEpochIndex(ts) }
        .toSet()

  val currentStreakDays: Int
    get() {
      val days = completedDayNumbers
      if (days.isEmpty()) return 0
      val today = dayEpochIndex(System.currentTimeMillis())
      var cursor = if (days.contains(today)) today else if (days.contains(today - 1)) today - 1 else return 0
      var streak = 0
      while (days.contains(cursor)) {
        streak++
        cursor--
      }
      return streak
    }

  val longestStreakDays: Int
    get() {
      val sorted = completedDayNumbers.sorted()
      if (sorted.isEmpty()) return 0
      var best = 1
      var current = 1
      for (i in 1 until sorted.size) {
        if (sorted[i] == sorted[i - 1] + 1) {
          current++
          if (current > best) best = current
        } else {
          current = 1
        }
      }
      return best
    }

  val xpPoints: Int
    get() =
      (doneLessonsCount * 25) +
        (curriculumCompletedLessonsCount * 30) +
        (curriculumQuizAttemptsCount * 15) +
        (totalStudySessionMinutes * 2) +
        (allFlashcards.count { it.repetitions >= 2 } * 15) +
        (allErrorNotes.count { it.isResolved } * 20) +
        (allExamAttempts.size * 40)

  val studentLevel: Int
    get() = (xpPoints / 250) + 1

  val xpProgressToNextLevel: Float
    get() = (xpPoints % 250) / 250f

  val averageExamScore: Int
    get() =
      if (allExamAttempts.isEmpty()) 0
      else allExamAttempts.sumOf { it.scorePercent } / allExamAttempts.size

  val dailyQuests: List<DailyQuestItem>
    get() =
      listOf(
        DailyQuestItem(
          titleAr = "أنجز ${preferences.dailyLessonGoal} دروس اليوم",
          progressText = "$todayCompletedCount / ${preferences.dailyLessonGoal}",
          fraction = (todayCompletedCount.toFloat() / preferences.dailyLessonGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
          completed = todayCompletedCount >= preferences.dailyLessonGoal,
        ),
        DailyQuestItem(
          titleAr = "ركّز 25 دقيقة في جلسة مذاكرة",
          progressText = "$todayFocusMinutes / 25 د",
          fraction = (todayFocusMinutes / 25f).coerceIn(0f, 1f),
          completed = todayFocusMinutes >= 25,
        ),
        DailyQuestItem(
          titleAr = "صفّر البطاقات المستحقة للمراجعة",
          progressText = if (dueFlashcardsCount == 0 && allFlashcards.isNotEmpty()) "تم ✓" else "باقي $dueFlashcardsCount",
          fraction = if (dueFlashcardsCount == 0 && allFlashcards.isNotEmpty()) 1f else 0.35f,
          completed = dueFlashcardsCount == 0 && allFlashcards.isNotEmpty(),
        ),
      )

  val badges: List<StudyBadge>
    get() {
      val done = doneLessonsCount + curriculumCompletedLessonsCount
      val streak = longestStreakDays
      val clearedAnySubject =
        subjects.any { group -> group.totalCount > 0 && group.pendingCount == 0 }
      return listOf(
        StudyBadge("first_done", "بداية قوية", "أنجزت أول درس لك", done >= 1),
        StudyBadge("five_done", "صياد المتراكم", "أنجزت 5 دروس", done >= 5),
        StudyBadge("fifteen_done", "بطل الإنجاز", "أنجزت 15 درس", done >= 15),
        StudyBadge("streak_3", "سلسلة 3 أيام", "ذاكرت 3 أيام متتالية", streak >= 3),
        StudyBadge("streak_7", "أسبوع حديدي", "ذاكرت 7 أيام متتالية", streak >= 7),
        StudyBadge("zero_backlog", "صفر متراكم", "صفّيت متراكم مادة كاملة", clearedAnySubject),
        StudyBadge("exam_taker", "محارب البروفات", "أكملت امتحاناً أو اختبار درس", allExamAttempts.isNotEmpty() || curriculumQuizAttemptsCount > 0),
        StudyBadge("error_crusher", "مصحح الأخطاء", "راجعت 3 أخطاء وأتقنتها", allErrorNotes.count { it.isResolved } >= 3),
        StudyBadge("focus_master", "ملك التركيز", "أكملت 60 دقيقة تركيز", totalStudySessionMinutes >= 60),
      )
    }

  val egyptianBacEarnedGrade: Double
    get() = subjects.filter { !it.subject.isExcludedFromTotal }.sumOf { it.subject.currentGrade ?: 0.0 }

  val egyptianBacMaxGrade: Double
    get() = subjects.filter { !it.subject.isExcludedFromTotal }.sumOf { it.subject.maxGrade }

  val overallCompletionFraction: Float
    get() =
      if (totalLessonsCount == 0) 0f else doneLessonsCount.toFloat() / totalLessonsCount.toFloat()

  val totalDoneMinutes: Int
    get() =
      allLessons.filter { it.lesson.status == LessonStatus.DONE }.sumOf { it.lesson.estimatedMinutes }

  val totalRemainingMinutes: Int
    get() =
      allLessons.filter { it.lesson.status != LessonStatus.DONE }.sumOf { it.lesson.estimatedMinutes }

  val selectedSubject: SubjectWithLessons?
    get() = selectedSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val videosSubject: SubjectWithLessons?
    get() = videosSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val flashcardsSubject: SubjectWithLessons?
    get() = flashcardsSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val assistantSubject: SubjectWithLessons?
    get() = assistantSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val errorLogSubject: SubjectWithLessons?
    get() = errorLogSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val photoSolverSubject: SubjectWithLessons?
    get() = photoSolverSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }

  val mockExamSubject: SubjectWithLessons?
    get() = mockExamSubjectId?.let { id -> subjects.firstOrNull { it.subject.id == id } }
}

internal fun buildSmartAutoSchedule(
  pending: List<LessonWithSubject>,
  hoursPerDay: Int,
  restWeekDaysSet: Set<Int> = emptySet(),
): List<SmartDayPlan> =
  PlannerEngine.buildSchedule(
    pending = pending,
    hoursPerDay = hoursPerDay,
    restWeekDaysSet = restWeekDaysSet,
    horizon = PlanningHorizon.WEEKLY,
  )

internal fun dayEpochIndex(millis: Long): Long {
  val cal =
    Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
}

internal fun startOfDayMillis(dayOffset: Int): Long {
  val cal = Calendar.getInstance()
  cal.add(Calendar.DAY_OF_YEAR, dayOffset)
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}
