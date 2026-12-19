package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DorryAiContext
import com.example.ai.TutorHistoryTurn
import com.example.data.BackupManager
import com.example.data.DuroosyDatabase
import com.example.data.FlashcardEntity
import com.example.data.LessonEntity
import com.example.data.MemorizationItemEntity
import com.example.data.ReflectionNoteEntity
import com.example.data.StudyPreferencesRepository
import com.example.data.StudySessionEntity
import com.example.data.SubjectEntity
import com.example.data.SubjectFileEntity
import com.example.notifications.StudyReminderScheduler
import com.example.update.UpdateInfo
import com.example.update.UpdateRepository
import com.example.update.UpdateVersionComparator
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar")
class DuroosyV5Test {

  private fun createInMemoryDb(context: Context): DuroosyDatabase =
    Room.inMemoryDatabaseBuilder(context, DuroosyDatabase::class.java)
      .allowMainThreadQueries()
      .build()

  @Test
  fun `migration 6 to 7 creates memorization and reflection tables without losing data`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_6_7_test.db"
    context.deleteDatabase(dbName)
    val config =
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbName)
        .callback(
          object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
              db.execSQL("CREATE TABLE subjects (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
              db.execSQL("INSERT INTO subjects (id, name) VALUES (1, 'الفيزياء')")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
          }
        )
        .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val db = helper.writableDatabase
    DuroosyDatabase.MIGRATION_6_7.migrate(db)

    // Existing row intact
    db.query("SELECT name FROM subjects WHERE id = 1").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("الفيزياء", c.getString(0))
    }
    // New tables accept inserts
    db.execSQL(
      "INSERT INTO memorization_items (subjectId, title, contentText, category, completedSegments, totalSegments, reviewCount, isMastered, createdAt) " +
        "VALUES (1, 'قانون أوم', 'V = I * R', 'قانون', 1, 2, 1, 0, 1000)"
    )
    db.execSQL(
      "INSERT INTO reflection_notes (subjectId, title, body, keyTakeaway, createdAt, updatedAt) " +
        "VALUES (1, 'ملاحظة', 'التيار يتناسب طردياً', 'V=IR', 1000, 1000)"
    )
    db.query("SELECT COUNT(*) FROM memorization_items").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }
    db.query("SELECT COUNT(*) FROM reflection_notes").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(1, c.getInt(0))
    }
    helper.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `backup v4 zip bundle round trip preserves tables lessonId and pdf bytes`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = createInMemoryDb(context)
    val prefs = StudyPreferencesRepository(context)

    val handoutsDir = File(context.filesDir, "handouts").apply { mkdirs() }
    val pdfFile = File(handoutsDir, "physics_ch1_test.pdf")
    val expectedPdfBytes = "%PDF-1.4\n%Duroosy test PDF content\n%%EOF".toByteArray(Charsets.UTF_8)
    pdfFile.writeBytes(expectedPdfBytes)

    val sid = db.subjectDao().insertSubject(SubjectEntity(name = "الفيزياء", colorIndex = 1, iconKey = "bolt"))
    val lid = db.lessonDao().insertLesson(LessonEntity(subjectId = sid, title = "التيار الكهربائي"))
    db.flashcardDao().insertFlashcard(FlashcardEntity(subjectId = sid, question = "ما وحدة التيار؟", answer = "الأمبير"))
    db.studySessionDao().insertSession(
      StudySessionEntity(subjectId = sid, lessonId = lid, lessonTitle = "التيار الكهربائي", durationMinutes = 25)
    )
    db.subjectFileDao().insertFile(
      SubjectFileEntity(
        subjectId = sid,
        title = "ملزمة الفصل الأول",
        filePath = pdfFile.absolutePath,
        pageCount = 1,
        sizeBytes = expectedPdfBytes.size.toLong(),
        sourceType = "PDF",
      )
    )
    db.memorizationDao().insertItem(
      MemorizationItemEntity(subjectId = sid, title = "قانون أوم", contentText = "V = I * R", totalSegments = 3)
    )
    db.reflectionNoteDao().insertNote(
      ReflectionNoteEntity(subjectId = sid, title = "فهم عميق", body = "المقاومة تعيق التيار", keyTakeaway = "R ثابتة أومياً")
    )

    val zipOut = ByteArrayOutputStream()
    BackupManager.exportBundleToZipStream(context, zipOut, db, prefs)
    val zipBytes = zipOut.toByteArray()
    assertTrue(zipBytes.isNotEmpty())

    // Wipe DB and original PDF to prove full restore
    pdfFile.delete()
    val restoredDb = createInMemoryDb(context)
    val summary =
      BackupManager.restoreBundleFromZipStream(
        context = context,
        inputStream = ByteArrayInputStream(zipBytes),
        database = restoredDb,
        preferencesRepository = prefs,
      )

    assertEquals(BackupManager.BACKUP_FORMAT_VERSION, summary.formatVersion)
    assertEquals(1, summary.subjectsCount)
    assertEquals(1, summary.lessonsCount)
    assertEquals(1, summary.flashcardsCount)
    assertEquals(1, summary.filesCount)

    val sessions = restoredDb.studySessionDao().getAllSessionsSnapshot()
    assertEquals(1, sessions.size)
    assertNotNull(sessions.first().lessonId)

    assertEquals(1, restoredDb.memorizationDao().getAllItemsSnapshot().size)
    assertEquals(1, restoredDb.reflectionNoteDao().getAllNotesSnapshot().size)

    val restoredFiles = restoredDb.subjectFileDao().getAllFilesSnapshot()
    assertEquals(1, restoredFiles.size)
    val restoredPdf = File(restoredFiles.first().filePath)
    assertTrue(restoredPdf.exists())
    assertArrayEquals(expectedPdfBytes, restoredPdf.readBytes())

    restoredPdf.delete()
    db.close()
    restoredDb.close()
  }

  @Test
  fun `backup v4 zip rejects tampered checksum without wiping existing data`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = createInMemoryDb(context)
    val prefs = StudyPreferencesRepository(context)
    db.subjectDao().insertSubject(SubjectEntity(name = "الأحياء"))

    val goodZip = ByteArrayOutputStream()
    BackupManager.exportBundleToZipStream(context, goodZip, db, prefs)

    // Tamper backup.json byte inside the ZIP while keeping original manifest.json checksum
    val tamperedOut = ByteArrayOutputStream()
    ZipInputStream(ByteArrayInputStream(goodZip.toByteArray())).use { zin ->
      ZipOutputStream(tamperedOut).use { zout ->
        var e = zin.nextEntry
        while (e != null) {
          val bytes = zin.readBytes()
          zout.putNextEntry(ZipEntry(e.name))
          if (e.name == "backup.json") {
            val modified = String(bytes, Charsets.UTF_8).replace("الأحياء", "تعديل")
            zout.write(modified.toByteArray(Charsets.UTF_8))
          } else {
            zout.write(bytes)
          }
          zout.closeEntry()
          e = zin.nextEntry
        }
      }
    }

    var threw = false
    try {
      BackupManager.restoreBundleFromZipStream(
        context = context,
        inputStream = ByteArrayInputStream(tamperedOut.toByteArray()),
        database = db,
        preferencesRepository = prefs,
      )
    } catch (_: Exception) {
      threw = true
    }
    assertTrue("Expected tampered ZIP to fail SHA-256 verification", threw)
    // Existing subject must remain intact
    assertEquals(1, db.subjectDao().getAllSubjectsSnapshot().size)
    assertEquals("الأحياء", db.subjectDao().getAllSubjectsSnapshot().first().name)
    db.close()
  }

  @Test
  fun `legacy v3 json backup restores cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = createInMemoryDb(context)
    val prefs = StudyPreferencesRepository(context)
    val legacyV3 =
      """
      {
        "formatVersion": 3,
        "subjects": [{"id": 10, "name": "الكيمياء", "colorIndex": 2, "iconKey": "science", "targetNote": ""}],
        "lessons": [{"id": 20, "subjectId": 10, "title": "الكيمياء العضوية", "status": "BACKLOG"}],
        "flashcards": [],
        "errorNotes": [],
        "weeklyClasses": [],
        "examAttempts": [],
        "studySessions": []
      }
      """.trimIndent()

    val summary = BackupManager.restoreFromJson(legacyV3, db, prefs)
    assertEquals(3, summary.formatVersion)
    assertEquals(1, summary.subjectsCount)
    assertEquals(1, summary.lessonsCount)
    db.close()
  }

  @Test
  fun `update comparator and latest json parser enforce https github and sha256`() {
    assertTrue(UpdateVersionComparator.isNewer(currentVersionCode = 5, remoteVersionCode = 6))
    assertFalse(UpdateVersionComparator.isNewer(currentVersionCode = 5, remoteVersionCode = 5))
    assertTrue(UpdateVersionComparator.isAllowedApkUrl("https://github.com/user/repo/releases/download/v5.1/app.apk"))
    assertFalse(UpdateVersionComparator.isAllowedApkUrl("http://github.com/user/repo/releases/download/v5.1/app.apk"))
    assertFalse(UpdateVersionComparator.isAllowedApkUrl("https://evil.example.com/app.apk"))

    val validSha = "a".repeat(64)
    val validJson =
      """
      {
        "versionName": "5.1",
        "versionCode": 6,
        "apkUrl": "https://github.com/example-owner/duroosy-android/releases/download/v5.1/duroosy-5.1.apk",
        "sha256": "$validSha",
        "sizeBytes": 12345678,
        "minSupportedVersionCode": 5,
        "forceUpdate": false,
        "releaseDate": "2026-12-20",
        "changelogAr": ["تحسين الأداء"],
        "changelogEn": ["Performance improvements"]
      }
      """.trimIndent()
    val parsed = UpdateRepository.parseLatestJson(validJson)
    assertEquals("5.1", parsed.versionName)
    assertEquals(6, parsed.versionCode)
    assertFalse(UpdateVersionComparator.isForceRequired(5, parsed))
    assertTrue(UpdateVersionComparator.isForceRequired(4, parsed))

    val badShaJson = validJson.replace(validSha, "not-a-sha")
    assertTrue(runCatching { UpdateRepository.parseLatestJson(badShaJson) }.isFailure)
    val httpJson = validJson.replace("https://", "http://")
    assertTrue(runCatching { UpdateRepository.parseLatestJson(httpJson) }.isFailure)
  }

  @Test
  fun `dorry ai context window compresses older turns and caps backoff`() {
    val history =
      (1..16).map { idx ->
        TutorHistoryTurn(
          isFromStudent = idx % 2 == 1,
          text = "رسالة رقم $idx " + "محتوى ".repeat(30),
        )
      }
    val window = DorryAiContext.buildWindow(history, maxRecentTurns = 6, maxSummaryChars = 400, maxTurnChars = 120)
    assertEquals(6, window.recentTurns.size)
    assertTrue(window.recentTurns.all { it.text.length <= 123 })
    assertTrue(window.compressedMemorySummary.isNotBlank())
    assertTrue(window.compressedMemorySummary.length <= 420)

    assertEquals(450L, DorryAiContext.retryDelayMillis(0))
    assertEquals(900L, DorryAiContext.retryDelayMillis(1))
    assertEquals(2200L, DorryAiContext.retryDelayMillis(10))
  }

  @Test
  fun `quiet hours handles overnight wrap around correctly`() {
    assertTrue(StudyReminderScheduler.isInQuietHours(23, true, quietStartHour = 22, quietEndHour = 7))
    assertTrue(StudyReminderScheduler.isInQuietHours(3, true, quietStartHour = 22, quietEndHour = 7))
    assertFalse(StudyReminderScheduler.isInQuietHours(14, true, quietStartHour = 22, quietEndHour = 7))
    assertFalse(StudyReminderScheduler.isInQuietHours(23, false, quietStartHour = 22, quietEndHour = 7))
  }
}
