package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class LessonStatus(val labelAr: String) {
  BACKLOG("متراكم"),
  IN_PROGRESS("بذاكره"),
  DONE("مُنجز"),
}

enum class LessonPriority(val labelAr: String, val weight: Int) {
  URGENT("عاجل", 3),
  MEDIUM("متوسط", 2),
  NORMAL("عادي", 1),
}

enum class LessonDifficulty(val labelAr: String) {
  EASY("سهل"),
  MODERATE("متوسط"),
  HARD("صعب"),
}

enum class SpacedReviewRating(val labelAr: String, val quality: Int) {
  HARD("صعب (أعد قريباً)", 2),
  AGAIN("تثبيت", 3),
  GOOD("جيد", 4),
  EASY("متقن تماماً", 5),
}

data class SpacedRepetitionSchedule(
  val repetitions: Int,
  val intervalDays: Int,
  val easeFactor: Float,
  val nextReviewAtMillis: Long,
  val needsPractice: Boolean,
)

object SpacedRepetitionEngine {
  fun scheduleNext(
    currentRepetitions: Int,
    currentIntervalDays: Int,
    currentEaseFactor: Float,
    rating: SpacedReviewRating,
    nowMillis: Long = System.currentTimeMillis(),
  ): SpacedRepetitionSchedule {
    val q = rating.quality
    val nextEf =
      (currentEaseFactor + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f))).coerceAtLeast(1.3f)

    val nextReps: Int
    val nextInterval: Int
    if (q < 3) {
      nextReps = 0
      nextInterval = 1
    } else {
      nextReps = currentRepetitions + 1
      nextInterval =
        when (nextReps) {
          1 -> 1
          2 -> 3
          else -> (currentIntervalDays.coerceAtLeast(1) * nextEf).roundToInt().coerceAtLeast(3)
        }
    }

    val finalInterval =
      when (rating) {
        SpacedReviewRating.EASY -> (nextInterval * 1.25f).roundToInt().coerceAtLeast(nextInterval)
        else -> nextInterval
      }.coerceIn(1, 180)

    val delayMillis =
      if (rating == SpacedReviewRating.HARD) {
        TimeUnit.HOURS.toMillis(6)
      } else {
        TimeUnit.DAYS.toMillis(finalInterval.toLong())
      }

    return SpacedRepetitionSchedule(
      repetitions = nextReps,
      intervalDays = finalInterval,
      easeFactor = nextEf,
      nextReviewAtMillis = nowMillis + delayMillis,
      needsPractice = rating != SpacedReviewRating.EASY && nextReps < 2,
    )
  }
}

// Ordered Saturday (0) through Friday (6) for Egypt/Arab school week
enum class StudyWeekDay(val index: Int, val labelAr: String, val calendarDayOfWeek: Int) {
  SATURDAY(0, "السبت", Calendar.SATURDAY),
  SUNDAY(1, "الأحد", Calendar.SUNDAY),
  MONDAY(2, "الاثنين", Calendar.MONDAY),
  TUESDAY(3, "الثلاثاء", Calendar.TUESDAY),
  WEDNESDAY(4, "الأربعاء", Calendar.WEDNESDAY),
  THURSDAY(5, "الخميس", Calendar.THURSDAY),
  FRIDAY(6, "الجمعة", Calendar.FRIDAY);

  companion object {
    fun fromIndex(index: Int): StudyWeekDay = entries.firstOrNull { it.index == index } ?: SATURDAY

    fun today(): StudyWeekDay {
      val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
      return entries.firstOrNull { it.calendarDayOfWeek == calDay } ?: SATURDAY
    }
  }
}

@Entity(tableName = "subjects")
data class SubjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val colorIndex: Int = 0,
  val iconKey: String = "menu_book",
  val targetNote: String = "",
  val examDateMillis: Long? = null,
  val currentGrade: Double? = null,
  val maxGrade: Double = 100.0,
  val isExcludedFromTotal: Boolean = false,
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
) {
  fun daysUntilExam(nowMillis: Long = System.currentTimeMillis()): Int? {
    val exam = examDateMillis ?: return null
    val diff = exam - nowMillis
    return TimeUnit.MILLISECONDS.toDays(diff).toInt()
  }
}

@Entity(
  tableName = "lessons",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class LessonEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val title: String,
  val notes: String = "",
  val resourceUrl: String = "",
  val pageRef: String = "",
  val status: LessonStatus = LessonStatus.BACKLOG,
  val priority: LessonPriority = LessonPriority.MEDIUM,
  val difficulty: LessonDifficulty = LessonDifficulty.MODERATE,
  val estimatedMinutes: Int = 30,
  val isPinnedToday: Boolean = false,
  val needsReview: Boolean = false,
  val hasWatched: Boolean = false,
  val hasSummarized: Boolean = false,
  val hasPracticed: Boolean = false,
  val isArchived: Boolean = false,
  val completedAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val checklistCompletedCount: Int
    get() = listOf(hasWatched, hasSummarized, hasPracticed).count { it }
}

@Entity(
  tableName = "weekly_classes",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class WeeklyClassEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val dayIndex: Int, // StudyWeekDay.index (0..6)
  val startHour: Int,
  val startMinute: Int,
  val locationNote: String = "",
  val lastCheckedDateKey: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "flashcards",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class FlashcardEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val question: String,
  val answer: String,
  val needsPractice: Boolean = true,
  val repetitions: Int = 0,
  val intervalDays: Int = 0,
  val easeFactor: Float = 2.5f,
  val nextReviewAtMillis: Long = 0L,
  val lastReviewedAtMillis: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
) {
  fun isDueNow(nowMillis: Long = System.currentTimeMillis()): Boolean =
    nextReviewAtMillis <= nowMillis || needsPractice
}

