package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiTutorLevel
import com.example.data.AppThemeStyle
import com.example.data.BacTrack
import com.example.data.BackupManager
import com.example.data.DarkModePreference
import com.example.data.DuroosyDatabase
import com.example.data.EducationCountry
import com.example.data.ErrorNoteEntity
import com.example.data.ExamAttemptEntity
import com.example.data.FlashcardEntity
import com.example.data.LessonDifficulty
import com.example.data.LessonEntity
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.SpacedRepetitionEngine
import com.example.data.SpacedReviewRating
import com.example.data.StudyPreferencesRepository
import com.example.data.StudySessionEntity
import com.example.data.StudyStage
import com.example.data.SubjectEntity
import com.example.data.SubjectWithLessons
import com.example.data.YouTubePlaylistHelper
import com.example.ui.StudyUiState
import com.example.ui.buildSmartAutoSchedule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage2FeaturesTest {

  @Test
  fun `spaced repetition engine progresses intervals and enforces minimum ease factor`() {
    val now = 1_700_000_000_000L

    val firstGood =
      SpacedRepetitionEngine.scheduleNext(
        currentRepetitions = 0,
        currentIntervalDays = 0,
        currentEaseFactor = 2.5f,
        rating = SpacedReviewRating.GOOD,
        nowMillis = now,
      )
    assertEquals(1, firstGood.repetitions)
    assertEquals(1, firstGood.intervalDays)
    assertTrue(firstGood.nextReviewAtMillis > now)

    val secondGood =
      SpacedRepetitionEngine.scheduleNext(
        currentRepetitions = firstGood.repetitions,
        currentIntervalDays = firstGood.intervalDays,
        currentEaseFactor = firstGood.easeFactor,
        rating = SpacedReviewRating.GOOD,
        nowMillis = now,
      )
    assertEquals(2, secondGood.repetitions)
    assertEquals(3, secondGood.intervalDays)
    assertFalse(secondGood.needsPractice)

    val thirdEasy =
      SpacedRepetitionEngine.scheduleNext(
        currentRepetitions = secondGood.repetitions,
        currentIntervalDays = secondGood.intervalDays,
        currentEaseFactor = secondGood.easeFactor,
        rating = SpacedReviewRating.EASY,
        nowMillis = now,
      )
    assertEquals(3, thirdEasy.repetitions)
    assertTrue(thirdEasy.intervalDays >= 8)

    val resetHard =
      SpacedRepetitionEngine.scheduleNext(
        currentRepetitions = 4,
        currentIntervalDays = 10,
        currentEaseFactor = 1.32f,
        rating = SpacedReviewRating.HARD,
        nowMillis = now,
      )
    assertEquals(0, resetHard.repetitions)
    assertEquals(1, resetHard.intervalDays)
    assertTrue(resetHard.easeFactor >= 1.3f)
    assertTrue(resetHard.needsPractice)
    assertEquals(now + 6L * 3_600_000L, resetHard.nextReviewAtMillis)
  }

  @Test
  fun `smart auto schedule distributes pending lessons across days by daily hour budget`() {
    val physics = SubjectEntity(id = 1L, name = "الفيزياء")
    val lessons =
      (1..5).map { idx ->
        LessonWithSubject(
          lesson =
            LessonEntity(
              id = idx.toLong(),
              subjectId = 1L,
              title = "الدرس $idx",
              status = LessonStatus.BACKLOG,
              estimatedMinutes = 45,
            ),
          subject = physics,
        )
      }

    // 1 hour/day = 60 min budget -> 1st 45m lesson fits each day, 2nd (90m) spills to next day
    val plan = buildSmartAutoSchedule(pending = lessons, hoursPerDay = 1)
    assertEquals(5, plan.size)
    assertEquals(1, plan[0].lessons.size)
    assertEquals(45, plan[0].totalMinutes)

    // 2 hours/day = 120 min budget -> 2 lessons (90m) per day for days 0..1, 1 lesson on day 2
    val densePlan = buildSmartAutoSchedule(pending = lessons, hoursPerDay = 2)
    assertEquals(3, densePlan.size)
    assertEquals(2, densePlan[0].lessons.size)
    assertEquals(90, densePlan[0].totalMinutes)
    assertEquals(1, densePlan[2].lessons.size)
  }

  @Test
  fun `youtube url validator accepts official links and rejects spoofed hosts`() {
    assertTrue(YouTubePlaylistHelper.isValidYouTubeHost("youtube.com"))
    assertTrue(YouTubePlaylistHelper.isValidYouTubeHost("www.youtube.com"))
    assertTrue(YouTubePlaylistHelper.isValidYouTubeHost("m.youtube.com"))
    assertTrue(YouTubePlaylistHelper.isValidYouTubeHost("youtu.be"))
    assertFalse(YouTubePlaylistHelper.isValidYouTubeHost("evil-youtube.com"))
    assertFalse(YouTubePlaylistHelper.isValidYouTubeHost("youtube.com.phish.net"))

    assertEquals(
      "dQw4w9WgXcQ",
      YouTubePlaylistHelper.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      YouTubePlaylistHelper.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?t=12"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      YouTubePlaylistHelper.extractYouTubeVideoId("https://m.youtube.com/shorts/dQw4w9WgXcQ"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      YouTubePlaylistHelper.extractYouTubeVideoId("https://www.youtube.com/live/dQw4w9WgXcQ"),
    )

    assertNull(
      YouTubePlaylistHelper.extractYouTubeVideoId("https://fake-youtube.org/watch?v=dQw4w9WgXcQ")
    )
    assertNull(YouTubePlaylistHelper.extractYouTubeVideoId("javascript:alert(1)"))
    assertNull(YouTubePlaylistHelper.extractYouTubeVideoId("https://www.youtube.com/watch?v=short"))
  }

  @Test
  fun `egyptian bac 400 total excludes religion subject`() {
    val subjects =
      listOf(
        SubjectWithLessons(
          SubjectEntity(id = 1, name = "اللغة العربية", currentGrade = 95.0, maxGrade = 100.0),
          emptyList(),
        ),
        SubjectWithLessons(
          SubjectEntity(id = 2, name = "اللغة الإنجليزية", currentGrade = 92.5, maxGrade = 100.0),
          emptyList(),
        ),
        SubjectWithLessons(
          SubjectEntity(id = 3, name = "التاريخ المصري", currentGrade = 90.0, maxGrade = 100.0),
          emptyList(),
        ),
        SubjectWithLessons(
          SubjectEntity(id = 4, name = "الفيزياء", currentGrade = 98.5, maxGrade = 100.0),
          emptyList(),
        ),
        SubjectWithLessons(
          SubjectEntity(
            id = 5,
            name = "التربية الدينية",
            currentGrade = 99.0,
            maxGrade = 100.0,
            isExcludedFromTotal = true,
          ),
          emptyList(),
        ),
      )

    val state = StudyUiState(subjects = subjects)
    assertEquals(400.0, state.egyptianBacMaxGrade, 0.01)
    assertEquals(376.0, state.egyptianBacEarnedGrade, 0.01)
  }

  @Test
  fun `database migration 4 to 5 preserves v4 data and enables v5 exam and session tables`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val dbName = "duroosy_migration_4_5_test.db"
      context.deleteDatabase(dbName)

      val openHelper =
        FrameworkSQLiteOpenHelperFactory()
          .create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
              .name(dbName)
              .callback(
                object : SupportSQLiteOpenHelper.Callback(4) {
                  override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                      """
                      CREATE TABLE IF NOT EXISTS `subjects` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorIndex` INTEGER NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `targetNote` TEXT NOT NULL,
                        `examDateMillis` INTEGER,
                        `createdAt` INTEGER NOT NULL
                      )
                      """.trimIndent()
                    )
                    db.execSQL(
                      """
                      CREATE TABLE IF NOT EXISTS `lessons` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `resourceUrl` TEXT NOT NULL,
                        `pageRef` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `difficulty` TEXT NOT NULL,
                        `estimatedMinutes` INTEGER NOT NULL,
                        `isPinnedToday` INTEGER NOT NULL,
                        `needsReview` INTEGER NOT NULL,
                        `hasWatched` INTEGER NOT NULL,
                        `hasSummarized` INTEGER NOT NULL,
                        `hasPracticed` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_lessons_subjectId` ON `lessons` (`subjectId`)")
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
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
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
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL(
                      "CREATE INDEX IF NOT EXISTS `index_flashcards_subjectId` ON `flashcards` (`subjectId`)"
                    )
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
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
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
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL(
                      "CREATE INDEX IF NOT EXISTS `index_error_notes_subjectId` ON `error_notes` (`subjectId`)"
                    )

                    db.execSQL(
                      "INSERT INTO subjects (id, name, colorIndex, iconKey, targetNote, examDateMillis, createdAt) VALUES (1, 'الكيمياء', 3, 'biotech', 'عضوية', NULL, 1000)"
                    )
                    db.execSQL(
                      "INSERT INTO lessons (id, subjectId, title, notes, resourceUrl, pageRef, status, priority, difficulty, estimatedMinutes, isPinnedToday, needsReview, hasWatched, hasSummarized, hasPracticed, completedAt, createdAt) VALUES (10, 1, 'الألكانات', '', '', '', 'BACKLOG', 'URGENT', 'HARD', 40, 0, 1, 0, 0, 0, NULL, 1000)"
                    )
                    db.execSQL(
                      "INSERT INTO flashcards (id, subjectId, question, answer, needsPractice, createdAt) VALUES (20, 1, 'الصيغة العامة للألكانات', 'CnH2n+2', 1, 1000)"
                    )
                    db.execSQL(
                      "INSERT INTO error_notes (id, subjectId, question, wrongAnswer, correctAnswer, explanation, sourceTitle, isResolved, createdAt) VALUES (30, 1, 'تسمية الألكين', 'إيثان', 'إيثين', 'رابطة ثنائية', 'شيت 1', 0, 1000)"
                    )
                  }

                  override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }
              )
              .build()
          )
      openHelper.writableDatabase.close()
      openHelper.close()

      val migratedDb =
        Room.databaseBuilder(context, DuroosyDatabase::class.java, dbName)
          .addMigrations(
            DuroosyDatabase.MIGRATION_4_5,
            DuroosyDatabase.MIGRATION_5_6,
            DuroosyDatabase.MIGRATION_6_7,
          )
          .allowMainThreadQueries()
          .build()
      try {
        val subjects = migratedDb.subjectDao().getAllSubjectsSnapshot()
        assertEquals(1, subjects.size)
        assertEquals("الكيمياء", subjects.first().name)
        assertEquals(100.0, subjects.first().maxGrade, 0.01)

        val flashcards = migratedDb.flashcardDao().getAllFlashcardsSnapshot()
        assertEquals(1, flashcards.size)
        assertEquals(2.5f, flashcards.first().easeFactor, 0.01f)

        val errors = migratedDb.errorNoteDao().getAllErrorNotesSnapshot()
        assertEquals(1, errors.size)
        assertEquals(0, errors.first().reviewCount)

        migratedDb.examAttemptDao().insertAttempt(
          ExamAttemptEntity(
            subjectId = 1L,
            examTitle = "بروفة عضوية",
            scorePercent = 85,
            totalQuestions = 10,
            correctCount = 8,
            durationMinutes = 15,
            weakTopicsNote = "الألكينات",
          )
        )
        migratedDb.studySessionDao().insertSession(
          StudySessionEntity(
            subjectId = 1L,
            lessonId = 10L,
            lessonTitle = "الألكانات",
            durationMinutes = 25,
          )
        )

        assertEquals(1, migratedDb.examAttemptDao().getAllAttemptsSnapshot().size)
        assertEquals(1, migratedDb.studySessionDao().getAllSessionsSnapshot().size)
      } finally {
        migratedDb.close()
        context.deleteDatabase(dbName)
      }
    }

  @Test
  fun `backup manager exports and restores full study data and preferences`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = StudyPreferencesRepository(context)
    val db =
      Room.inMemoryDatabaseBuilder(context, DuroosyDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    try {
      prefsRepo.setStudentName("سارة")
      prefsRepo.setDailyLessonGoal(5)
      prefsRepo.setCurriculumRegion(EducationCountry.EGYPT, StudyStage.BAC_2)
      prefsRepo.setBacTrack(BacTrack.EGY_BAC_ENG_CS)
      prefsRepo.setAiTutorLevel(AiTutorLevel.ADVANCED)
      prefsRepo.setThemeStyle(AppThemeStyle.COSMIC_VIOLET)
      prefsRepo.setDarkMode(DarkModePreference.DARK)

      val subjId = db.subjectDao().insertSubject(SubjectEntity(name = "البرمجة وعلوم الحاسب", currentGrade = 96.0))
      db.lessonDao().insertLessons(
        listOf(
          LessonEntity(
            subjectId = subjId,
            title = "الخوارزميات",
            priority = LessonPriority.URGENT,
            difficulty = LessonDifficulty.HARD,
            estimatedMinutes = 50,
          )
        )
      )
      db.flashcardDao().insertFlashcard(
        FlashcardEntity(subjectId = subjId, question = "Big-O للبحث الثنائي", answer = "O(log n)")
      )
      db.errorNoteDao().insertErrorNote(
        ErrorNoteEntity(
          subjectId = subjId,
          question = "تعقيد الفرز السريع في أسوأ حالة",
          wrongAnswer = "O(n log n)",
          correctAnswer = "O(n^2)",
        )
      )
      db.examAttemptDao().insertAttempt(
        ExamAttemptEntity(
          subjectId = subjId,
          examTitle = "بروفة الخوارزميات",
          scorePercent = 90,
          totalQuestions = 10,
          correctCount = 9,
          durationMinutes = 20,
        )
      )
      db.studySessionDao().insertSession(
        StudySessionEntity(subjectId = subjId, lessonTitle = "الخوارزميات", durationMinutes = 30)
      )

      val backupJson = BackupManager.exportBackupToJson(db, prefsRepo)
      assertTrue(backupJson.contains("البرمجة وعلوم الحاسب"))

      db.subjectDao().deleteAllSubjects()
      assertTrue(db.subjectDao().getAllSubjectsSnapshot().isEmpty())

      prefsRepo.setStudentName("طالب آخر")
      prefsRepo.setDailyLessonGoal(2)

      val summary = BackupManager.restoreFromJson(backupJson, db, prefsRepo)
      assertEquals(1, summary.subjectsCount)
      assertEquals(1, summary.lessonsCount)
      assertEquals(1, summary.flashcardsCount)
      assertEquals(1, summary.errorNotesCount)

      val restoredSubjects = db.subjectDao().getAllSubjectsSnapshot()
      assertEquals("البرمجة وعلوم الحاسب", restoredSubjects.first().name)
      assertNotNull(restoredSubjects.first().currentGrade)
      assertEquals(96.0, restoredSubjects.first().currentGrade ?: 0.0, 0.01)
      assertEquals(1, db.examAttemptDao().getAllAttemptsSnapshot().size)
      assertEquals(1, db.studySessionDao().getAllSessionsSnapshot().size)

      val restoredPrefs = prefsRepo.preferences.first()
      assertEquals("سارة", restoredPrefs.studentName)
      assertEquals(5, restoredPrefs.dailyLessonGoal)
      assertEquals(AiTutorLevel.ADVANCED, restoredPrefs.aiTutorLevel)
      assertEquals(BacTrack.EGY_BAC_ENG_CS, restoredPrefs.bacTrack)
    } finally {
      db.close()
    }
  }
}
