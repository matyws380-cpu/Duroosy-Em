package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    SubjectEntity::class,
    LessonEntity::class,
    WeeklyClassEntity::class,
    FlashcardEntity::class,
    SubjectFileEntity::class,
    ErrorNoteEntity::class,
    ExamAttemptEntity::class,
    StudySessionEntity::class,
    TutorChatMessageEntity::class,
    PdfBookmarkEntity::class,
    MockExamDraftEntity::class,
    AppNotificationEntity::class,
    MemorizationItemEntity::class,
    ReflectionNoteEntity::class,
  ],
  version = 7,
  exportSchema = false,
)
@TypeConverters(StudyTypeConverters::class)
abstract class DuroosyDatabase : RoomDatabase() {
  abstract fun subjectDao(): SubjectDao

  abstract fun lessonDao(): LessonDao

  abstract fun weeklyClassDao(): WeeklyClassDao

  abstract fun flashcardDao(): FlashcardDao

  abstract fun subjectFileDao(): SubjectFileDao

  abstract fun errorNoteDao(): ErrorNoteDao

  abstract fun examAttemptDao(): ExamAttemptDao

  abstract fun studySessionDao(): StudySessionDao

  abstract fun tutorChatDao(): TutorChatDao

  abstract fun pdfBookmarkDao(): PdfBookmarkDao

  abstract fun mockExamDraftDao(): MockExamDraftDao

  abstract fun appNotificationDao(): AppNotificationDao

  abstract fun memorizationDao(): MemorizationDao

  abstract fun reflectionNoteDao(): ReflectionNoteDao

  companion object {
    @Volatile private var INSTANCE: DuroosyDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE subjects ADD COLUMN examDateMillis INTEGER")
          db.execSQL("ALTER TABLE lessons ADD COLUMN isPinnedToday INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE lessons ADD COLUMN needsReview INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE lessons ADD COLUMN hasWatched INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE lessons ADD COLUMN hasSummarized INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE lessons ADD COLUMN hasPracticed INTEGER NOT NULL DEFAULT 0")
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE lessons ADD COLUMN resourceUrl TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE lessons ADD COLUMN pageRef TEXT NOT NULL DEFAULT ''")
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `weekly_classes` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `dayIndex` INTEGER NOT NULL,
              `startHour` INTEGER NOT NULL,
              `startMinute` INTEGER NOT NULL,
              `locationNote` TEXT NOT NULL,
              `lastCheckedDateKey` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weekly_classes_subjectId` ON `weekly_classes` (`subjectId`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `flashcards` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `question` TEXT NOT NULL,
              `answer` TEXT NOT NULL,
              `needsPractice` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_flashcards_subjectId` ON `flashcards` (`subjectId`)"
          )
        }
      }

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `subject_files` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `title` TEXT NOT NULL,
              `filePath` TEXT NOT NULL,
              `pageCount` INTEGER NOT NULL,
              `sizeBytes` INTEGER NOT NULL,
              `sourceType` TEXT NOT NULL,
              `lastSummary` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subject_files_subjectId` ON `subject_files` (`subjectId`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `error_notes` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `question` TEXT NOT NULL,
              `wrongAnswer` TEXT NOT NULL,
              `correctAnswer` TEXT NOT NULL,
              `explanation` TEXT NOT NULL,
              `sourceTitle` TEXT NOT NULL,
              `isResolved` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_error_notes_subjectId` ON `error_notes` (`subjectId`)"
          )
        }
      }

    internal val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE subjects ADD COLUMN currentGrade REAL")
          db.execSQL("ALTER TABLE subjects ADD COLUMN maxGrade REAL NOT NULL DEFAULT 100.0")
          db.execSQL("ALTER TABLE subjects ADD COLUMN isExcludedFromTotal INTEGER NOT NULL DEFAULT 0")

          db.execSQL("ALTER TABLE flashcards ADD COLUMN repetitions INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE flashcards ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE flashcards ADD COLUMN easeFactor REAL NOT NULL DEFAULT 2.5")
          db.execSQL("ALTER TABLE flashcards ADD COLUMN nextReviewAtMillis INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE flashcards ADD COLUMN lastReviewedAtMillis INTEGER")

          db.execSQL("ALTER TABLE error_notes ADD COLUMN reviewCount INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE error_notes ADD COLUMN lastReviewedAtMillis INTEGER")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exam_attempts` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `examTitle` TEXT NOT NULL,
              `scorePercent` INTEGER NOT NULL,
              `totalQuestions` INTEGER NOT NULL,
              `correctCount` INTEGER NOT NULL,
              `durationMinutes` INTEGER NOT NULL,
              `weakTopicsNote` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_exam_attempts_subjectId` ON `exam_attempts` (`subjectId`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `study_sessions` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `lessonId` INTEGER,
              `lessonTitle` TEXT NOT NULL,
              `durationMinutes` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_study_sessions_subjectId` ON `study_sessions` (`subjectId`)"
          )
        }
      }

    internal val MIGRATION_5_6 =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE subjects ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE lessons ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `tutor_chat_messages` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER,
              `role` TEXT NOT NULL,
              `text` TEXT NOT NULL,
              `attachmentTitle` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_tutor_chat_messages_subjectId` ON `tutor_chat_messages` (`subjectId`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_tutor_chat_messages_createdAt` ON `tutor_chat_messages` (`createdAt`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `pdf_bookmarks` (
              `fileId` INTEGER NOT NULL,
              `lastPage` INTEGER NOT NULL,
              `bookmarkedPagesCsv` TEXT NOT NULL,
              `pageNotesJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`fileId`),
              FOREIGN KEY(`fileId`) REFERENCES `subject_files`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_pdf_bookmarks_fileId` ON `pdf_bookmarks` (`fileId`)"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `mock_exam_drafts` (
              `id` INTEGER NOT NULL,
              `subjectId` INTEGER NOT NULL,
              `subjectName` TEXT NOT NULL,
              `examTitle` TEXT NOT NULL,
              `mode` TEXT NOT NULL,
              `difficulty` TEXT NOT NULL,
              `totalSeconds` INTEGER NOT NULL,
              `deadlineWallMillis` INTEGER NOT NULL,
              `questionsJson` TEXT NOT NULL,
              `mcqSelectionsJson` TEXT NOT NULL,
              `essayTextsJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `app_notifications` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `type` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `body` TEXT NOT NULL,
              `isRead` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    internal val MIGRATION_6_7 =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `memorization_items` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER,
              `title` TEXT NOT NULL,
              `contentText` TEXT NOT NULL,
              `category` TEXT NOT NULL,
              `completedSegments` INTEGER NOT NULL,
              `totalSegments` INTEGER NOT NULL,
              `reviewCount` INTEGER NOT NULL,
              `isMastered` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_memorization_items_subjectId` ON `memorization_items` (`subjectId`)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reflection_notes` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `subjectId` INTEGER,
              `title` TEXT NOT NULL,
              `body` TEXT NOT NULL,
              `keyTakeaway` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_reflection_notes_subjectId` ON `reflection_notes` (`subjectId`)"
          )
        }
      }

    fun getInstance(context: Context): DuroosyDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                DuroosyDatabase::class.java,
                "duroosy_study.db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
