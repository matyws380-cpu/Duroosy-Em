package com.example.data

import android.content.Context
import androidx.room.withTransaction
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

import com.example.curriculum.CurriculumProgressStore
import com.example.curriculum.CurriculumRepository

data class AppStorageUsage(
  val handoutsBytes: Long,
  val exportsCacheBytes: Long,
  val databaseBytes: Long,
  val officialBooksBytes: Long = 0L,
) {
  val totalBytes: Long
    get() = handoutsBytes + exportsCacheBytes + databaseBytes + officialBooksBytes
}

class StudyRepository(
  private val subjectDao: SubjectDao,
  private val lessonDao: LessonDao,
  private val weeklyClassDao: WeeklyClassDao,
  private val flashcardDao: FlashcardDao,
  private val subjectFileDao: SubjectFileDao,
  private val errorNoteDao: ErrorNoteDao,
  private val examAttemptDao: ExamAttemptDao? = null,
  private val studySessionDao: StudySessionDao? = null,
  private val tutorChatDao: TutorChatDao? = null,
  private val pdfBookmarkDao: PdfBookmarkDao? = null,
  private val mockExamDraftDao: MockExamDraftDao? = null,
  private val appNotificationDao: AppNotificationDao? = null,
  private val memorizationDao: MemorizationDao? = null,
  private val reflectionNoteDao: ReflectionNoteDao? = null,
) {
  val subjectsWithLessons: Flow<List<SubjectWithLessons>> = subjectDao.observeSubjectsWithLessons()

  val allLessonsWithSubjects: Flow<List<LessonWithSubject>> =
    subjectsWithLessons.map { subjectGroups ->
      subjectGroups
        .filter { !it.subject.isArchived }
        .flatMap { group ->
          group.lessons
            .filter { !it.isArchived }
            .map { lesson -> LessonWithSubject(lesson = lesson, subject = group.subject) }
        }
    }

  val weeklyClassesWithSubjects: Flow<List<WeeklyClassWithSubject>> =
    combine(weeklyClassDao.observeAllClasses(), subjectsWithLessons) { classes, subjectGroups ->
      val subjectById = subjectGroups.associateBy { it.subject.id }
      classes.mapNotNull { weeklyClass ->
        subjectById[weeklyClass.subjectId]?.let { group ->
          WeeklyClassWithSubject(weeklyClass = weeklyClass, subject = group.subject)
        }
      }
    }

  val allFlashcards: Flow<List<FlashcardEntity>> = flashcardDao.observeAllFlashcards()

  val allFiles: Flow<List<SubjectFileEntity>> = subjectFileDao.observeAllFiles()

  val allErrorNotes: Flow<List<ErrorNoteEntity>> = errorNoteDao.observeAllErrorNotes()

  val allExamAttempts: Flow<List<ExamAttemptEntity>> =
    examAttemptDao?.observeAllAttempts() ?: flowOf(emptyList())

  val allStudySessions: Flow<List<StudySessionEntity>> =
    studySessionDao?.observeAllSessions() ?: flowOf(emptyList())

  val tutorMessages: Flow<List<TutorChatMessageEntity>> =
    tutorChatDao?.observeAllMessages() ?: flowOf(emptyList())

  val mockExamDraft: Flow<MockExamDraftEntity?> =
    mockExamDraftDao?.observeDraft() ?: flowOf(null)

  val appNotifications: Flow<List<AppNotificationEntity>> =
    appNotificationDao?.observeNotifications() ?: flowOf(emptyList())

  val memorizationItems: Flow<List<MemorizationItemEntity>> =
    memorizationDao?.observeAllItems() ?: flowOf(emptyList())

  val reflectionNotes: Flow<List<ReflectionNoteEntity>> =
    reflectionNoteDao?.observeAllNotes() ?: flowOf(emptyList())

  fun observePdfBookmark(fileId: Long): Flow<PdfBookmarkEntity?> =
    pdfBookmarkDao?.observeByFileId(fileId) ?: flowOf(null)

  suspend fun addSubject(
    name: String,
    colorIndex: Int,
    iconKey: String,
    targetNote: String,
    examDateMillis: Long? = null,
    isExcludedFromTotal: Boolean = false,
  ): Long? {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return null
    if (subjectDao.countByName(trimmed) > 0) return null
    return subjectDao.insertSubject(
      SubjectEntity(
        name = trimmed,
        colorIndex = colorIndex,
        iconKey = iconKey,
        targetNote = targetNote.trim(),
        examDateMillis = examDateMillis,
        isExcludedFromTotal = isExcludedFromTotal,
      )
    )
  }

  suspend fun updateSubject(subject: SubjectEntity) {
    subjectDao.updateSubject(
      subject.copy(name = subject.name.trim(), targetNote = subject.targetNote.trim())
    )
  }

  suspend fun setSubjectArchived(subjectId: Long, archived: Boolean) {
    subjectDao.updateArchived(subjectId, archived)
  }

  suspend fun updateSubjectGrade(
    subject: SubjectEntity,
    currentGrade: Double?,
    maxGrade: Double,
    isExcludedFromTotal: Boolean,
  ) {
    subjectDao.updateSubject(
      subject.copy(
        currentGrade = currentGrade?.coerceIn(0.0, maxGrade.coerceAtLeast(1.0)),
        maxGrade = maxGrade.coerceAtLeast(1.0),
        isExcludedFromTotal = isExcludedFromTotal,
      )
    )
  }

  suspend fun deleteSubject(subject: SubjectEntity) {
    // Delete associated PDF files on disk before CASCADE removes DB references
    val files = runCatching { subjectFileDao.getBySubjectSnapshot(subject.id) }.getOrDefault(emptyList())
    files.forEach { fileEntity ->
      runCatching { File(fileEntity.filePath).delete() }
    }
    subjectDao.deleteSubject(subject)
  }

  suspend fun addLesson(
    subjectId: Long,
    title: String,
    notes: String,
    resourceUrl: String,
    pageRef: String,
    status: LessonStatus,
    priority: LessonPriority,
    difficulty: LessonDifficulty,
    estimatedMinutes: Int,
    isPinnedToday: Boolean = false,
  ): Long? {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) return null
    val completedAt = if (status == LessonStatus.DONE) System.currentTimeMillis() else null
    return lessonDao.insertLesson(
      LessonEntity(
        subjectId = subjectId,
        title = trimmedTitle,
        notes = notes.trim(),
        resourceUrl = normalizeSafeHttpUrl(resourceUrl),
        pageRef = pageRef.trim(),
        status = status,
        priority = priority,
        difficulty = difficulty,
        estimatedMinutes = estimatedMinutes.coerceIn(5, 300),
        isPinnedToday = isPinnedToday && status != LessonStatus.DONE,
        completedAt = completedAt,
      )
    )
  }

  suspend fun duplicateLesson(lesson: LessonEntity): Long? {
    return lessonDao.insertLesson(
      lesson.copy(
        id = 0,
        title = "${lesson.title} (نسخة)",
        status = LessonStatus.BACKLOG,
        isPinnedToday = false,
        completedAt = null,
        hasWatched = false,
        hasSummarized = false,
        hasPracticed = false,
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun moveLessonToSubject(lessonId: Long, newSubjectId: Long) {
    lessonDao.moveLessonToSubject(lessonId, newSubjectId)
  }

  suspend fun setLessonArchived(lessonId: Long, archived: Boolean) {
    lessonDao.updateArchived(lessonId, archived)
  }

  suspend fun addLessonsBatch(
    subjectId: Long,
    titles: List<String>,
    status: LessonStatus,
    priority: LessonPriority,
    estimatedMinutes: Int,
  ): Int {
    val now = System.currentTimeMillis()
    val completedAt = if (status == LessonStatus.DONE) now else null
    val entities =
      titles
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapIndexed { index, title ->
          LessonEntity(
            subjectId = subjectId,
            title = title,
            status = status,
            priority = priority,
            difficulty = LessonDifficulty.MODERATE,
            estimatedMinutes = estimatedMinutes.coerceIn(5, 300),
            completedAt = completedAt,
            createdAt = now + index,
          )
        }
    if (entities.isEmpty()) return 0
    lessonDao.insertLessons(entities)
    return entities.size
  }

  suspend fun updateLesson(lesson: LessonEntity) {
    val resolvedCompletedAt =
      if (lesson.status == LessonStatus.DONE) {
        lesson.completedAt ?: System.currentTimeMillis()
      } else {
        null
      }
    lessonDao.updateLesson(
      lesson.copy(
        title = lesson.title.trim(),
        notes = lesson.notes.trim(),
        resourceUrl = normalizeSafeHttpUrl(lesson.resourceUrl),
        pageRef = lesson.pageRef.trim(),
        isPinnedToday = if (lesson.status == LessonStatus.DONE) false else lesson.isPinnedToday,
        completedAt = resolvedCompletedAt,
      )
    )
  }

  suspend fun setLessonStatus(lessonId: Long, status: LessonStatus) {
    val completedAt = if (status == LessonStatus.DONE) System.currentTimeMillis() else null
    lessonDao.updateLessonStatus(lessonId = lessonId, status = status, completedAt = completedAt)
  }

  suspend fun setPinnedToday(lessonId: Long, pinned: Boolean) {
    lessonDao.updatePinnedToday(lessonId, pinned)
  }

  suspend fun setNeedsReview(lessonId: Long, needsReview: Boolean) {
    lessonDao.updateNeedsReview(lessonId, needsReview)
  }

  suspend fun toggleChecklistStep(lesson: LessonEntity, step: ChecklistStep) {
    val updated =
      when (step) {
        ChecklistStep.WATCHED -> lesson.copy(hasWatched = !lesson.hasWatched)
        ChecklistStep.SUMMARIZED -> lesson.copy(hasSummarized = !lesson.hasSummarized)
        ChecklistStep.PRACTICED -> lesson.copy(hasPracticed = !lesson.hasPracticed)
      }
    val autoStatus =
      if (updated.hasWatched && updated.hasSummarized && updated.hasPracticed) {
        LessonStatus.DONE
      } else if (updated.checklistCompletedCount > 0 && updated.status == LessonStatus.BACKLOG) {
        LessonStatus.IN_PROGRESS
      } else {
        updated.status
      }
    updateLesson(updated.copy(status = autoStatus))
  }

  suspend fun deleteLesson(lesson: LessonEntity) {
    lessonDao.deleteLesson(lesson)
  }

  suspend fun addWeeklyClass(
    subjectId: Long,
    dayIndex: Int,
    startHour: Int,
    startMinute: Int,
    locationNote: String,
  ): Long {
    return weeklyClassDao.insertClass(
      WeeklyClassEntity(
        subjectId = subjectId,
        dayIndex = dayIndex.coerceIn(0, 6),
        startHour = startHour.coerceIn(0, 23),
        startMinute = startMinute.coerceIn(0, 59),
        locationNote = locationNote.trim(),
      )
    )
  }

  suspend fun deleteWeeklyClass(weeklyClass: WeeklyClassEntity) {
    weeklyClassDao.deleteClass(weeklyClass)
  }

  suspend fun markWeeklyClassChecked(classId: Long, dateKey: String) {
    weeklyClassDao.updateCheckedDateKey(classId, dateKey)
  }

  suspend fun addFlashcard(subjectId: Long, question: String, answer: String): Long? {
    val q = question.trim()
    val a = answer.trim()
    if (q.isEmpty() || a.isEmpty()) return null
    return flashcardDao.insertFlashcard(
      FlashcardEntity(subjectId = subjectId, question = q, answer = a)
    )
  }

  suspend fun updateFlashcard(card: FlashcardEntity) {
    flashcardDao.updateFlashcard(card.copy(question = card.question.trim(), answer = card.answer.trim()))
  }

  suspend fun setFlashcardNeedsPractice(cardId: Long, needsPractice: Boolean) {
    flashcardDao.updateNeedsPractice(cardId, needsPractice)
  }

  suspend fun reviewFlashcardSm2(
    card: FlashcardEntity,
    rating: SpacedReviewRating,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val next =
      SpacedRepetitionEngine.scheduleNext(
        currentRepetitions = card.repetitions,
        currentIntervalDays = card.intervalDays,
        currentEaseFactor = card.easeFactor,
        rating = rating,
        nowMillis = nowMillis,
      )
    flashcardDao.updateFlashcard(
      card.copy(
        repetitions = next.repetitions,
        intervalDays = next.intervalDays,
        easeFactor = next.easeFactor,
        nextReviewAtMillis = next.nextReviewAtMillis,
        lastReviewedAtMillis = nowMillis,
        needsPractice = next.needsPractice,
      )
    )
  }

  suspend fun addFlashcardsBatch(subjectId: Long, pairs: List<Pair<String, String>>): Int {
    val now = System.currentTimeMillis()
    val cards =
      pairs
        .mapNotNull { (q, a) ->
          val tq = q.trim()
          val ta = a.trim()
          if (tq.isEmpty() || ta.isEmpty()) null else tq to ta
        }
        .mapIndexed { idx, (q, a) ->
          FlashcardEntity(
            subjectId = subjectId,
            question = q,
            answer = a,
            createdAt = now + idx,
          )
        }
    if (cards.isEmpty()) return 0
    flashcardDao.insertFlashcards(cards)
    return cards.size
  }

  suspend fun deleteFlashcard(card: FlashcardEntity) {
    flashcardDao.deleteFlashcard(card)
  }

  suspend fun addSubjectFile(
    subjectId: Long,
    title: String,
    filePath: String,
    pageCount: Int,
    sizeBytes: Long,
    sourceType: String,
  ): Long {
    return subjectFileDao.insertFile(
      SubjectFileEntity(
        subjectId = subjectId,
        title = title.trim(),
        filePath = filePath,
        pageCount = pageCount,
        sizeBytes = sizeBytes,
        sourceType = sourceType,
      )
    )
  }

  suspend fun saveFileSummary(fileId: Long, summary: String) {
    subjectFileDao.updateSummary(fileId, summary)
  }

  suspend fun deleteSubjectFile(file: SubjectFileEntity) {
    runCatching { File(file.filePath).delete() }
    subjectFileDao.deleteFile(file)
  }

  suspend fun addErrorNote(
    subjectId: Long,
    question: String,
    wrongAnswer: String,
    correctAnswer: String,
    explanation: String,
    sourceTitle: String,
  ): Long? {
    val q = question.trim()
    val c = correctAnswer.trim()
    if (q.isEmpty() || c.isEmpty()) return null
    return errorNoteDao.insertErrorNote(
      ErrorNoteEntity(
        subjectId = subjectId,
        question = q,
        wrongAnswer = wrongAnswer.trim(),
        correctAnswer = c,
        explanation = explanation.trim(),
        sourceTitle = sourceTitle.trim(),
      )
    )
  }

  suspend fun addErrorNotesBatch(notes: List<ErrorNoteEntity>): Int {
    if (notes.isEmpty()) return 0
    errorNoteDao.insertErrorNotes(notes)
    return notes.size
  }

  suspend fun setErrorNoteResolved(noteId: Long, resolved: Boolean) {
    errorNoteDao.updateResolved(noteId, resolved)
  }

  suspend fun markErrorNoteReviewed(note: ErrorNoteEntity, resolved: Boolean) {
    errorNoteDao.updateErrorNote(
      note.copy(
        isResolved = resolved,
        reviewCount = note.reviewCount + 1,
        lastReviewedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteErrorNote(note: ErrorNoteEntity) {
    errorNoteDao.deleteErrorNote(note)
  }

  suspend fun recordExamAttempt(attempt: ExamAttemptEntity): Long {
    return examAttemptDao?.insertAttempt(attempt) ?: 0L
  }

  suspend fun recordStudySession(session: StudySessionEntity): Long {
    if (session.durationMinutes <= 0) return 0L
    return studySessionDao?.insertSession(session) ?: 0L
  }

  suspend fun addTutorMessage(
    subjectId: Long?,
    role: String,
    text: String,
    attachmentTitle: String = "",
  ): Long {
    return tutorChatDao?.insertMessage(
      TutorChatMessageEntity(
        subjectId = subjectId,
        role = role,
        text = text,
        attachmentTitle = attachmentTitle,
      )
    ) ?: 0L
  }

  suspend fun clearTutorMessages(subjectId: Long?) {
    if (subjectId == null) {
      tutorChatDao?.deleteAllMessages()
    } else {
      tutorChatDao?.clearBySubject(subjectId)
    }
  }

  suspend fun getPdfBookmark(fileId: Long): PdfBookmarkEntity? =
    pdfBookmarkDao?.getByFileId(fileId)

  suspend fun savePdfBookmark(bookmark: PdfBookmarkEntity) {
    if (bookmark.fileId <= 0L) return
    pdfBookmarkDao?.upsertBookmark(bookmark.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun saveMockExamDraft(draft: MockExamDraftEntity) {
    mockExamDraftDao?.saveDraft(draft.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun clearMockExamDraft() {
    mockExamDraftDao?.clearDraft()
  }

  suspend fun getMockExamDraftSnapshot(): MockExamDraftEntity? =
    mockExamDraftDao?.getDraftSnapshot()

  suspend fun logNotification(type: String, title: String, body: String): Long =
    appNotificationDao?.insertNotification(
      AppNotificationEntity(type = type, title = title, body = body)
    ) ?: 0L

  suspend fun markAllNotificationsRead() {
    appNotificationDao?.markAllRead()
  }

  suspend fun clearNotifications() {
    appNotificationDao?.clearAll()
  }

  suspend fun addMemorizationItem(
    subjectId: Long?,
    title: String,
    contentText: String,
    category: String,
    totalSegments: Int,
  ): Long {
    val cleanTitle = title.trim()
    val cleanBody = contentText.trim()
    if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return 0L
    return memorizationDao?.insertItem(
      MemorizationItemEntity(
        subjectId = subjectId,
        title = cleanTitle,
        contentText = cleanBody,
        category = category.trim().ifEmpty { "نص للحفظ" },
        totalSegments = totalSegments.coerceIn(1, 30),
      )
    ) ?: 0L
  }

  suspend fun updateMemorizationItem(item: MemorizationItemEntity) {
    memorizationDao?.updateItem(item)
  }

  suspend fun deleteMemorizationItem(item: MemorizationItemEntity) {
    memorizationDao?.deleteItem(item)
  }

  suspend fun addReflectionNote(
    subjectId: Long?,
    title: String,
    body: String,
    keyTakeaway: String,
  ): Long {
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return 0L
    val now = System.currentTimeMillis()
    return reflectionNoteDao?.insertNote(
      ReflectionNoteEntity(
        subjectId = subjectId,
        title = cleanTitle,
        body = cleanBody,
        keyTakeaway = keyTakeaway.trim(),
        createdAt = now,
        updatedAt = now,
      )
    ) ?: 0L
  }

  suspend fun updateReflectionNote(note: ReflectionNoteEntity) {
    reflectionNoteDao?.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun deleteReflectionNote(note: ReflectionNoteEntity) {
    reflectionNoteDao?.deleteNote(note)
  }

  suspend fun calculateStorageUsage(context: Context): AppStorageUsage =
    withContext(Dispatchers.IO) {
      val handoutsDir = File(context.filesDir, "handouts")
      val officialBooksDir = File(context.filesDir, "official_books_pdf")
      val exportsDir = File(context.cacheDir, "exports")
      val dbFile = context.getDatabasePath("duroosy_study.db")
      AppStorageUsage(
        handoutsBytes = directoryBytes(handoutsDir),
        exportsCacheBytes = directoryBytes(exportsDir),
        databaseBytes = if (dbFile.exists()) dbFile.length() else 0L,
        officialBooksBytes = directoryBytes(officialBooksDir),
      )
    }

  suspend fun clearExportCache(context: Context): Int =
    withContext(Dispatchers.IO) {
      val exportsDir = File(context.cacheDir, "exports")
      if (!exportsDir.exists()) return@withContext 0
      var count = 0
      exportsDir.listFiles()?.forEach { f ->
        if (f.delete()) count++
      }
      count
    }

  suspend fun deleteAllUserData(
    context: Context,
    database: DuroosyDatabase,
    preferencesRepository: StudyPreferencesRepository,
  ) =
    withContext(Dispatchers.IO) {
      database.withTransaction {
        database.subjectDao().deleteAllSubjects()
        database.tutorChatDao().deleteAllMessages()
        database.pdfBookmarkDao().deleteAllBookmarks()
        database.mockExamDraftDao().clearDraft()
        database.appNotificationDao().clearAll()
        database.memorizationDao().deleteAllItems()
        database.reflectionNoteDao().deleteAllNotes()
      }
      preferencesRepository.clearAllPreferences()
      CurriculumProgressStore.clearAll(context.applicationContext)
      CurriculumRepository.resetCache()
      runCatching { File(context.filesDir, "handouts").deleteRecursively() }
      runCatching { File(context.filesDir, "official_books_pdf").deleteRecursively() }
      runCatching { File(context.filesDir, "curriculum").deleteRecursively() }
      runCatching { File(context.cacheDir, "exports").deleteRecursively() }
      runCatching { File(context.cacheDir, "updates").deleteRecursively() }
    }

  private fun directoryBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
  }
}

enum class ChecklistStep {
  WATCHED,
  SUMMARIZED,
  PRACTICED,
}

fun normalizeSafeHttpUrl(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return ""
  val lower = trimmed.lowercase()
  return when {
    lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
    lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("data:") -> ""
    trimmed.contains(".") -> "https://$trimmed"
    else -> ""
  }
}