@Entity(
  tableName = "subject_files",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class SubjectFileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val title: String,
  val filePath: String,
  val pageCount: Int,
  val sizeBytes: Long,
  val sourceType: String,
  val lastSummary: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "error_notes",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class ErrorNoteEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val question: String,
  val wrongAnswer: String = "",
  val correctAnswer: String,
  val explanation: String = "",
  val sourceTitle: String = "",
  val isResolved: Boolean = false,
  val reviewCount: Int = 0,
  val lastReviewedAtMillis: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "exam_attempts",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class ExamAttemptEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val examTitle: String,
  val scorePercent: Int,
  val totalQuestions: Int,
  val correctCount: Int,
  val durationMinutes: Int,
  val weakTopicsNote: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "study_sessions",
  foreignKeys = [
    ForeignKey(
      entity = SubjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["subjectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("subjectId")],
)
data class StudySessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long,
  val lessonId: Long? = null,
  val lessonTitle: String = "",
  val durationMinutes: Int,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "tutor_chat_messages",
  indices = [Index("subjectId"), Index("createdAt")],
)
data class TutorChatMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long? = null,
  val role: String, // "USER" or "MODEL"
  val text: String,
  val attachmentTitle: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "pdf_bookmarks",
  foreignKeys = [
    ForeignKey(
      entity = SubjectFileEntity::class,
      parentColumns = ["id"],
      childColumns = ["fileId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("fileId")],
)
data class PdfBookmarkEntity(
  @PrimaryKey val fileId: Long,
  val lastPage: Int = 0,
  val bookmarkedPagesCsv: String = "",
  val pageNotesJson: String = "{}",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mock_exam_drafts")
data class MockExamDraftEntity(
  @PrimaryKey val id: Long = 1L,
  val subjectId: Long,
  val subjectName: String,
  val examTitle: String,
  val mode: String,
  val difficulty: String,
  val totalSeconds: Int,
  val deadlineWallMillis: Long,
  val questionsJson: String,
  val mcqSelectionsJson: String,
  val essayTextsJson: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val type: String,
  val title: String,
  val body: String,
  val isRead: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "memorization_items",
  indices = [Index("subjectId")],
)
data class MemorizationItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long? = null,
  val title: String,
  val contentText: String,
  val category: String = "نص للحفظ",
  val completedSegments: Int = 0,
  val totalSegments: Int = 3,
  val reviewCount: Int = 0,
  val isMastered: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "reflection_notes",
  indices = [Index("subjectId")],
)
data class ReflectionNoteEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val subjectId: Long? = null,
  val title: String,
  val body: String,
  val keyTakeaway: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

data class SubjectWithLessons(
  @Embedded val subject: SubjectEntity,
  @Relation(parentColumn = "id", entityColumn = "subjectId")
  val lessons: List<LessonEntity>,
  @Relation(parentColumn = "id", entityColumn = "subjectId")
  val flashcards: List<FlashcardEntity> = emptyList(),
  @Relation(parentColumn = "id", entityColumn = "subjectId")
  val files: List<SubjectFileEntity> = emptyList(),
  @Relation(parentColumn = "id", entityColumn = "subjectId")
  val errorNotes: List<ErrorNoteEntity> = emptyList(),
) {
  val totalCount: Int
    get() = lessons.count { !it.isArchived }

  val doneCount: Int
    get() = lessons.count { !it.isArchived && it.status == LessonStatus.DONE }

  val backlogCount: Int
    get() = lessons.count { !it.isArchived && it.status == LessonStatus.BACKLOG }

  val inProgressCount: Int
    get() = lessons.count { !it.isArchived && it.status == LessonStatus.IN_PROGRESS }

  val pendingCount: Int
    get() = backlogCount + inProgressCount

  val reviewCount: Int
    get() = lessons.count { !it.isArchived && it.needsReview }

  val flashcardCount: Int
    get() = flashcards.size

  val filesCount: Int
    get() = files.size

  val unresolvedErrorsCount: Int
    get() = errorNotes.count { !it.isResolved }

  val progressFraction: Float
    get() = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

  val remainingMinutes: Int
    get() = lessons.filter { !it.isArchived && it.status != LessonStatus.DONE }.sumOf { it.estimatedMinutes }
}

data class LessonWithSubject(
  val lesson: LessonEntity,
  val subject: SubjectEntity,
)

data class WeeklyClassWithSubject(
  val weeklyClass: WeeklyClassEntity,
  val subject: SubjectEntity,
)

class StudyTypeConverters {
  @TypeConverter fun fromStatus(value: LessonStatus): String = value.name

  @TypeConverter
  fun toStatus(value: String): LessonStatus =
    LessonStatus.entries.firstOrNull { it.name == value } ?: LessonStatus.BACKLOG

  @TypeConverter fun fromPriority(value: LessonPriority): String = value.name

  @TypeConverter
  fun toPriority(value: String): LessonPriority =
    LessonPriority.entries.firstOrNull { it.name == value } ?: LessonPriority.MEDIUM

  @TypeConverter fun fromDifficulty(value: LessonDifficulty): String = value.name

  @TypeConverter
  fun toDifficulty(value: String): LessonDifficulty =
    LessonDifficulty.entries.firstOrNull { it.name == value } ?: LessonDifficulty.MODERATE
}
