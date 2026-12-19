package com.example.data

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.room.withTransaction
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.example.curriculum.CurriculumProgressStore
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

  const val BACKUP_FORMAT_VERSION = 5
  private const val ENTRY_MANIFEST = "manifest.json"
  private const val ENTRY_DATA_JSON = "backup.json"
  private const val HANDOUTS_PREFIX = "handouts/"
  private const val MAX_JSON_BYTES = 20L * 1024L * 1024L
  private const val MAX_SINGLE_FILE_BYTES = 100L * 1024L * 1024L
  private const val MAX_TOTAL_RESTORE_BYTES = 500L * 1024L * 1024L

  data class RestoreSummary(
    val subjectsCount: Int,
    val lessonsCount: Int,
    val flashcardsCount: Int,
    val errorNotesCount: Int,
    val filesCount: Int = 0,
    val formatVersion: Int = BACKUP_FORMAT_VERSION,
  )

  private fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun sha256Hex(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buf = ByteArray(16 * 1024)
      var read = input.read(buf)
      while (read > 0) {
        md.update(buf, 0, read)
        read = input.read(buf)
      }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
  }

  private fun safeLongOrNull(obj: JSONObject, key: String): Long? =
    if (obj.has(key) && !obj.isNull(key)) obj.getLong(key) else null

  private fun safeDoubleOrNull(obj: JSONObject, key: String): Double? =
    if (obj.has(key) && !obj.isNull(key)) obj.getDouble(key) else null

  private fun isSafeHandoutEntryName(name: String): Boolean {
    if (!name.startsWith(HANDOUTS_PREFIX)) return false
    val rel = name.removePrefix(HANDOUTS_PREFIX)
    if (rel.isBlank() || rel.contains("..") || rel.contains("/") || rel.contains("\\")) return false
    return rel.endsWith(".pdf", ignoreCase = true) || rel.matches(Regex("[a-zA-Z0-9._-]+"))
  }

  private fun ensureEnoughSpace(targetDir: File, requiredBytes: Long) {
    val existing = if (targetDir.exists()) targetDir else targetDir.parentFile ?: targetDir
    runCatching {
      val stat = StatFs(existing.absolutePath)
      val available = stat.availableBytes
      val needed = requiredBytes + 8L * 1024L * 1024L
      if (available < needed) {
        error("المساحة الحرة غير كافية لاستعادة النسخة الاحتياطية")
      }
    }
  }

  suspend fun exportBackupToJson(
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
    curriculumProgressJson: String? = null,
  ): String =
    withContext(Dispatchers.IO) {
      val subjects = database.subjectDao().getAllSubjectsSnapshot()
      val lessons = database.lessonDao().getAllLessonsSnapshot()
      val classes = database.weeklyClassDao().getAllClassesSnapshot()
      val flashcards = database.flashcardDao().getAllFlashcardsSnapshot()
      val errorNotes = database.errorNoteDao().getAllErrorNotesSnapshot()
      val examAttempts = database.examAttemptDao().getAllAttemptsSnapshot()
      val studySessions = database.studySessionDao().getAllSessionsSnapshot()
      val tutorMessages = database.tutorChatDao().getAllMessagesSnapshot()
      val subjectFiles = database.subjectFileDao().getAllFilesSnapshot()
      val pdfBookmarks = database.pdfBookmarkDao().getAllBookmarksSnapshot()
      val mockExamDraft = database.mockExamDraftDao().getDraftSnapshot()
      val appNotifications = database.appNotificationDao().getAllNotificationsSnapshot()
      val memorizationItems = database.memorizationDao().getAllItemsSnapshot()
      val reflectionNotes = database.reflectionNoteDao().getAllNotesSnapshot()
      val prefs = preferencesRepository.preferences.first()

      val root = JSONObject()
      root.put("version", BACKUP_FORMAT_VERSION)
      root.put("appVersion", "5.0")
      root.put("exportedAt", System.currentTimeMillis())
      if (!curriculumProgressJson.isNullOrBlank()) {
        runCatching { root.put("curriculumProgress", JSONObject(curriculumProgressJson)) }
      }

      val prefsObj =
        JSONObject().apply {
          put("studentName", prefs.studentName)
          put("dailyLessonGoal", prefs.dailyLessonGoal)
          put("defaultFocusMinutes", prefs.defaultFocusMinutes)
          put("autoPlanHoursPerDay", prefs.autoPlanHoursPerDay)
          put("country", prefs.country.name)
          put("studyStage", prefs.studyStage.name)
          put("bacTrack", prefs.bacTrack.name)
          put("aiTutorLevel", prefs.aiTutorLevel.name)
          put("aiStyleHint", prefs.aiStyleHint)
          put("aiVoiceSpeed", prefs.aiVoiceSpeed.toDouble())
          put("themeStyle", prefs.themeStyle.name)
          put("darkMode", prefs.darkMode.name)
          put("dynamicColorEnabled", prefs.dynamicColorEnabled)
          put("uiDensity", prefs.uiDensity.name)
          put("fontScale", prefs.fontScale.toDouble())
          put("reduceMotion", prefs.reduceMotion)
          put("appLanguage", prefs.appLanguage.name)
          put("soundEnabled", prefs.soundEnabled)
          put("uiSoundsEnabled", prefs.uiSoundsEnabled)
          put("ambientVolume", prefs.ambientVolume.toDouble())
          put("hapticsEnabled", prefs.hapticsEnabled)
          put("vibrateOnTimerEnd", prefs.vibrateOnTimerEnd)
          put("reminderEnabled", prefs.reminderEnabled)
          put("reminderHour", prefs.reminderHour)
          put("reminderMinute", prefs.reminderMinute)
          put("quietHoursEnabled", prefs.quietHoursEnabled)
          put("quietStartHour", prefs.quietStartHour)
          put("quietEndHour", prefs.quietEndHour)
          put("restWeekDaysCsv", prefs.restWeekDaysCsv)
          put("homeHiddenSectionsCsv", prefs.homeHiddenSectionsCsv)
        }
      root.put("preferences", prefsObj)

      root.put(
        "subjects",
        JSONArray().apply {
          subjects.forEach { s ->
            put(
              JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("colorIndex", s.colorIndex)
                put("iconKey", s.iconKey)
                put("targetNote", s.targetNote)
                if (s.examDateMillis != null) put("examDateMillis", s.examDateMillis)
                if (s.currentGrade != null) put("currentGrade", s.currentGrade)
                put("maxGrade", s.maxGrade)
                put("isExcludedFromTotal", s.isExcludedFromTotal)
                put("isArchived", s.isArchived)
                put("createdAt", s.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "lessons",
        JSONArray().apply {
          lessons.forEach { l ->
            put(
              JSONObject().apply {
                put("id", l.id)
                put("subjectId", l.subjectId)
                put("title", l.title)
                put("notes", l.notes)
                put("resourceUrl", l.resourceUrl)
                put("pageRef", l.pageRef)
                put("status", l.status.name)
                put("priority", l.priority.name)
                put("difficulty", l.difficulty.name)
                put("estimatedMinutes", l.estimatedMinutes)
                put("isPinnedToday", l.isPinnedToday)
                put("needsReview", l.needsReview)
                put("hasWatched", l.hasWatched)
                put("hasSummarized", l.hasSummarized)
                put("hasPracticed", l.hasPracticed)
                put("isArchived", l.isArchived)
                if (l.completedAt != null) put("completedAt", l.completedAt)
                put("createdAt", l.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "weeklyClasses",
        JSONArray().apply {
          classes.forEach { c ->
            put(
              JSONObject().apply {
                put("subjectId", c.subjectId)
                put("dayIndex", c.dayIndex)
                put("startHour", c.startHour)
                put("startMinute", c.startMinute)
                put("locationNote", c.locationNote)
                put("lastCheckedDateKey", c.lastCheckedDateKey)
                put("createdAt", c.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "flashcards",
        JSONArray().apply {
          flashcards.forEach { f ->
            put(
              JSONObject().apply {
                put("subjectId", f.subjectId)
                put("question", f.question)
                put("answer", f.answer)
                put("needsPractice", f.needsPractice)
                put("repetitions", f.repetitions)
                put("intervalDays", f.intervalDays)
                put("easeFactor", f.easeFactor.toDouble())
                put("nextReviewAtMillis", f.nextReviewAtMillis)
                if (f.lastReviewedAtMillis != null) put("lastReviewedAtMillis", f.lastReviewedAtMillis)
                put("createdAt", f.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "errorNotes",
        JSONArray().apply {
          errorNotes.forEach { e ->
            put(
              JSONObject().apply {
                put("subjectId", e.subjectId)
                put("question", e.question)
                put("wrongAnswer", e.wrongAnswer)
                put("correctAnswer", e.correctAnswer)
                put("explanation", e.explanation)
                put("sourceTitle", e.sourceTitle)
                put("isResolved", e.isResolved)
                put("reviewCount", e.reviewCount)
                if (e.lastReviewedAtMillis != null) put("lastReviewedAtMillis", e.lastReviewedAtMillis)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "examAttempts",
        JSONArray().apply {
          examAttempts.forEach { a ->
            put(
              JSONObject().apply {
                put("subjectId", a.subjectId)
                put("examTitle", a.examTitle)
                put("scorePercent", a.scorePercent)
                put("totalQuestions", a.totalQuestions)
                put("correctCount", a.correctCount)
                put("durationMinutes", a.durationMinutes)
                put("weakTopicsNote", a.weakTopicsNote)
                put("createdAt", a.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "studySessions",
        JSONArray().apply {
          studySessions.forEach { s ->
            put(
              JSONObject().apply {
                put("subjectId", s.subjectId)
                if (s.lessonId != null) put("lessonId", s.lessonId)
                put("lessonTitle", s.lessonTitle)
                put("durationMinutes", s.durationMinutes)
                put("createdAt", s.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "tutorMessages",
        JSONArray().apply {
          tutorMessages.forEach { m ->
            put(
              JSONObject().apply {
                if (m.subjectId != null) put("subjectId", m.subjectId)
                put("role", m.role)
                put("text", m.text)
                put("attachmentTitle", m.attachmentTitle)
                put("createdAt", m.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "subjectFiles",
        JSONArray().apply {
          subjectFiles.forEach { f ->
            val fileName = File(f.filePath).name
            put(
              JSONObject().apply {
                put("id", f.id)
                put("subjectId", f.subjectId)
                put("title", f.title)
                put("fileName", fileName)
                put("pageCount", f.pageCount)
                put("sizeBytes", f.sizeBytes)
                put("sourceType", f.sourceType)
                put("lastSummary", f.lastSummary)
                put("createdAt", f.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "pdfBookmarks",
        JSONArray().apply {
          pdfBookmarks.forEach { b ->
            put(
              JSONObject().apply {
                put("fileId", b.fileId)
                put("lastPage", b.lastPage)
                put("bookmarkedPagesCsv", b.bookmarkedPagesCsv)
                put("pageNotesJson", b.pageNotesJson)
                put("updatedAt", b.updatedAt)
              }
            )
          }
        },
      )

      if (mockExamDraft != null) {
        root.put(
          "mockExamDraft",
          JSONObject().apply {
            put("subjectId", mockExamDraft.subjectId)
            put("subjectName", mockExamDraft.subjectName)
            put("examTitle", mockExamDraft.examTitle)
            put("mode", mockExamDraft.mode)
            put("difficulty", mockExamDraft.difficulty)
            put("totalSeconds", mockExamDraft.totalSeconds)
            put("deadlineWallMillis", mockExamDraft.deadlineWallMillis)
            put("questionsJson", mockExamDraft.questionsJson)
            put("mcqSelectionsJson", mockExamDraft.mcqSelectionsJson)
            put("essayTextsJson", mockExamDraft.essayTextsJson)
            put("updatedAt", mockExamDraft.updatedAt)
          },
        )
      }

      root.put(
        "appNotifications",
        JSONArray().apply {
          appNotifications.forEach { n ->
            put(
              JSONObject().apply {
                put("type", n.type)
                put("title", n.title)
                put("body", n.body)
                put("isRead", n.isRead)
                put("createdAt", n.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "memorizationItems",
        JSONArray().apply {
          memorizationItems.forEach { m ->
            put(
              JSONObject().apply {
                if (m.subjectId != null) put("subjectId", m.subjectId)
                put("title", m.title)
                put("contentText", m.contentText)
                put("category", m.category)
                put("completedSegments", m.completedSegments)
                put("totalSegments", m.totalSegments)
                put("reviewCount", m.reviewCount)
                put("isMastered", m.isMastered)
                put("createdAt", m.createdAt)
              }
            )
          }
        },
      )

      root.put(
        "reflectionNotes",
        JSONArray().apply {
          reflectionNotes.forEach { r ->
            put(
              JSONObject().apply {
                if (r.subjectId != null) put("subjectId", r.subjectId)
                put("title", r.title)
                put("body", r.body)
                put("keyTakeaway", r.keyTakeaway)
                put("createdAt", r.createdAt)
                put("updatedAt", r.updatedAt)
              }
            )
          }
        },
      )

      root.toString(2)
    }

  suspend fun exportBundleToZipStream(
    context: Context,
    outputStream: java.io.OutputStream,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
  ) =
    withContext(Dispatchers.IO) {
      CurriculumProgressStore.load(context.applicationContext)
      val curriculumJson = CurriculumProgressStore.exportJson()
      val jsonBytes =
        exportBackupToJson(
          database = database,
          preferencesRepository = preferencesRepository,
          curriculumProgressJson = curriculumJson,
        ).toByteArray(Charsets.UTF_8)
      val checksums = JSONObject()
      checksums.put(ENTRY_DATA_JSON, sha256Hex(jsonBytes))

      val subjectFiles = database.subjectFileDao().getAllFilesSnapshot()
      val handoutsDir = File(context.filesDir, "handouts")
      val filesToInclude =
        subjectFiles
          .map { File(it.filePath) }
          .filter { f ->
            f.exists() &&
              f.isFile &&
              runCatching { f.canonicalPath.startsWith(handoutsDir.canonicalPath) }.getOrDefault(false)
          }
          .distinctBy { it.name }

      ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
        zip.putNextEntry(ZipEntry(ENTRY_DATA_JSON))
        zip.write(jsonBytes)
        zip.closeEntry()

        filesToInclude.forEach { pdf ->
          val entryName = "$HANDOUTS_PREFIX${pdf.name}"
          checksums.put(entryName, sha256Hex(pdf))
          zip.putNextEntry(ZipEntry(entryName))
          FileInputStream(pdf).use { input -> input.copyTo(zip) }
          zip.closeEntry()
        }

        val manifest =
          JSONObject().apply {
            put("formatVersion", BACKUP_FORMAT_VERSION)
            put("appVersion", "5.0")
            put("createdAt", System.currentTimeMillis())
            put("fileCount", filesToInclude.size)
            put("checksums", checksums)
          }
        zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
        zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
        zip.closeEntry()
      }
    }

  suspend fun exportToUri(
    context: Context,
    uri: Uri,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
  ) =
    withContext(Dispatchers.IO) {
      val wantsJson = uri.toString().endsWith(".json", ignoreCase = true)
      context.contentResolver.openOutputStream(uri)?.use { stream ->
        if (wantsJson) {
          CurriculumProgressStore.load(context.applicationContext)
          val json =
            exportBackupToJson(
              database = database,
              preferencesRepository = preferencesRepository,
              curriculumProgressJson = CurriculumProgressStore.exportJson(),
            )
          stream.write(json.toByteArray(Charsets.UTF_8))
        } else {
          exportBundleToZipStream(context, stream, database, preferencesRepository)
        }
      } ?: error("تعذر فتح الملف المحدد لحفظ النسخة الاحتياطية")
    }

  suspend fun restoreFromJson(
    json: String,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
    handoutsBaseDir: File? = null,
    restoredHandoutFiles: Map<String, File> = emptyMap(),
    onRestoreCurriculumProgress: (suspend (String) -> Unit)? = null,
  ): RestoreSummary =
    withContext(Dispatchers.IO) {
      val root = JSONObject(json)
      require(root.has("subjects")) { "ملف النسخة الاحتياطية غير صالح" }
      val formatVersion =
        when {
          root.has("version") && !root.isNull("version") -> root.optInt("version", 1)
          root.has("formatVersion") && !root.isNull("formatVersion") -> root.optInt("formatVersion", 1)
          else -> 1
        }

      val subjectArr = root.getJSONArray("subjects")
      val subjectIdMap = HashMap<Long, Long>()
      val lessonIdMap = HashMap<Long, Long>()
      val fileIdMap = HashMap<Long, Long>()

      var restoredSubjects = 0
      var restoredLessons = 0
      var restoredFlashcards = 0
      var restoredErrors = 0
      var restoredFiles = 0

      database.withTransaction {
        database.subjectDao().deleteAllSubjects()
        database.tutorChatDao().deleteAllMessages()
        database.mockExamDraftDao().clearDraft()
        database.appNotificationDao().clearAll()
        database.memorizationDao().deleteAllItems()
        database.reflectionNoteDao().deleteAllNotes()

        for (i in 0 until subjectArr.length()) {
          val obj = subjectArr.getJSONObject(i)
          val oldId = obj.getLong("id")
          val newId =
            database.subjectDao().insertSubject(
              SubjectEntity(
                name = obj.getString("name"),
                colorIndex = obj.optInt("colorIndex", 0),
                iconKey = obj.optString("iconKey", "menu_book"),
                targetNote = obj.optString("targetNote", ""),
                examDateMillis = safeLongOrNull(obj, "examDateMillis"),
                currentGrade = safeDoubleOrNull(obj, "currentGrade"),
                maxGrade = obj.optDouble("maxGrade", 100.0),
                isExcludedFromTotal = obj.optBoolean("isExcludedFromTotal", false),
                isArchived = obj.optBoolean("isArchived", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          subjectIdMap[oldId] = newId
          restoredSubjects++
        }

        val lessonArr = root.optJSONArray("lessons")
        if (lessonArr != null) {
          for (i in 0 until lessonArr.length()) {
            val obj = lessonArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            val newLessonId =
              database.lessonDao().insertLesson(
                LessonEntity(
                  subjectId = newSubjectId,
                  title = obj.getString("title"),
                  notes = obj.optString("notes", ""),
                  resourceUrl = normalizeSafeHttpUrl(obj.optString("resourceUrl", "")),
                  pageRef = obj.optString("pageRef", ""),
                  status = LessonStatus.entries.firstOrNull { it.name == obj.optString("status") }
                    ?: LessonStatus.BACKLOG,
                  priority = LessonPriority.entries.firstOrNull { it.name == obj.optString("priority") }
                    ?: LessonPriority.MEDIUM,
                  difficulty =
                    LessonDifficulty.entries.firstOrNull { it.name == obj.optString("difficulty") }
                      ?: LessonDifficulty.MODERATE,
                  estimatedMinutes = obj.optInt("estimatedMinutes", 30),
                  isPinnedToday = obj.optBoolean("isPinnedToday", false),
                  needsReview = obj.optBoolean("needsReview", false),
                  hasWatched = obj.optBoolean("hasWatched", false),
                  hasSummarized = obj.optBoolean("hasSummarized", false),
                  hasPracticed = obj.optBoolean("hasPracticed", false),
                  isArchived = obj.optBoolean("isArchived", false),
                  completedAt = safeLongOrNull(obj, "completedAt"),
                  createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                )
              )
            safeLongOrNull(obj, "id")?.let { lessonIdMap[it] = newLessonId }
            restoredLessons++
          }
        }

        val classesArr = root.optJSONArray("weeklyClasses")
        if (classesArr != null) {
          for (i in 0 until classesArr.length()) {
            val obj = classesArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            database.weeklyClassDao().insertClass(
              WeeklyClassEntity(
                subjectId = newSubjectId,
                dayIndex = obj.optInt("dayIndex", 0),
                startHour = obj.optInt("startHour", 16),
                startMinute = obj.optInt("startMinute", 0),
                locationNote = obj.optString("locationNote", ""),
                lastCheckedDateKey = obj.optString("lastCheckedDateKey", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val flashArr = root.optJSONArray("flashcards")
        if (flashArr != null) {
          val cards = mutableListOf<FlashcardEntity>()
          for (i in 0 until flashArr.length()) {
            val obj = flashArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            cards.add(
              FlashcardEntity(
                subjectId = newSubjectId,
                question = obj.getString("question"),
                answer = obj.getString("answer"),
                needsPractice = obj.optBoolean("needsPractice", true),
                repetitions = obj.optInt("repetitions", 0),
                intervalDays = obj.optInt("intervalDays", 0),
                easeFactor = obj.optDouble("easeFactor", 2.5).toFloat(),
                nextReviewAtMillis = obj.optLong("nextReviewAtMillis", 0L),
                lastReviewedAtMillis = safeLongOrNull(obj, "lastReviewedAtMillis"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
          if (cards.isNotEmpty()) {
            database.flashcardDao().insertFlashcards(cards)
            restoredFlashcards = cards.size
          }
        }

        val errArr = root.optJSONArray("errorNotes")
        if (errArr != null) {
          val errors = mutableListOf<ErrorNoteEntity>()
          for (i in 0 until errArr.length()) {
            val obj = errArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            errors.add(
              ErrorNoteEntity(
                subjectId = newSubjectId,
                question = obj.getString("question"),
                wrongAnswer = obj.optString("wrongAnswer", ""),
                correctAnswer = obj.getString("correctAnswer"),
                explanation = obj.optString("explanation", ""),
                sourceTitle = obj.optString("sourceTitle", ""),
                isResolved = obj.optBoolean("isResolved", false),
                reviewCount = obj.optInt("reviewCount", 0),
                lastReviewedAtMillis = safeLongOrNull(obj, "lastReviewedAtMillis"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
          if (errors.isNotEmpty()) {
            database.errorNoteDao().insertErrorNotes(errors)
            restoredErrors = errors.size
          }
        }

        val attemptsArr = root.optJSONArray("examAttempts")
        if (attemptsArr != null) {
          for (i in 0 until attemptsArr.length()) {
            val obj = attemptsArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            database.examAttemptDao().insertAttempt(
              ExamAttemptEntity(
                subjectId = newSubjectId,
                examTitle = obj.getString("examTitle"),
                scorePercent = obj.optInt("scorePercent", 0),
                totalQuestions = obj.optInt("totalQuestions", 0),
                correctCount = obj.optInt("correctCount", 0),
                durationMinutes = obj.optInt("durationMinutes", 0),
                weakTopicsNote = obj.optString("weakTopicsNote", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val sessionsArr = root.optJSONArray("studySessions")
        if (sessionsArr != null) {
          for (i in 0 until sessionsArr.length()) {
            val obj = sessionsArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            val oldLessonId = safeLongOrNull(obj, "lessonId")
            val newLessonId = oldLessonId?.let { lessonIdMap[it] }
            database.studySessionDao().insertSession(
              StudySessionEntity(
                subjectId = newSubjectId,
                lessonId = newLessonId,
                lessonTitle = obj.optString("lessonTitle", ""),
                durationMinutes = obj.optInt("durationMinutes", 1),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val tutorArr = root.optJSONArray("tutorMessages")
        if (tutorArr != null) {
          for (i in 0 until tutorArr.length()) {
            val obj = tutorArr.getJSONObject(i)
            val oldSubjectId = safeLongOrNull(obj, "subjectId")
            val newSubjectId = oldSubjectId?.let { subjectIdMap[it] }
            database.tutorChatDao().insertMessage(
              TutorChatMessageEntity(
                subjectId = newSubjectId,
                role = obj.optString("role", "USER"),
                text = obj.optString("text", ""),
                attachmentTitle = obj.optString("attachmentTitle", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val filesArr = root.optJSONArray("subjectFiles")
        if (filesArr != null && handoutsBaseDir != null) {
          handoutsBaseDir.mkdirs()
          for (i in 0 until filesArr.length()) {
            val obj = filesArr.getJSONObject(i)
            val newSubjectId = subjectIdMap[obj.optLong("subjectId")] ?: continue
            val fileName = File(obj.optString("fileName", "")).name
            if (fileName.isBlank()) continue
            val restoredFile = restoredHandoutFiles[fileName]
            val targetFile = File(handoutsBaseDir, fileName)
            if (restoredFile != null && restoredFile.exists()) {
              restoredFile.copyTo(targetFile, overwrite = true)
            }
            if (targetFile.exists()) {
              val newFileId =
                database.subjectFileDao().insertFile(
                  SubjectFileEntity(
                    subjectId = newSubjectId,
                    title = obj.optString("title", fileName),
                    filePath = targetFile.absolutePath,
                    pageCount = obj.optInt("pageCount", 1),
                    sizeBytes = targetFile.length(),
                    sourceType = obj.optString("sourceType", "PDF"),
                    lastSummary = obj.optString("lastSummary", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                  )
                )
              safeLongOrNull(obj, "id")?.let { fileIdMap[it] = newFileId }
              restoredFiles++
            }
          }
        }

        val bookmarksArr = root.optJSONArray("pdfBookmarks")
        if (bookmarksArr != null) {
          for (i in 0 until bookmarksArr.length()) {
            val obj = bookmarksArr.getJSONObject(i)
            val oldFileId = safeLongOrNull(obj, "fileId") ?: continue
            val newFileId = fileIdMap[oldFileId] ?: continue
            database.pdfBookmarkDao().upsertBookmark(
              PdfBookmarkEntity(
                fileId = newFileId,
                lastPage = obj.optInt("lastPage", 0),
                bookmarkedPagesCsv = obj.optString("bookmarkedPagesCsv", ""),
                pageNotesJson = obj.optString("pageNotesJson", "{}"),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
              )
            )
          }
        }

        root.optJSONObject("mockExamDraft")?.let { d ->
          val newSubjectId = subjectIdMap[d.optLong("subjectId")]
          if (newSubjectId != null) {
            database.mockExamDraftDao().saveDraft(
              MockExamDraftEntity(
                id = 1L,
                subjectId = newSubjectId,
                subjectName = d.optString("subjectName", ""),
                examTitle = d.optString("examTitle", ""),
                mode = d.optString("mode", "MCQ"),
                difficulty = d.optString("difficulty", "BALANCED"),
                totalSeconds = d.optInt("totalSeconds", 600),
                deadlineWallMillis = d.optLong("deadlineWallMillis", 0L),
                questionsJson = d.optString("questionsJson", "[]"),
                mcqSelectionsJson = d.optString("mcqSelectionsJson", "{}"),
                essayTextsJson = d.optString("essayTextsJson", "{}"),
                updatedAt = d.optLong("updatedAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val notificationsArr = root.optJSONArray("appNotifications")
        if (notificationsArr != null) {
          for (i in 0 until notificationsArr.length()) {
            val obj = notificationsArr.getJSONObject(i)
            database.appNotificationDao().insertNotification(
              AppNotificationEntity(
                type = obj.optString("type", "INFO"),
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                isRead = obj.optBoolean("isRead", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val memArr = root.optJSONArray("memorizationItems")
        if (memArr != null) {
          for (i in 0 until memArr.length()) {
            val obj = memArr.getJSONObject(i)
            val newSubjectId = safeLongOrNull(obj, "subjectId")?.let { subjectIdMap[it] }
            database.memorizationDao().insertItem(
              MemorizationItemEntity(
                subjectId = newSubjectId,
                title = obj.optString("title", ""),
                contentText = obj.optString("contentText", ""),
                category = obj.optString("category", "نص للحفظ"),
                completedSegments = obj.optInt("completedSegments", 0),
                totalSegments = obj.optInt("totalSegments", 3),
                reviewCount = obj.optInt("reviewCount", 0),
                isMastered = obj.optBoolean("isMastered", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val refArr = root.optJSONArray("reflectionNotes")
        if (refArr != null) {
          for (i in 0 until refArr.length()) {
            val obj = refArr.getJSONObject(i)
            val newSubjectId = safeLongOrNull(obj, "subjectId")?.let { subjectIdMap[it] }
            database.reflectionNoteDao().insertNote(
              ReflectionNoteEntity(
                subjectId = newSubjectId,
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                keyTakeaway = obj.optString("keyTakeaway", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
              )
            )
          }
        }
      }

      root.optJSONObject("preferences")?.let { p ->
        if (p.has("studentName") && !p.isNull("studentName")) {
          preferencesRepository.setStudentName(p.getString("studentName"))
        }
        if (p.has("dailyLessonGoal")) preferencesRepository.setDailyLessonGoal(p.getInt("dailyLessonGoal"))
        if (p.has("defaultFocusMinutes")) {
          preferencesRepository.setDefaultFocusMinutes(p.getInt("defaultFocusMinutes"))
        }
        if (p.has("autoPlanHoursPerDay")) {
          preferencesRepository.setAutoPlanHoursPerDay(p.getInt("autoPlanHoursPerDay"))
        }
        val country =
          EducationCountry.entries.firstOrNull { it.name == p.optString("country") }
            ?: EducationCountry.EGYPT
        val stage =
          StudyStage.entries.firstOrNull { it.name == p.optString("studyStage") }
            ?: StudyStage.BAC_2
        preferencesRepository.setCurriculumRegion(country, stage)
        BacTrack.entries.firstOrNull { it.name == p.optString("bacTrack") }?.let {
          preferencesRepository.setBacTrack(it)
        }
        AiTutorLevel.entries.firstOrNull { it.name == p.optString("aiTutorLevel") }?.let {
          preferencesRepository.setAiTutorLevel(it)
        }
        if (p.has("aiStyleHint") && !p.isNull("aiStyleHint")) {
          preferencesRepository.setAiStyleHint(p.getString("aiStyleHint"))
        }
        if (p.has("aiVoiceSpeed")) {
          preferencesRepository.setAiVoiceSpeed(p.optDouble("aiVoiceSpeed", 1.0).toFloat())
        }
        AppThemeStyle.entries.firstOrNull { it.name == p.optString("themeStyle") }?.let {
          preferencesRepository.setThemeStyle(it)
        }
        DarkModePreference.entries.firstOrNull { it.name == p.optString("darkMode") }?.let {
          preferencesRepository.setDarkMode(it)
        }
        if (p.has("dynamicColorEnabled")) {
          preferencesRepository.setDynamicColorEnabled(p.optBoolean("dynamicColorEnabled", false))
        }
        val density =
          UiDensityMode.entries.firstOrNull { it.name == p.optString("uiDensity") }
            ?: UiDensityMode.COMFORTABLE
        val fontScale = p.optDouble("fontScale", 1.0).toFloat()
        val reduceMotion = p.optBoolean("reduceMotion", false)
        preferencesRepository.setUiPreferences(density, fontScale, reduceMotion)

        AppLanguage.entries.firstOrNull { it.name == p.optString("appLanguage") }?.let {
          preferencesRepository.setAppLanguage(it)
        }
        if (p.has("soundEnabled")) {
          preferencesRepository.setAudioAndHaptics(
            soundEnabled = p.optBoolean("soundEnabled", true),
            uiSoundsEnabled = p.optBoolean("uiSoundsEnabled", true),
            ambientVolume = p.optDouble("ambientVolume", 0.7).toFloat(),
            hapticsEnabled = p.optBoolean("hapticsEnabled", true),
          )
        }
        if (p.has("vibrateOnTimerEnd")) {
          preferencesRepository.setVibrateOnTimerEnd(p.optBoolean("vibrateOnTimerEnd", true))
        }
        if (p.has("reminderEnabled")) {
          preferencesRepository.setReminderSettings(
            enabled = p.optBoolean("reminderEnabled", false),
            hour = p.optInt("reminderHour", 19),
            minute = p.optInt("reminderMinute", 0),
          )
        }
        if (p.has("quietHoursEnabled")) {
          preferencesRepository.setQuietHours(
            enabled = p.optBoolean("quietHoursEnabled", false),
            startHour = p.optInt("quietStartHour", 23),
            endHour = p.optInt("quietEndHour", 7),
          )
        }
        if (p.has("restWeekDaysCsv")) {
          preferencesRepository.setRestWeekDaysCsv(p.optString("restWeekDaysCsv", ""))
        }
        if (p.has("homeHiddenSectionsCsv")) {
          preferencesRepository.setHomeHiddenSectionsCsv(p.optString("homeHiddenSectionsCsv", ""))
        }
      }

      root.optJSONObject("curriculumProgress")?.let { cp ->
        onRestoreCurriculumProgress?.invoke(cp.toString())
      }

      root.optJSONObject("curriculumProgress")?.let { cp ->
        onRestoreCurriculumProgress?.invoke(cp.toString())
      }

      RestoreSummary(
        subjectsCount = restoredSubjects,
        lessonsCount = restoredLessons,
        flashcardsCount = restoredFlashcards,
        errorNotesCount = restoredErrors,
        filesCount = restoredFiles,
        formatVersion = formatVersion,
      )
    }

  suspend fun restoreBundleFromZipStream(
    context: Context,
    inputStream: java.io.InputStream,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
  ): RestoreSummary =
    withContext(Dispatchers.IO) {
      val stagingDir = File(context.cacheDir, "restore_stage_${System.currentTimeMillis()}")
      stagingDir.mkdirs()
      try {
        var jsonBytes: ByteArray? = null
        var manifestJson: JSONObject? = null
        val extractedFiles = mutableMapOf<String, File>()
        val extractedHashes = mutableMapOf<String, String>()
        var totalBytes = 0L

        ensureEnoughSpace(stagingDir, 16L * 1024L * 1024L)

        ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
          var entry = zip.nextEntry
          while (entry != null) {
            if (!entry.isDirectory) {
              when {
                entry.name == ENTRY_DATA_JSON -> {
                  val out = ByteArrayOutputStream()
                  val buf = ByteArray(16 * 1024)
                  var r = zip.read(buf)
                  var size = 0L
                  while (r > 0) {
                    size += r
                    totalBytes += r
                    require(size <= MAX_JSON_BYTES && totalBytes <= MAX_TOTAL_RESTORE_BYTES) {
                      "حجم ملف البيانات يتجاوز الحد المسموح"
                    }
                    out.write(buf, 0, r)
                    r = zip.read(buf)
                  }
                  jsonBytes = out.toByteArray()
                  extractedHashes[ENTRY_DATA_JSON] = sha256Hex(jsonBytes!!)
                }
                entry.name == ENTRY_MANIFEST -> {
                  val out = ByteArrayOutputStream()
                  val buf = ByteArray(8 * 1024)
                  var r = zip.read(buf)
                  var size = 0L
                  while (r > 0) {
                    size += r
                    require(size <= 256 * 1024L) { "ملف التحقق غير صالح" }
                    out.write(buf, 0, r)
                    r = zip.read(buf)
                  }
                  manifestJson = JSONObject(out.toString(Charsets.UTF_8.name()))
                }
                isSafeHandoutEntryName(entry.name) -> {
                  val fileName = entry.name.removePrefix(HANDOUTS_PREFIX)
                  val tempFile = File(stagingDir, fileName)
                  require(tempFile.canonicalPath.startsWith(stagingDir.canonicalPath)) {
                    "تم رفض مسار غير آمن داخل النسخة الاحتياطية"
                  }
                  val md = MessageDigest.getInstance("SHA-256")
                  var size = 0L
                  FileOutputStream(tempFile).use { fos ->
                    val buf = ByteArray(16 * 1024)
                    var r = zip.read(buf)
                    while (r > 0) {
                      size += r
                      totalBytes += r
                      require(size <= MAX_SINGLE_FILE_BYTES && totalBytes <= MAX_TOTAL_RESTORE_BYTES) {
                        "حجم الملفات داخل النسخة يتجاوز الحد المسموح"
                      }
                      md.update(buf, 0, r)
                      fos.write(buf, 0, r)
                      r = zip.read(buf)
                    }
                  }
                  extractedFiles[fileName] = tempFile
                  extractedHashes[entry.name] = md.digest().joinToString("") { "%02x".format(it) }
                }
              }
            }
            zip.closeEntry()
            entry = zip.nextEntry
          }
        }

        val dataBytes = jsonBytes ?: error("النسخة الاحتياطية لا تحتوي على بيانات backup.json")
        manifestJson?.optJSONObject("checksums")?.let { checksums ->
          val keys = checksums.keys()
          while (keys.hasNext()) {
            val key = keys.next()
            val expected = checksums.optString(key, "")
            val actual = extractedHashes[key]
            if (expected.isNotBlank() && actual != null && !expected.equals(actual, ignoreCase = true)) {
              error("تعذر التحقق من سلامة الملف ($key) — قد يكون الملف تالفاً")
            }
          }
        }

        val handoutsDir = File(context.filesDir, "handouts")
        ensureEnoughSpace(handoutsDir, totalBytes)

        restoreFromJson(
          json = dataBytes.toString(Charsets.UTF_8),
          database = database,
          preferencesRepository = preferencesRepository,
          handoutsBaseDir = handoutsDir,
          restoredHandoutFiles = extractedFiles,
          onRestoreCurriculumProgress = { cpJson ->
            runCatching { CurriculumProgressStore.importJson(context.applicationContext, cpJson) }
          },
        )
      } finally {
        runCatching { stagingDir.deleteRecursively() }
      }
    }

  suspend fun restoreFromUri(
    context: Context,
    uri: Uri,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
  ): RestoreSummary =
    withContext(Dispatchers.IO) {
      val header = ByteArray(4)
      val headerLen =
        context.contentResolver.openInputStream(uri)?.use { it.read(header) }
          ?: error("تعذر قراءة ملف النسخة الاحتياطية")
      val isZip = headerLen >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()

      if (isZip) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          restoreBundleFromZipStream(context, stream, database, preferencesRepository)
        } ?: error("تعذر فتح ملف النسخة الاحتياطية المضغوط")
      } else {
        val json =
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("تعذر قراءة ملف النسخة الاحتياطية")
        restoreFromJson(
          json = json,
          database = database,
          preferencesRepository = preferencesRepository,
          onRestoreCurriculumProgress = { cpJson ->
            runCatching { CurriculumProgressStore.importJson(context.applicationContext, cpJson) }
          },
        )
      }
    }
}
