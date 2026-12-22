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

    // Honest data invariants: Arabic (31), Physics Term 1+2 (29), History Term 1+2 (24), and English The Lost World (10) verified from official 2026-2027 PDFs; others remain null
    catalog.allLessons.forEach { lesson ->
      when (lesson.subjectId) {
        "arabic", "physics", "history" -> {
          val ps = lesson.pageStart
          val pe = lesson.pageEnd
          assertTrue("${lesson.subjectId} lesson must have verified pageStart >= 1: ${lesson.lessonId}", ps != null && ps >= 1)
          assertTrue("${lesson.subjectId} lesson must have verified pageEnd >= pageStart: ${lesson.lessonId}", pe != null && ps != null && pe >= ps)
        }
        "english" -> {
          if (lesson.lessonId.startsWith("en_story_")) {
            val ps = lesson.pageStart
            val pe = lesson.pageEnd
            assertTrue("English story chapter must have verified pageStart >= 1: ${lesson.lessonId}", ps != null && ps >= 1)
            assertTrue("English story chapter must have verified pageEnd >= pageStart: ${lesson.lessonId}", pe != null && ps != null && pe >= ps)
          } else {
            assertNull("Scanned English unit pageStart remains null until visually indexed: ${lesson.lessonId}", lesson.pageStart)
          }
        }
        else -> {
          assertNull("Page start must remain null until verified against official PDF: ${lesson.lessonId}", lesson.pageStart)
        }
      }
    }
    assertEquals("Expected 68 verified direct PDFs across all 12 academic subjects", 68, catalog.allPdfAssets.count { it.isDirectPdf })
    catalog.allPdfAssets.forEach { asset ->
      if (asset.sourceUrl.isNotBlank()) {
        assertTrue("PDF/portal URL must be HTTPS: ${asset.assetId}", asset.sourceUrl.startsWith("https://"))
      }
      if (asset.assetId == "chem_assessments") {
        assertTrue("chem_assessments is now a verified direct PDF", asset.isDirectPdf)
        assertEquals(BookVerificationStatus.COVER_VERIFIED, asset.verificationStatus)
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
        personalNotes = mapOf("acc_u1_l1" to "تذكر مراجعة قاعدة القيد المزدوج"),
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
    assertEquals("تذكر مراجعة قاعدة القيد المزدوج", decoded.personalNotes["acc_u1_l1"])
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
    assertTrue("Expected at least 114 lessons, found ${lessonIds.size}", lessonIds.size >= 114)

    val allQuestions = catalog.allLessons.flatMap { it.questions }
    assertTrue("Expected at least 853 total questions (including 13 modular banks), found ${allQuestions.size}", allQuestions.size >= 853)
    val questionIds = allQuestions.map { it.questionId }
    assertEquals("Duplicate question IDs detected", questionIds.size, questionIds.toSet().size)
    assertFalse("No placeholder page-reminder questions allowed", allQuestions.any { it.prompt.contains("بأي صفحة تقريباً") })

    val allVideos = catalog.allLessons.flatMap { it.videos }
    assertTrue("Expected at least 228 verified videos across all 114 lessons, found ${allVideos.size}", allVideos.size >= 228)
    val videoIds = allVideos.map { it.videoId }
    assertEquals("Duplicate video IDs detected", videoIds.size, videoIds.toSet().size)
    val ytIds = allVideos.mapNotNull { it.youtubeId }
    assertEquals("Every video must have a unique 11-char youtubeId", allVideos.size, ytIds.toSet().size)
    allVideos.forEach { v ->
      assertTrue("Video must have HTTPS URL: ${v.videoId}", v.url.startsWith("https://"))
      assertTrue("Video youtubeId must be 11 chars: ${v.videoId}", v.youtubeId != null && Regex("[A-Za-z0-9_-]{11}").matches(v.youtubeId))
      assertTrue("Video must have non-blank title: ${v.videoId}", v.title.isNotBlank())
      assertTrue("Video must have non-blank channelName: ${v.videoId}", v.channelName.isNotBlank())
    }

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
          assertEquals("Question ${q.questionId} has duplicate options", q.options.size, q.options.toSet().size)
        }
      }
      assertTrue("Every lesson must have at least 1 verified video: ${lesson.lessonId}", lesson.videos.isNotEmpty())
      val report = lesson.completenessReport(subjectHasDirectPdf = catalog.allPdfAssets.any { it.subjectId == lesson.subjectId && it.isDirectPdf })
      assertTrue("completenessReport percent out of range for ${lesson.lessonId}", report.percent in 0..100)
      if (lesson.contentStage != com.example.curriculum.LessonContentStage.VERIFIED || report.missingItemsAr.isNotEmpty()) {
        assertFalse("completenessReport must never auto-mark VERIFIED: ${lesson.lessonId}", report.qualityStatusLabelAr.startsWith("VERIFIED"))
      }
      assertTrue("Every lesson must have textbookSource: ${lesson.lessonId}", lesson.textbookSource.isNotBlank())
      assertTrue("Every lesson must have summarySections: ${lesson.lessonId}", lesson.summarySections.isNotEmpty())
      assertTrue("Every lesson must have >= 2 explanationSections: ${lesson.lessonId}", lesson.explanationSections.size >= 2)
      assertTrue("Every lesson must have >= 2 keyTerms: ${lesson.lessonId}", lesson.keyTerms.size >= 2)
      assertTrue("Every lesson must have examples/workedProblems/experiments: ${lesson.lessonId}",
        lesson.examples.isNotEmpty() || lesson.workedProblems.isNotEmpty() || lesson.experiments.isNotEmpty())
      assertTrue("Every lesson must have examTips: ${lesson.lessonId}", lesson.examTips.isNotEmpty())
      assertTrue("Every lesson must have finalReviewPoints: ${lesson.lessonId}", lesson.finalReviewPoints.isNotEmpty())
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
    assertTrue("Expected at least 133 History questions, found ${CurriculumRepository.questionsForSubject(history).size}",
      CurriculumRepository.questionsForSubject(history).size >= 133)
    assertEquals("History must have 6 direct PDFs (incl. official MOE Part 1)", 6, catalog.allPdfAssets.count { it.subjectId == "history" && it.isDirectPdf })
    assertTrue("History must include hist_moe_part1", catalog.allPdfAssets.any { it.assetId == "hist_moe_part1" && it.isDirectPdf })
    assertTrue("History must include hist_adwaa_2027", catalog.allPdfAssets.any { it.assetId == "hist_adwaa_2027" && it.isDirectPdf })
    assertTrue("All 24 History lessons must have structured timelineEvents", history.allLessons.all { it.timelineEvents.isNotEmpty() })

    val physics = CurriculumRepository.findSubject(catalog, "physics")!!
    assertEquals("Physics must have 29 official lessons (7 Term 1 + 22 Term 2)", 29, physics.allLessons.size)
    assertTrue("Expected at least 144 Physics questions, found ${CurriculumRepository.questionsForSubject(physics).size}",
      CurriculumRepository.questionsForSubject(physics).size >= 144)
    assertTrue("Physics lessons must include formulas", physics.allLessons.any { it.formulas.isNotEmpty() })
    assertTrue("Physics lessons must include workedProblems", physics.allLessons.any { it.workedProblems.isNotEmpty() })

    val english = CurriculumRepository.findSubject(catalog, "english")!!
    assertEquals("English must have 7 units (6 main + The Lost World novel)", 7, english.parts.sumOf { it.units.size })
    assertEquals("English must have 16 lessons (6 units + 10 The Lost World chapters)", 16, english.allLessons.size)
    assertTrue("Expected at least 91 English questions, found ${CurriculumRepository.questionsForSubject(english).size}",
      CurriculumRepository.questionsForSubject(english).size >= 91)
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

  @Test
  fun releaseIdentityAndVersionCodeExceedPublishedV501() {
    assertEquals("Application ID must remain unchanged", "com.aistudio.duroosy.kqmtxr", BuildConfig.APPLICATION_ID)
    assertTrue(
      "versionCode (${BuildConfig.VERSION_CODE}) must exceed live GitHub Release v5.0.1 (versionCode 6)",
      BuildConfig.VERSION_CODE > 6,
    )
    assertTrue("versionName must be non-blank", BuildConfig.VERSION_NAME.isNotBlank())
  }

  @Test
  fun dorryExplanationStylesIncludeAllElevenModes() {
    val styles = com.example.ai.DorryExplanationStyle.entries
    assertTrue("Expected at least 11 Dorry AI explanation styles, found ${styles.size}", styles.size >= 11)
    assertTrue(styles.contains(com.example.ai.DorryExplanationStyle.ANSWER_EVAL))
    assertTrue(styles.contains(com.example.ai.DorryExplanationStyle.CONCEPT_COMPARISON))
    assertTrue(styles.contains(com.example.ai.DorryExplanationStyle.FROM_ZERO))
    assertEquals(
      com.example.ai.DorryExplanationStyle.ANSWER_EVAL,
      com.example.ai.DorryExplanationStyle.fromKey("ANSWER_EVAL"),
    )
    assertEquals(
      com.example.ai.DorryExplanationStyle.CONCEPT_COMPARISON,
      com.example.ai.DorryExplanationStyle.fromKey("concept_comparison"),
    )
    assertEquals(
      com.example.ai.DorryExplanationStyle.FROM_ZERO,
      com.example.ai.DorryExplanationStyle.fromKey("FROM_ZERO"),
    )
  }
}
