package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.BackupManager
import com.example.data.CuratedChannelKind
import com.example.data.DuroosyDatabase
import com.example.data.EducationalCatalog
import com.example.data.ErrorNoteEntity
import com.example.data.LessonEntity
import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.MockExamDraftEntity
import com.example.data.PdfBookmarkEntity
import com.example.data.SpacedRepetitionEngine
import com.example.data.SpacedReviewRating
import com.example.data.StudyPreferencesRepository
import com.example.data.StudyRepository
import com.example.data.SubjectEntity
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.data.UiDensityMode
import com.example.data.YouTubePlaylistHelper
import com.example.notifications.StudyReminderScheduler
import com.example.ui.NextBestActionType
import com.example.ui.PlannerEngine
import com.example.ui.PlanningHorizon
import java.io.File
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
class DuroosyV4RegressionTest {

  private fun buildRepo(db: DuroosyDatabase): StudyRepository =
    StudyRepository(
      subjectDao = db.subjectDao(),
      lessonDao = db.lessonDao(),
      weeklyClassDao = db.weeklyClassDao(),
      flashcardDao = db.flashcardDao(),
      subjectFileDao = db.subjectFileDao(),
      errorNoteDao = db.errorNoteDao(),
      examAttemptDao = db.examAttemptDao(),
      studySessionDao = db.studySessionDao(),
      tutorChatDao = db.tutorChatDao(),
      pdfBookmarkDao = db.pdfBookmarkDao(),
      mockExamDraftDao = db.mockExamDraftDao(),
      appNotificationDao = db.appNotificationDao(),
    )

  @Test
  fun `migration 5 to 6 preserves v5 data and enables v6 bookmarks drafts chat and notifications`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val dbName = "duroosy_migration_5_6_test.db"
      context.deleteDatabase(dbName)

