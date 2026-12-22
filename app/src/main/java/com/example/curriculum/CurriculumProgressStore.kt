package com.example.curriculum

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object CurriculumProgressStore {
  private const val DIR_NAME = "curriculum"
  private const val FILE_NAME = "student_progress.json"

  private val _progress = MutableStateFlow(StudentCurriculumProgress())
  val progress: StateFlow<StudentCurriculumProgress> = _progress.asStateFlow()

  @Volatile private var loaded = false

  private fun progressFile(context: Context): File {
    val dir = File(context.applicationContext.filesDir, DIR_NAME)
    if (!dir.exists()) dir.mkdirs()
    return File(dir, FILE_NAME)
  }

  suspend fun load(context: Context): StudentCurriculumProgress =
    withContext(Dispatchers.IO) {
      if (loaded) return@withContext _progress.value
      val file = progressFile(context)
      val parsed =
        if (file.exists()) {
          runCatching { decode(file.readText(Charsets.UTF_8)) }.getOrDefault(StudentCurriculumProgress())
        } else {
          StudentCurriculumProgress()
        }
      loaded = true
      _progress.value = parsed
      parsed
    }

  suspend fun selectTrackAndSpecialization(
    context: Context,
    track: BacTrackId,
    specializationSubjectId: String,
  ) {
    updateAndPersist(context) { cur ->
      cur.copy(
        selectedTrack = track,
        selectedSpecializationSubjectId = specializationSubjectId,
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun markExplanationRead(context: Context, lessonId: String, read: Boolean = true) {
    updateLesson(context, lessonId) { it.copy(explanationRead = read) }
  }

  suspend fun markVideoWatched(context: Context, lessonId: String, watched: Boolean = true) {
    updateLesson(context, lessonId) { it.copy(videoWatched = watched) }
  }

  suspend fun markExercisesDone(context: Context, lessonId: String, done: Boolean = true) {
    updateLesson(context, lessonId) { it.copy(exercisesDone = done) }
  }

  suspend fun recordQuizResult(
    context: Context,
    lessonId: String,
    scorePercent: Int,
    wrongIds: Set<String>,
    correctIds: Set<String>,
  ) {
    updateAndPersist(context) { cur ->
      val prev = cur.lessons[lessonId] ?: LessonProgressRecord(lessonId = lessonId)
      val updatedLesson =
        prev.copy(
          exercisesDone = true,
          quizCompleted = true,
          bestQuizScorePercent = maxOf(prev.bestQuizScorePercent, scorePercent.coerceIn(0, 100)),
          attemptsCount = prev.attemptsCount + 1,
          lastUpdatedMillis = System.currentTimeMillis(),
        )
      val nextWeak = (cur.weakQuestionIds - correctIds) + wrongIds
      cur.copy(
        lessons = cur.lessons + (lessonId to updatedLesson),
        weakQuestionIds = nextWeak,
        lastOpenedLessonId = lessonId,
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun recordAggregateQuizResult(
    context: Context,
    wrongIds: Set<String>,
    correctIds: Set<String>,
  ) {
    updateAndPersist(context) { cur ->
      val nextWeak = (cur.weakQuestionIds - correctIds) + wrongIds
      cur.copy(
        weakQuestionIds = nextWeak,
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun toggleBookmarkLesson(context: Context, lessonId: String) {
    updateAndPersist(context) { cur ->
      val next =
        if (lessonId in cur.bookmarkedLessonIds) cur.bookmarkedLessonIds - lessonId
        else cur.bookmarkedLessonIds + lessonId
      cur.copy(
        bookmarkedLessonIds = next,
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setReadingFontScale(context: Context, scale: Float) {
    val clamped = scale.coerceIn(0.85f, 1.35f)
    updateAndPersist(context) { cur ->
      cur.copy(readingFontScale = clamped)
    }
  }

  suspend fun setNightReadingMode(context: Context, enabled: Boolean) {
    updateAndPersist(context) { cur ->
      cur.copy(nightReadingMode = enabled)
    }
  }

  suspend fun savePdfBookmark(
    context: Context,
    assetId: String,
    lastPage: Int,
    bookmarkedPages: Set<Int>,
    pageNotes: Map<Int, String>,
  ) {
    if (assetId.isBlank()) return
    updateAndPersist(context) { cur ->
      val bookmark =
        CurriculumPdfBookmark(
          assetId = assetId,
          lastPage = lastPage.coerceAtLeast(0),
          bookmarkedPages = bookmarkedPages.filter { it >= 0 }.toSet(),
          pageNotes = pageNotes.filter { it.key >= 0 && it.value.isNotBlank() },
          updatedAtMillis = System.currentTimeMillis(),
        )
      cur.copy(
        pdfBookmarks = cur.pdfBookmarks + (assetId to bookmark),
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun saveLessonScrollPosition(context: Context, lessonId: String, itemIndex: Int) {
    if (lessonId.isBlank() || itemIndex < 0) return
    updateAndPersist(context) { cur ->
      cur.copy(lessonScrollPositions = cur.lessonScrollPositions + (lessonId to itemIndex))
    }
  }

  suspend fun savePersonalNote(context: Context, lessonId: String, note: String) {
    if (lessonId.isBlank()) return
    val trimmed = note.trim()
    updateAndPersist(context) { cur ->
      val next =
        if (trimmed.isEmpty()) cur.personalNotes - lessonId
        else cur.personalNotes + (lessonId to trimmed)
      cur.copy(personalNotes = next, lastSyncedMillis = System.currentTimeMillis())
    }
  }

  suspend fun saveVideoPosition(context: Context, videoKey: String, seconds: Int) {
    if (videoKey.isBlank() || seconds < 0) return
    updateAndPersist(context) { cur ->
      cur.copy(
        videoPositionsSeconds = cur.videoPositionsSeconds + (videoKey to seconds),
      )
    }
  }

  suspend fun recordLastOpenedLesson(context: Context, lessonId: String) {
    updateAndPersist(context) { cur ->
      cur.copy(lastOpenedLessonId = lessonId)
    }
  }

  fun exportJson(): String = encode(_progress.value)

  suspend fun importJson(context: Context, rawJson: String) {
    val parsed = decode(rawJson)
    _progress.value = parsed
    loaded = true
    withContext(Dispatchers.IO) {
      runCatching {
        val target = progressFile(context)
        val tmp = File(target.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(encode(parsed), Charsets.UTF_8)
        tmp.renameTo(target)
      }
    }
  }

  suspend fun clearAll(context: Context) {
    _progress.value = StudentCurriculumProgress()
    loaded = true
    withContext(Dispatchers.IO) {
      runCatching { File(context.applicationContext.filesDir, DIR_NAME).deleteRecursively() }
    }
  }

  private suspend fun updateLesson(
    context: Context,
    lessonId: String,
    transform: (LessonProgressRecord) -> LessonProgressRecord,
  ) {
    updateAndPersist(context) { cur ->
      val prev = cur.lessons[lessonId] ?: LessonProgressRecord(lessonId = lessonId)
      val next = transform(prev).copy(lastUpdatedMillis = System.currentTimeMillis())
      cur.copy(
        lessons = cur.lessons + (lessonId to next),
        lastOpenedLessonId = lessonId,
        lastSyncedMillis = System.currentTimeMillis(),
      )
    }
  }

  private suspend fun updateAndPersist(
    context: Context,
    transform: (StudentCurriculumProgress) -> StudentCurriculumProgress,
  ) {
    val updated = transform(_progress.value)
    _progress.value = updated
    withContext(Dispatchers.IO) {
      runCatching {
        val target = progressFile(context)
        val tmp = File(target.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(encode(updated), Charsets.UTF_8)
        tmp.renameTo(target)
      }
    }
  }

  internal fun encode(state: StudentCurriculumProgress): String {
    val root = JSONObject()
    root.put("selectedTrack", state.selectedTrack.key)
    root.put("selectedSpecializationSubjectId", state.selectedSpecializationSubjectId)
    root.put("lastOpenedLessonId", state.lastOpenedLessonId ?: JSONObject.NULL)
    root.put("lastSyncedMillis", state.lastSyncedMillis)

    val lessonsObj = JSONObject()
    state.lessons.forEach { (id, rec) ->
      lessonsObj.put(
        id,
        JSONObject()
          .put("videoWatched", rec.videoWatched)
          .put("explanationRead", rec.explanationRead)
          .put("exercisesDone", rec.exercisesDone)
          .put("quizCompleted", rec.quizCompleted)
          .put("bestQuizScorePercent", rec.bestQuizScorePercent)
          .put("attemptsCount", rec.attemptsCount)
          .put("lastUpdatedMillis", rec.lastUpdatedMillis),
      )
    }
    root.put("lessons", lessonsObj)

    val positionsObj = JSONObject()
    state.videoPositionsSeconds.forEach { (k, v) -> positionsObj.put(k, v) }
    root.put("videoPositionsSeconds", positionsObj)

    val scrollObj = JSONObject()
    state.lessonScrollPositions.forEach { (k, v) -> scrollObj.put(k, v) }
    root.put("lessonScrollPositions", scrollObj)

    val pdfBookmarksObj = JSONObject()
    state.pdfBookmarks.forEach { (assetId, bm) ->
      val pagesArr = JSONArray()
      bm.bookmarkedPages.sorted().forEach { pagesArr.put(it) }
      val notesObj = JSONObject()
      bm.pageNotes.forEach { (p, note) -> notesObj.put(p.toString(), note) }
      pdfBookmarksObj.put(
        assetId,
        JSONObject()
          .put("lastPage", bm.lastPage)
          .put("bookmarkedPages", pagesArr)
          .put("pageNotes", notesObj)
          .put("updatedAtMillis", bm.updatedAtMillis),
      )
    }
    root.put("pdfBookmarks", pdfBookmarksObj)

    val weakArr = JSONArray()
    state.weakQuestionIds.forEach { weakArr.put(it) }
    root.put("weakQuestionIds", weakArr)

    val bookmarkArr = JSONArray()
    state.bookmarkedLessonIds.forEach { bookmarkArr.put(it) }
    root.put("bookmarkedLessonIds", bookmarkArr)

    val notesMapObj = JSONObject()
    state.personalNotes.forEach { (k, v) -> if (v.isNotBlank()) notesMapObj.put(k, v) }
    root.put("personalNotes", notesMapObj)

    root.put("readingFontScale", state.readingFontScale.toDouble())
    root.put("nightReadingMode", state.nightReadingMode)

    return root.toString()
  }

  internal fun decode(raw: String): StudentCurriculumProgress {
    val root = JSONObject(raw)
    val track = BacTrackId.fromKey(root.optString("selectedTrack"))
    val specId = root.optString("selectedSpecializationSubjectId").ifBlank { "programming_ai" }
    val lastOpened = if (root.isNull("lastOpenedLessonId")) null else root.optString("lastOpenedLessonId").takeIf { it.isNotBlank() }
    val lastSynced = root.optLong("lastSyncedMillis", 0L)

    val lessons = mutableMapOf<String, LessonProgressRecord>()
    val lessonsObj = root.optJSONObject("lessons")
    if (lessonsObj != null) {
      val keys = lessonsObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val item = lessonsObj.optJSONObject(k) ?: continue
        lessons[k] =
          LessonProgressRecord(
            lessonId = k,
            videoWatched = item.optBoolean("videoWatched", false),
            explanationRead = item.optBoolean("explanationRead", false),
            exercisesDone = item.optBoolean("exercisesDone", false),
            quizCompleted = item.optBoolean("quizCompleted", false),
            bestQuizScorePercent = item.optInt("bestQuizScorePercent", 0),
            attemptsCount = item.optInt("attemptsCount", 0),
            lastUpdatedMillis = item.optLong("lastUpdatedMillis", 0L),
          )
      }
    }

    val positions = mutableMapOf<String, Int>()
    val posObj = root.optJSONObject("videoPositionsSeconds")
    if (posObj != null) {
      val keys = posObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        positions[k] = posObj.optInt(k, 0).coerceAtLeast(0)
      }
    }

    val scrollPositions = mutableMapOf<String, Int>()
    val scrollObj = root.optJSONObject("lessonScrollPositions")
    if (scrollObj != null) {
      val keys = scrollObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        scrollPositions[k] = scrollObj.optInt(k, 0).coerceAtLeast(0)
      }
    }

    val pdfBookmarks = mutableMapOf<String, CurriculumPdfBookmark>()
    val pdfBmObj = root.optJSONObject("pdfBookmarks")
    if (pdfBmObj != null) {
      val keys = pdfBmObj.keys()
      while (keys.hasNext()) {
        val assetId = keys.next()
        val item = pdfBmObj.optJSONObject(assetId) ?: continue
        val pages = mutableSetOf<Int>()
        val pagesArr = item.optJSONArray("bookmarkedPages")
        if (pagesArr != null) {
          for (i in 0 until pagesArr.length()) {
            val p = pagesArr.optInt(i, -1)
            if (p >= 0) pages.add(p)
          }
        }
        val notes = mutableMapOf<Int, String>()
        val notesObj = item.optJSONObject("pageNotes")
        if (notesObj != null) {
          val nKeys = notesObj.keys()
          while (nKeys.hasNext()) {
            val nk = nKeys.next()
            val page = nk.toIntOrNull() ?: continue
            val text = notesObj.optString(nk, "").trim()
            if (page >= 0 && text.isNotEmpty()) notes[page] = text
          }
        }
        pdfBookmarks[assetId] =
          CurriculumPdfBookmark(
            assetId = assetId,
            lastPage = item.optInt("lastPage", 0).coerceAtLeast(0),
            bookmarkedPages = pages,
            pageNotes = notes,
            updatedAtMillis = item.optLong("updatedAtMillis", 0L),
          )
      }
    }

    val weak = mutableSetOf<String>()
    val weakArr = root.optJSONArray("weakQuestionIds")
    if (weakArr != null) {
      for (i in 0 until weakArr.length()) {
        val v = weakArr.optString(i).trim()
        if (v.isNotEmpty()) weak.add(v)
      }
    }

    val bookmarks = mutableSetOf<String>()
    val bookmarkArr = root.optJSONArray("bookmarkedLessonIds")
    if (bookmarkArr != null) {
      for (i in 0 until bookmarkArr.length()) {
        val v = bookmarkArr.optString(i).trim()
        if (v.isNotEmpty()) bookmarks.add(v)
      }
    }

    val personalNotes = mutableMapOf<String, String>()
    val pNotesObj = root.optJSONObject("personalNotes")
    if (pNotesObj != null) {
      val keys = pNotesObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = pNotesObj.optString(k, "").trim()
        if (v.isNotEmpty()) personalNotes[k] = v
      }
    }

    val fontScale = root.optDouble("readingFontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f)
    val nightMode = root.optBoolean("nightReadingMode", false)

    return StudentCurriculumProgress(
      selectedTrack = track,
      selectedSpecializationSubjectId = specId,
      lessons = lessons,
      videoPositionsSeconds = positions,
      weakQuestionIds = weak,
      bookmarkedLessonIds = bookmarks,
      readingFontScale = fontScale,
      nightReadingMode = nightMode,
      lessonScrollPositions = scrollPositions,
      pdfBookmarks = pdfBookmarks,
      personalNotes = personalNotes,
      lastOpenedLessonId = lastOpened,
      lastSyncedMillis = lastSynced,
    )
  }
}
