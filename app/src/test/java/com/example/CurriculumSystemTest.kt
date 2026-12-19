package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.curriculum.BacTrackId
import com.example.curriculum.BookVerificationStatus
import com.example.curriculum.CurriculumCmsSync
import com.example.curriculum.CurriculumProgressStore
import com.example.curriculum.CurriculumRepository
import com.example.curriculum.CurriculumVisuals
import com.example.curriculum.LessonProgressRecord
import com.example.curriculum.LessonStudyStatus
import com.example.curriculum.PdfLibraryManager
import com.example.curriculum.StudentCurriculumProgress
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar")
class CurriculumSystemTest {

  @Test
  fun catalogLoadsAllThirteenSubjectsWithHonestMetadata() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val catalog = CurriculumRepository.loadCatalog(context, forceReload = true)

    assertEquals("Expected all 13 Egyptian Baccalaureate subjects", 13, catalog.subjects.size)
    assertTrue("Expected non-empty lessons", catalog.allLessons.isNotEmpty())
    assertTrue("Expected non-empty PDF catalog", catalog.allPdfAssets.isNotEmpty())

    // Honest data invariants: Arabic pages and History Term 2 pages verified from official 2026-2027 PDFs; others remain null
    catalog.allLessons.forEach { lesson ->
      when (lesson.subjectId) {
        "arabic" -> {
          assertTrue("Arabic lesson must have verified pageStart >= 1: ${lesson.lessonId}", lesson.pageStart != null && lesson.pageStart >= 1)
          assertTrue("Arabic lesson must have verified pageEnd >= pageStart: ${lesson.lessonId}", lesson.pageEnd != null && lesson.pageEnd >= lesson.pageStart!!)
        }
        "history" -> {
          if (lesson.pageStart != null) {
            assertTrue("History Term 2 pageStart must be >= 1: ${lesson.lessonId}", lesson.pageStart >= 1)
            assertTrue("History Term 2 pageEnd >= pageStart: ${lesson.lessonId}", lesson.pageEnd != null && lesson.pageEnd >= lesson.pageStart)
          }
        }
        else -> {
          assertNull("Page start must remain null until verified against official PDF: ${lesson.lessonId}", lesson.pageStart)
        }
      }
    }
    assertEquals("Expected 7 verified direct PDFs (4 Arabic + 3 History)", 7, catalog.allPdfAssets.count { it.isDirectPdf })
    catalog.allPdfAssets.forEach { asset ->
      if (asset.sourceUrl.isNotBlank()) {
        assertTrue("PDF/portal URL must be HTTPS: ${asset.assetId}", asset.sourceUrl.startsWith("https://"))
      }
      if (asset.assetId == "chem_assessments") {
        assertEquals(BookVerificationStatus.NOT_FOUND, asset.verificationStatus)
      }
    }
  }

  @Test
  fun trackFilteringReturnsThreeCoreOneSpecializationAndActivities() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val catalog = CurriculumRepository.loadCatalog(context, forceReload = true)

    val engProgramming =
      CurriculumRepository.subjectsForSelectedTrack(catalog, BacTrackId.ENGINEERING, "programming_ai")
    assertEquals(6, engProgramming.size)
    assertTrue(engProgramming.any { it.subjectId == "programming_ai" })
    assertFalse("Must not force both Engineering specializations", engProgramming.any { it.subjectId == "chemistry" })

    val medPhysics =
      CurriculumRepository.subjectsForSelectedTrack(catalog, BacTrackId.MEDICINE, "physics")
    assertEquals(6, medPhysics.size)
    assertTrue(medPhysics.any { it.subjectId == "physics" })
    assertFalse("Must not force both Medicine specializations", medPhysics.any { it.subjectId == "mathematics" })
  }

  @Test
  fun watchingVideoAloneDoesNotCompleteLesson() {
    val videoOnly = LessonProgressRecord(lessonId = "ar_u1_l1", videoWatched = true)
    assertEquals(LessonStudyStatus.IN_PROGRESS, videoOnly.status)
    assertEquals(25, videoOnly.progressPercent)

    val readAndQuiz =
      LessonProgressRecord(
        lessonId = "ar_u1_l1",
        videoWatched = false,
        explanationRead = true,
        quizCompleted = true,
        bestQuizScorePercent = 85,
      )
    assertEquals(LessonStudyStatus.COMPLETED, readAndQuiz.status)
    assertEquals(75, readAndQuiz.progressPercent)
    assertEquals(100, readAndQuiz.progressPercentFor(hasVideos = false))
    assertEquals(45, readAndQuiz.copy(quizCompleted = false, exercisesDone = false).progressPercentFor(hasVideos = false))
    assertEquals(55, readAndQuiz.copy(explanationRead = false).progressPercentFor(hasVideos = false))

    val allDone = readAndQuiz.copy(videoWatched = true)
    assertEquals(LessonStudyStatus.COMPLETED, allDone.status)
    assertEquals(100, allDone.progressPercent)
  }

  @Test
  fun progressStoreEncodeDecodeRoundTripPreservesState() {
    val original =
      StudentCurriculumProgress(
        selectedTrack = BacTrackId.BUSINESS,
        selectedSpecializationSubjectId = "accounting",
        lessons =
          mapOf(
            "acc_u1_l1" to
              LessonProgressRecord(
                lessonId = "acc_u1_l1",
                videoWatched = true,
                explanationRead = true,
                exercisesDone = true,
                quizCompleted = true,
                bestQuizScorePercent = 90,
                attemptsCount = 3,
                lastUpdatedMillis = 123456L,
              )
          ),
        videoPositionsSeconds = mapOf("vid_1" to 142),
        weakQuestionIds = setOf("q_weak_1", "q_weak_2"),
        bookmarkedLessonIds = setOf("acc_u1_l1", "ar_u5_l1"),
        readingFontScale = 1.2f,
        nightReadingMode = true,
        lessonScrollPositions = mapOf("acc_u1_l1" to 4),
        pdfBookmarks =
          mapOf(
            "hist_book_term2" to
              com.example.curriculum.CurriculumPdfBookmark(
                assetId = "hist_book_term2",
                lastPage = 12,
                bookmarkedPages = setOf(4, 12),
                pageNotes = mapOf(12 to "نقطة مراجعة مهمة"),
                updatedAtMillis = 555L,
              )
          ),
        lastOpenedLessonId = "acc_u1_l1",
        lastSyncedMillis = 999L,
      )

    val encoded = CurriculumProgressStore.encode(original)
    val decoded = CurriculumProgressStore.decode(encoded)

    assertEquals(original.selectedTrack, decoded.selectedTrack)
    assertEquals(original.selectedSpecializationSubjectId, decoded.selectedSpecializationSubjectId)
    assertEquals(original.lastOpenedLessonId, decoded.lastOpenedLessonId)
    assertEquals(original.weakQuestionIds, decoded.weakQuestionIds)
    assertEquals(original.bookmarkedLessonIds, decoded.bookmarkedLessonIds)
    assertEquals(1.2f, decoded.readingFontScale, 0.01f)
    assertTrue(decoded.nightReadingMode)
    assertEquals(12, decoded.pdfBookmarks["hist_book_term2"]?.lastPage)
    assertEquals(setOf(4, 12), decoded.pdfBookmarks["hist_book_term2"]?.bookmarkedPages)
    assertEquals("نقطة مراجعة مهمة", decoded.pdfBookmarks["hist_book_term2"]?.pageNotes?.get(12))
    assertEquals(4, decoded.lessonScrollPositions["acc_u1_l1"])
    assertEquals(3, decoded.lessons["acc_u1_l1"]?.attemptsCount)
    assertEquals(142, decoded.videoPositionsSeconds["vid_1"])
    assertEquals(90, decoded.lessons["acc_u1_l1"]?.bestQuizScorePercent)
    assertEquals(LessonStudyStatus.COMPLETED, decoded.lessons["acc_u1_l1"]?.status)
  }

  @Test
  fun pdfValidationRejectsHtmlAndAcceptsMagicHeader() {
    val tmpDir = kotlin.io.path.createTempDirectory("pdf_test").toFile()
    try {
      val emptyFile = File(tmpDir, "empty.pdf").apply { writeBytes(ByteArray(0)) }
      assertFalse(PdfLibraryManager.isValidPdfFile(emptyFile))

      val htmlFile = File(tmpDir, "fake.pdf").apply {
        writeText("<!DOCTYPE html><html><body>Not a PDF document</body></html>".repeat(3))
      }
      assertFalse(PdfLibraryManager.isValidPdfFile(htmlFile))

      val validPdf = File(tmpDir, "real.pdf").apply {
        writeText("%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj\n" + "0".repeat(80))
      }
      assertTrue(PdfLibraryManager.isValidPdfFile(validPdf))
    } finally {
      tmpDir.deleteRecursively()
    }
  }

  @Test
  fun catalogHasZeroDuplicateIdsAndMinimumTwoQuestionsPerLesson() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val catalog = CurriculumRepository.loadCatalog(context, forceReload = true)

    assertTrue("CMS validator must accept bundled catalog", CurriculumCmsSync.isValidCatalogPayload(catalog))

    val subjectIds = catalog.subjects.map { it.subjectId }
    assertEquals("Duplicate subject IDs detected", subjectIds.size, subjectIds.toSet().size)

    val lessonIds = catalog.allLessons.map { it.lessonId }
    assertEquals("Duplicate lesson IDs detected", lessonIds.size, lessonIds.toSet().size)
    assertTrue("Expected at least 75 lessons, found ${lessonIds.size}", lessonIds.size >= 75)

    val allQuestions = catalog.allLessons.flatMap { it.questions }
    assertTrue("Expected at least 543 total questions (including modular banks), found ${allQuestions.size}", allQuestions.size >= 543)
    val questionIds = allQuestions.map { it.questionId }
    assertEquals("Duplicate question IDs detected", questionIds.size, questionIds.toSet().size)
    assertFalse("No placeholder page-reminder questions allowed", allQuestions.any { it.prompt.contains("بأي صفحة تقريباً") })

    catalog.allPdfAssets.filter { it.isDirectPdf }.forEach { asset ->
      assertTrue("Direct PDF must have positive fileSizeBytes: ${asset.assetId}", (asset.fileSizeBytes ?: 0L) > 0L)
    }

    catalog.allLessons.forEach { lesson ->
      assertTrue("Estimated minutes must be positive: ${lesson.lessonId}", lesson.estimatedMinutes > 0)
      assertTrue(
        "Lesson ${lesson.lessonId} must have at least 2 questions, found ${lesson.questions.size}",
        lesson.questions.size >= 2,
      )
      if (lesson.subjectId == "arabic") {
        assertTrue("Arabic lesson must have >= 2 explanation sections: ${lesson.lessonId}", lesson.explanationSections.size >= 2)
        assertTrue("Arabic lesson must have >= 2 key terms: ${lesson.lessonId}", lesson.keyTerms.size >= 2)
        assertTrue("Arabic lesson must have >= 7 questions: ${lesson.lessonId}", lesson.questions.size >= 7)
      }
      lesson.questions.forEach { q ->
        assertTrue("Question ${q.questionId} must have modelAnswer", q.modelAnswer.isNotBlank())
        assertTrue("Question ${q.questionId} must have explanation", q.explanation.isNotBlank())
        if (q.options.isNotEmpty()) {
          val idx = q.correctOptionIndex
          assertTrue("Question ${q.questionId} has invalid correctOptionIndex=$idx", idx != null && idx in q.options.indices)
        }
      }
    }

    val arabic = CurriculumRepository.findSubject(catalog, "arabic")!!
    assertTrue("Expected at least 356 Arabic questions, found ${CurriculumRepository.questionsForSubject(arabic).size}",
      CurriculumRepository.questionsForSubject(arabic).size >= 356)
    assertTrue("Subject exam questions must match sum of lesson questions",
      CurriculumRepository.questionsForSubject(arabic).size == arabic.allLessons.sumOf { it.questions.size })
    val firstUnit = arabic.parts.first().units.first()
    assertEquals(firstUnit.lessons.sumOf { it.questions.size }, CurriculumRepository.questionsForUnit(firstUnit).size)

    val history = CurriculumRepository.findSubject(catalog, "history")!!
    assertEquals("History must have 24 official lessons", 24, history.allLessons.size)
    assertTrue("Expected at least 123 History questions, found ${CurriculumRepository.questionsForSubject(history).size}",
      CurriculumRepository.questionsForSubject(history).size >= 123)
  }

  @Test
  fun backupManagerRoundTripsCurriculumProgressAndSupportsLegacyJson() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.DuroosyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val prefsRepo = com.example.data.StudyPreferencesRepository(context)
      val progressRaw =
        CurriculumProgressStore.encode(
          StudentCurriculumProgress(
            selectedTrack = BacTrackId.ENGINEERING,
            nightReadingMode = true,
            bookmarkedLessonIds = setOf("hist_t2_u1_l1"),
          )
        )
      val exported = com.example.data.BackupManager.exportBackupToJson(db, prefsRepo, progressRaw)
      val parsed = JSONObject(exported)
      assertEquals(5, parsed.getInt("version"))
      assertTrue(parsed.has("curriculumProgress"))

      var restoredProgress: String? = null
      com.example.data.BackupManager.restoreFromJson(
        json = exported,
        database = db,
        preferencesRepository = prefsRepo,
        onRestoreCurriculumProgress = { restoredProgress = it },
      )
      assertTrue(!restoredProgress.isNullOrBlank())
      val decoded = CurriculumProgressStore.decode(restoredProgress!!)
      assertTrue(decoded.nightReadingMode)
      assertTrue("hist_t2_u1_l1" in decoded.bookmarkedLessonIds)

      // Legacy backup without curriculumProgress must still restore cleanly
      parsed.remove("curriculumProgress")
      var legacyCalled = false
      com.example.data.BackupManager.restoreFromJson(
        json = parsed.toString(),
        database = db,
        preferencesRepository = prefsRepo,
        onRestoreCurriculumProgress = { legacyCalled = true },
      )
      assertFalse(legacyCalled)
    } finally {
      db.close()
    }
  }

  @Test
  fun studyUiStateIncludesCurriculumProgressInXpAndBadges() {
    val base = com.example.ui.StudyUiState()
    val enriched =
      base.copy(
        curriculumCompletedLessonsCount = 2,
        curriculumQuizAttemptsCount = 1,
      )
    assertEquals(base.xpPoints + (2 * 30) + 15, enriched.xpPoints)
    assertTrue(enriched.badges.first { it.id == "exam_taker" }.unlocked)
  }

  @Test
  fun everySubjectHasDistinctBundledCoverResource() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val catalog = CurriculumRepository.loadCatalog(context, forceReload = true)

    val coverIds = catalog.subjects.map { subj ->
      val resId = CurriculumVisuals.subjectCoverRes(subj.subjectId)
      assertNotEquals("Subject ${subj.subjectId} must not fall back to generic hero", R.drawable.img_study_hero, resId)
      resId
    }
    assertEquals("All 13 subjects must have distinct cover drawables", 13, coverIds.toSet().size)
  }

  @Test
  fun imageAssetsManifestParsesAllSeventeenAssets() {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val raw = context.assets.open("curriculum/image_assets_manifest.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    val root = JSONObject(raw)
    val arr = root.getJSONArray("assets")
    assertEquals("Expected 17 bundled raster assets in manifest", 17, arr.length())

    val ids = mutableSetOf<String>()
    var subjectCoverCount = 0
    for (i in 0 until arr.length()) {
      val item = arr.getJSONObject(i)
      val id = item.getString("imageId")
      assertTrue("Duplicate imageId in manifest: $id", ids.add(id))
      if (item.getString("usage") == "subject_cover") {
        subjectCoverCount++
        assertEquals("generated_by_duroosy", item.getString("sourceType"))
      }
    }
    assertEquals("Expected 13 subject_cover entries", 13, subjectCoverCount)
  }

  @Test
  fun cmsPayloadValidationRejectsDuplicateSubjects() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val catalog = CurriculumRepository.loadCatalog(context, forceReload = true)
    val duped = catalog.copy(subjects = catalog.subjects + catalog.subjects.first())
    assertFalse("CMS validator must reject duplicate subjects", CurriculumCmsSync.isValidCatalogPayload(duped))
    assertFalse("CMS validator must reject empty subjects", CurriculumCmsSync.isValidCatalogPayload(catalog.copy(subjects = emptyList())))
  }
}