      val openHelper =
        FrameworkSQLiteOpenHelperFactory()
          .create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
              .name(dbName)
              .callback(
                object : SupportSQLiteOpenHelper.Callback(5) {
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
                        `currentGrade` REAL,
                        `maxGrade` REAL NOT NULL DEFAULT 100.0,
                        `isExcludedFromTotal` INTEGER NOT NULL DEFAULT 0,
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
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_weekly_classes_subjectId` ON `weekly_classes` (`subjectId`)")
                    db.execSQL(
                      """
                      CREATE TABLE IF NOT EXISTS `flashcards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `question` TEXT NOT NULL,
                        `answer` TEXT NOT NULL,
                        `needsPractice` INTEGER NOT NULL,
                        `repetitions` INTEGER NOT NULL DEFAULT 0,
                        `intervalDays` INTEGER NOT NULL DEFAULT 0,
                        `easeFactor` REAL NOT NULL DEFAULT 2.5,
                        `nextReviewAtMillis` INTEGER NOT NULL DEFAULT 0,
                        `lastReviewedAtMillis` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_subjectId` ON `flashcards` (`subjectId`)")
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
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_subject_files_subjectId` ON `subject_files` (`subjectId`)")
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
                        `reviewCount` INTEGER NOT NULL DEFAULT 0,
                        `lastReviewedAtMillis` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_error_notes_subjectId` ON `error_notes` (`subjectId`)")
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
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_attempts_subjectId` ON `exam_attempts` (`subjectId`)")
                    db.execSQL(
                      """
                      CREATE TABLE IF NOT EXISTS `study_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `lessonId` INTEGER,
                        `lessonTitle` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON DELETE CASCADE
                      )
                      """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_subjectId` ON `study_sessions` (`subjectId`)")

                    db.execSQL(
                      "INSERT INTO subjects (id, name, colorIndex, iconKey, targetNote, createdAt) VALUES (7, 'الرياضيات', 1, 'calculate', 'تفاضل', 2000)"
                    )
                    db.execSQL(
                      "INSERT INTO lessons (id, subjectId, title, notes, resourceUrl, pageRef, status, priority, difficulty, estimatedMinutes, isPinnedToday, needsReview, hasWatched, hasSummarized, hasPracticed, createdAt) VALUES (70, 7, 'النهايات', '', '', '', 'BACKLOG', 'MEDIUM', 'MODERATE', 35, 0, 0, 0, 0, 0, 2000)"
                    )
                    db.execSQL(
                      "INSERT INTO subject_files (id, subjectId, title, filePath, pageCount, sizeBytes, sourceType, lastSummary, createdAt) VALUES (700, 7, 'ملزمة التفاضل', '/tmp/diff.pdf', 12, 1024, 'PDF_TRIM', '', 2000)"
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
          .addMigrations(DuroosyDatabase.MIGRATION_5_6, DuroosyDatabase.MIGRATION_6_7)
          .allowMainThreadQueries()
          .build()
      try {
        val subjects = migratedDb.subjectDao().getAllSubjectsSnapshot()
        assertEquals(1, subjects.size)
        assertFalse(subjects.first().isArchived)

        val lessons = migratedDb.lessonDao().getAllLessonsSnapshot()
        assertEquals(1, lessons.size)
        assertFalse(lessons.first().isArchived)

        val repo = buildRepo(migratedDb)
        repo.savePdfBookmark(PdfBookmarkEntity(fileId = 700L, lastPage = 4, bookmarkedPagesCsv = "1,4", pageNotesJson = "{\"4\":\"مراجعة القانون\"}"))
        assertEquals(4, repo.getPdfBookmark(700L)?.lastPage)

        repo.logNotification("REMINDER", "تذكير", "راجع النهايات")
        assertEquals(1, migratedDb.appNotificationDao().getAllNotificationsSnapshot().size)

        repo.addTutorMessage(7L, "USER", "اشرح النهايات", "ملزمة التفاضل")
        assertEquals(1, migratedDb.tutorChatDao().getAllMessagesSnapshot().size)
      } finally {
        migratedDb.close()
        context.deleteDatabase(dbName)
      }
    }

  @Test
  fun `spaced repetition distinguishes HARD 6h from AGAIN 1 day`() {
    val now = 1_700_000_000_000L
    val hard = SpacedRepetitionEngine.scheduleNext(2, 3, 2.5f, SpacedReviewRating.HARD, now)
    val again = SpacedRepetitionEngine.scheduleNext(0, 0, 2.5f, SpacedReviewRating.AGAIN, now)
    assertEquals(now + 6L * 3_600_000L, hard.nextReviewAtMillis)
    assertEquals(1, again.repetitions)
    assertEquals(now + 24L * 3_600_000L, again.nextReviewAtMillis)
  }

  @Test
  fun `mock exam draft persistence save read and clear works`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, DuroosyDatabase::class.java).allowMainThreadQueries().build()
    try {
      val repo = buildRepo(db)
      repo.saveMockExamDraft(
        MockExamDraftEntity(
          subjectId = 1L,
          subjectName = "الفيزياء",
          examTitle = "بروفة الكهرباء",
          mode = "MIXED",
          difficulty = "MEDIUM",
          totalSeconds = 900,
          deadlineWallMillis = 9_999_999_999_999L,
          questionsJson = "[{\"type\":\"MCQ\",\"question\":\"Q1\",\"options\":[\"A\",\"B\"],\"correctIndex\":0}]",
          mcqSelectionsJson = "[0]",
          essayTextsJson = "[\"\"]",
        )
      )
      val saved = repo.getMockExamDraftSnapshot()
      assertNotNull(saved)
      assertEquals("بروفة الكهرباء", saved?.examTitle)

      repo.clearMockExamDraft()
      assertNull(repo.getMockExamDraftSnapshot())
    } finally {
      db.close()
    }
  }

  @Test
  fun `backup v3 preserves ui density audio quiet hours rest days and tutor chat`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = StudyPreferencesRepository(context)
    val db = Room.inMemoryDatabaseBuilder(context, DuroosyDatabase::class.java).allowMainThreadQueries().build()
    try {
      prefsRepo.setUiPreferences(UiDensityMode.COMPACT, 1.15f, true)
      prefsRepo.setAppLanguage(AppLanguage.ENGLISH)
      prefsRepo.setAudioAndHaptics(soundEnabled = false, uiSoundsEnabled = false, ambientVolume = 0.4f, hapticsEnabled = false)
      prefsRepo.setQuietHours(enabled = true, startHour = 22, endHour = 6)
      prefsRepo.setRestWeekDaysCsv("6")
      prefsRepo.setHomeHiddenSectionsCsv("tools_grid")

      val sid = db.subjectDao().insertSubject(SubjectEntity(name = "الأحياء", isArchived = true))
      db.tutorChatDao().insertMessage(
        com.example.data.TutorChatMessageEntity(subjectId = sid, role = "USER", text = "ملخص الوراثة")
      )

      val json = BackupManager.exportBackupToJson(db, prefsRepo)
      db.subjectDao().deleteAllSubjects()
      db.tutorChatDao().deleteAllMessages()
      prefsRepo.clearAllPreferences()

      BackupManager.restoreFromJson(json, db, prefsRepo)
      val restoredPrefs = prefsRepo.preferences.first()
      assertEquals(UiDensityMode.COMPACT, restoredPrefs.uiDensity)
      assertEquals(1.15f, restoredPrefs.fontScale, 0.01f)
      assertTrue(restoredPrefs.reduceMotion)
      assertEquals(AppLanguage.ENGLISH, restoredPrefs.appLanguage)
      assertFalse(restoredPrefs.soundEnabled)
      assertTrue(restoredPrefs.quietHoursEnabled)
      assertEquals(22, restoredPrefs.quietStartHour)
      assertEquals("6", restoredPrefs.restWeekDaysCsv)
      assertEquals("tools_grid", restoredPrefs.homeHiddenSectionsCsv)
      assertTrue(db.subjectDao().getAllSubjectsSnapshot().first().isArchived)
      assertEquals(1, db.tutorChatDao().getAllMessagesSnapshot().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `educational catalog detects curated search query vs channel id and youtube helper builds url`() {
    val engChannels = EducationalCatalog.curatedChannelsForSubject("اللغة الإنجليزية")
    assertTrue(engChannels.any { it.kind == CuratedChannelKind.SEARCH_QUERY })

    val csChannels = EducationalCatalog.curatedChannelsForSubject("البرمجة وعلوم الحاسب")
    assertTrue(csChannels.any { it.kind == CuratedChannelKind.CHANNEL_ID })
    assertTrue(EducationalCatalog.officialPlatforms.size >= 3)

    val searchUrl = YouTubePlaylistHelper.buildSearchQueryUrl("التفاضل", "الرياضيات", "البكالوريا")
    assertTrue(searchUrl.startsWith("https://www.youtube.com/results?search_query="))
  }

  @Test
  fun `planner engine skips rest days supports monthly horizon and picks next best action`() {
    val physics = SubjectEntity(id = 1L, name = "الفيزياء", examDateMillis = System.currentTimeMillis() + 2 * 86_400_000L)
    val lessons =
      (1..6).map { idx ->
        LessonWithSubject(
          lesson = LessonEntity(id = idx.toLong(), subjectId = 1L, title = "درس $idx", estimatedMinutes = 40),
          subject = physics,
        )
      }

    val weekly =
      PlannerEngine.buildSchedule(
        pending = lessons,
        hoursPerDay = 2,
        restWeekDaysSet = setOf(1),
        horizon = PlanningHorizon.WEEKLY,
        todayIndex = 0,
      )
    assertTrue(weekly.any { it.isRestDay && it.dayOffset == 1 })
    assertFalse(weekly[0].isRestDay)

    val monthly =
      PlannerEngine.buildSchedule(
        pending = (1..35).map { idx ->
          LessonWithSubject(
            lesson = LessonEntity(id = idx.toLong(), subjectId = 1L, title = "M$idx", estimatedMinutes = 60),
            subject = physics,
          )
        },
        hoursPerDay = 1,
        horizon = PlanningHorizon.MONTHLY,
        todayIndex = 0,
      )
    assertEquals(30, monthly.size)

    val urgent =
      PlannerEngine.recommendNextBestAction(
        pendingLessons = lessons,
        upcomingExams = listOf(SubjectWithLessons(physics, lessons.map { it.lesson })),
        dueFlashcardsCount = 8,
        unresolvedErrorsCount = 4,
        errorLogSubjectId = 1L,
        flashcardSubjectId = 1L,
      )
    assertEquals(NextBestActionType.URGENT_EXAM_RESCUE, urgent.type)

    val flashcardsAction =
      PlannerEngine.recommendNextBestAction(
        pendingLessons = lessons,
        upcomingExams = emptyList(),
        dueFlashcardsCount = 6,
        unresolvedErrorsCount = 4,
        errorLogSubjectId = 1L,
        flashcardSubjectId = 1L,
      )
    assertEquals(NextBestActionType.DUE_FLASHCARDS, flashcardsAction.type)
  }

  @Test
  fun `quiet hours handles overnight wrap around and daytime windows`() {
    assertFalse(StudyReminderScheduler.isInQuietHours(23, quietHoursEnabled = false, quietStartHour = 22, quietEndHour = 7))
    assertTrue(StudyReminderScheduler.isInQuietHours(23, quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7))
    assertTrue(StudyReminderScheduler.isInQuietHours(6, quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7))
    assertFalse(StudyReminderScheduler.isInQuietHours(7, quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7))
    assertTrue(StudyReminderScheduler.isInQuietHours(14, quietHoursEnabled = true, quietStartHour = 13, quietEndHour = 16))
    assertFalse(StudyReminderScheduler.isInQuietHours(16, quietHoursEnabled = true, quietStartHour = 13, quietEndHour = 16))
  }

  @Test
  fun `repository lesson quick actions and deleteAllUserData clean everything`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = StudyPreferencesRepository(context)
    val db = Room.inMemoryDatabaseBuilder(context, DuroosyDatabase::class.java).allowMainThreadQueries().build()
    try {
      val repo = buildRepo(db)
      val subjA = repo.addSubject("الفيزياء", 0, "science", "")!!
      val subjB = repo.addSubject("الكيمياء", 1, "biotech", "")!!
      val lessonId =
        repo.addLesson(subjA, "المقاومة", "", "", "", LessonStatus.BACKLOG, com.example.data.LessonPriority.MEDIUM, com.example.data.LessonDifficulty.MODERATE, 30)!!

      val orig = db.lessonDao().getLessonById(lessonId)!!
      val copyId = repo.duplicateLesson(orig)!!
      repo.moveLessonToSubject(copyId, subjB)
      repo.setLessonArchived(lessonId, true)

      assertEquals(subjB, db.lessonDao().getLessonById(copyId)?.subjectId)
      assertTrue(db.lessonDao().getLessonById(lessonId)?.isArchived == true)

      val fileId = repo.addSubjectFile(subjA, "ملزمة", File(context.filesDir, "handouts/test.pdf").apply { parentFile?.mkdirs(); writeText("pdf") }.absolutePath, 1, 3, "PDF_TRIM")
      repo.savePdfBookmark(PdfBookmarkEntity(fileId = fileId, lastPage = 0))
      repo.logNotification("TEST", "T", "B")
      prefsRepo.setStudentName("اختبار")

      repo.deleteAllUserData(context, db, prefsRepo)
      assertTrue(db.subjectDao().getAllSubjectsSnapshot().isEmpty())
      assertTrue(db.appNotificationDao().getAllNotificationsSnapshot().isEmpty())
      assertTrue(db.pdfBookmarkDao().getAllBookmarksSnapshot().isEmpty())
      assertEquals("أحمد", prefsRepo.preferences.first().studentName)
    } finally {
      db.close()
    }
  }
}
