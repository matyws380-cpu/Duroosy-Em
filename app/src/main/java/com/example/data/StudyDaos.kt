package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
  @Transaction
  @Query("SELECT * FROM subjects ORDER BY createdAt ASC")
  fun observeSubjectsWithLessons(): Flow<List<SubjectWithLessons>>

  @Transaction
  @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
  fun observeSubjectWithLessons(subjectId: Long): Flow<SubjectWithLessons?>

  @Query("SELECT * FROM subjects ORDER BY createdAt ASC")
  suspend fun getAllSubjectsSnapshot(): List<SubjectEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubject(subject: SubjectEntity): Long

  @Update suspend fun updateSubject(subject: SubjectEntity)

  @Query("UPDATE subjects SET isArchived = :archived WHERE id = :subjectId")
  suspend fun updateArchived(subjectId: Long, archived: Boolean)

  @Delete suspend fun deleteSubject(subject: SubjectEntity)

  @Query("DELETE FROM subjects")
  suspend fun deleteAllSubjects()

  @Query("SELECT COUNT(*) FROM subjects WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
  suspend fun countByName(name: String): Int
}

@Dao
interface LessonDao {
  @Query("SELECT * FROM lessons ORDER BY createdAt DESC")
  fun observeAllLessons(): Flow<List<LessonEntity>>

  @Query("SELECT * FROM lessons ORDER BY createdAt ASC")
  suspend fun getAllLessonsSnapshot(): List<LessonEntity>

  @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
  suspend fun getLessonById(lessonId: Long): LessonEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLesson(lesson: LessonEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLessons(lessons: List<LessonEntity>): List<Long>

  @Update suspend fun updateLesson(lesson: LessonEntity)

  @Delete suspend fun deleteLesson(lesson: LessonEntity)

  @Query(
    "UPDATE lessons SET status = :status, completedAt = :completedAt, isPinnedToday = CASE WHEN :status = 'DONE' THEN 0 ELSE isPinnedToday END WHERE id = :lessonId"
  )
  suspend fun updateLessonStatus(lessonId: Long, status: LessonStatus, completedAt: Long?)

  @Query("UPDATE lessons SET isPinnedToday = :pinned WHERE id = :lessonId")
  suspend fun updatePinnedToday(lessonId: Long, pinned: Boolean)

  @Query("UPDATE lessons SET needsReview = :needsReview WHERE id = :lessonId")
  suspend fun updateNeedsReview(lessonId: Long, needsReview: Boolean)

  @Query("UPDATE lessons SET isArchived = :archived WHERE id = :lessonId")
  suspend fun updateArchived(lessonId: Long, archived: Boolean)

  @Query("UPDATE lessons SET subjectId = :newSubjectId WHERE id = :lessonId")
  suspend fun moveLessonToSubject(lessonId: Long, newSubjectId: Long)
}

@Dao
interface WeeklyClassDao {
  @Query("SELECT * FROM weekly_classes ORDER BY dayIndex ASC, startHour ASC, startMinute ASC")
  fun observeAllClasses(): Flow<List<WeeklyClassEntity>>

  @Query("SELECT * FROM weekly_classes ORDER BY dayIndex ASC, startHour ASC, startMinute ASC")
  suspend fun getAllClassesSnapshot(): List<WeeklyClassEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertClass(weeklyClass: WeeklyClassEntity): Long

  @Delete suspend fun deleteClass(weeklyClass: WeeklyClassEntity)

  @Query("UPDATE weekly_classes SET lastCheckedDateKey = :dateKey WHERE id = :classId")
  suspend fun updateCheckedDateKey(classId: Long, dateKey: String)
}

@Dao
interface FlashcardDao {
  @Query("SELECT * FROM flashcards ORDER BY nextReviewAtMillis ASC, createdAt DESC")
  fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

  @Query("SELECT * FROM flashcards ORDER BY createdAt ASC")
  suspend fun getAllFlashcardsSnapshot(): List<FlashcardEntity>

  @Query("SELECT * FROM flashcards WHERE subjectId = :subjectId ORDER BY nextReviewAtMillis ASC, createdAt DESC")
  fun observeBySubject(subjectId: Long): Flow<List<FlashcardEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFlashcard(card: FlashcardEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFlashcards(cards: List<FlashcardEntity>): List<Long>

  @Update suspend fun updateFlashcard(card: FlashcardEntity)

  @Delete suspend fun deleteFlashcard(card: FlashcardEntity)

  @Query("UPDATE flashcards SET needsPractice = :needsPractice WHERE id = :cardId")
  suspend fun updateNeedsPractice(cardId: Long, needsPractice: Boolean)
}

@Dao
interface SubjectFileDao {
  @Query("SELECT * FROM subject_files ORDER BY createdAt DESC")
  fun observeAllFiles(): Flow<List<SubjectFileEntity>>

  @Query("SELECT * FROM subject_files WHERE subjectId = :subjectId ORDER BY createdAt DESC")
  fun observeBySubject(subjectId: Long): Flow<List<SubjectFileEntity>>

  @Query("SELECT * FROM subject_files WHERE subjectId = :subjectId")
  suspend fun getBySubjectSnapshot(subjectId: Long): List<SubjectFileEntity>

  @Query("SELECT * FROM subject_files ORDER BY createdAt ASC")
  suspend fun getAllFilesSnapshot(): List<SubjectFileEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFile(file: SubjectFileEntity): Long

  @Query("UPDATE subject_files SET lastSummary = :summary WHERE id = :fileId")
  suspend fun updateSummary(fileId: Long, summary: String)

  @Delete suspend fun deleteFile(file: SubjectFileEntity)
}

@Dao
interface ErrorNoteDao {
  @Query("SELECT * FROM error_notes ORDER BY isResolved ASC, createdAt DESC")
  fun observeAllErrorNotes(): Flow<List<ErrorNoteEntity>>

  @Query("SELECT * FROM error_notes ORDER BY createdAt ASC")
  suspend fun getAllErrorNotesSnapshot(): List<ErrorNoteEntity>

  @Query("SELECT * FROM error_notes WHERE subjectId = :subjectId ORDER BY isResolved ASC, createdAt DESC")
  fun observeBySubject(subjectId: Long): Flow<List<ErrorNoteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertErrorNote(note: ErrorNoteEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertErrorNotes(notes: List<ErrorNoteEntity>): List<Long>

  @Query("UPDATE error_notes SET isResolved = :resolved WHERE id = :noteId")
  suspend fun updateResolved(noteId: Long, resolved: Boolean)

  @Update suspend fun updateErrorNote(note: ErrorNoteEntity)

  @Delete suspend fun deleteErrorNote(note: ErrorNoteEntity)
}

@Dao
interface ExamAttemptDao {
  @Query("SELECT * FROM exam_attempts ORDER BY createdAt DESC")
  fun observeAllAttempts(): Flow<List<ExamAttemptEntity>>

  @Query("SELECT * FROM exam_attempts ORDER BY createdAt ASC")
  suspend fun getAllAttemptsSnapshot(): List<ExamAttemptEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttempt(attempt: ExamAttemptEntity): Long

  @Delete suspend fun deleteAttempt(attempt: ExamAttemptEntity)
}

@Dao
interface StudySessionDao {
  @Query("SELECT * FROM study_sessions ORDER BY createdAt DESC")
  fun observeAllSessions(): Flow<List<StudySessionEntity>>

  @Query("SELECT * FROM study_sessions ORDER BY createdAt ASC")
  suspend fun getAllSessionsSnapshot(): List<StudySessionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: StudySessionEntity): Long

  @Delete suspend fun deleteSession(session: StudySessionEntity)
}

@Dao
interface TutorChatDao {
  @Query("SELECT * FROM tutor_chat_messages ORDER BY createdAt ASC, id ASC")
  fun observeAllMessages(): Flow<List<TutorChatMessageEntity>>

  @Query("SELECT * FROM tutor_chat_messages ORDER BY createdAt ASC, id ASC")
  suspend fun getAllMessagesSnapshot(): List<TutorChatMessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: TutorChatMessageEntity): Long

  @Query("DELETE FROM tutor_chat_messages WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM tutor_chat_messages WHERE (:subjectId IS NULL AND subjectId IS NULL) OR subjectId = :subjectId")
  suspend fun clearBySubject(subjectId: Long?)

  @Query("DELETE FROM tutor_chat_messages")
  suspend fun deleteAllMessages()
}

@Dao
interface PdfBookmarkDao {
  @Query("SELECT * FROM pdf_bookmarks WHERE fileId = :fileId LIMIT 1")
  fun observeByFileId(fileId: Long): Flow<PdfBookmarkEntity?>

  @Query("SELECT * FROM pdf_bookmarks WHERE fileId = :fileId LIMIT 1")
  suspend fun getByFileId(fileId: Long): PdfBookmarkEntity?

  @Query("SELECT * FROM pdf_bookmarks")
  suspend fun getAllBookmarksSnapshot(): List<PdfBookmarkEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBookmark(bookmark: PdfBookmarkEntity)

  @Query("DELETE FROM pdf_bookmarks")
  suspend fun deleteAllBookmarks()
}

@Dao
interface MockExamDraftDao {
  @Query("SELECT * FROM mock_exam_drafts WHERE id = 1 LIMIT 1")
  fun observeDraft(): Flow<MockExamDraftEntity?>

  @Query("SELECT * FROM mock_exam_drafts WHERE id = 1 LIMIT 1")
  suspend fun getDraftSnapshot(): MockExamDraftEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveDraft(draft: MockExamDraftEntity)

  @Query("DELETE FROM mock_exam_drafts")
  suspend fun clearDraft()
}

@Dao
interface AppNotificationDao {
  @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC LIMIT 50")
  fun observeNotifications(): Flow<List<AppNotificationEntity>>

  @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC")
  suspend fun getAllNotificationsSnapshot(): List<AppNotificationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: AppNotificationEntity): Long

  @Query("UPDATE app_notifications SET isRead = 1")
  suspend fun markAllRead()

  @Query("DELETE FROM app_notifications")
  suspend fun clearAll()
}

@Dao
interface MemorizationDao {
  @Query("SELECT * FROM memorization_items ORDER BY isMastered ASC, createdAt DESC")
  fun observeAllItems(): Flow<List<MemorizationItemEntity>>

  @Query("SELECT * FROM memorization_items ORDER BY createdAt ASC")
  suspend fun getAllItemsSnapshot(): List<MemorizationItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: MemorizationItemEntity): Long

  @Update suspend fun updateItem(item: MemorizationItemEntity)

  @Delete suspend fun deleteItem(item: MemorizationItemEntity)

  @Query("DELETE FROM memorization_items")
  suspend fun deleteAllItems()
}

@Dao
interface ReflectionNoteDao {
  @Query("SELECT * FROM reflection_notes ORDER BY updatedAt DESC")
  fun observeAllNotes(): Flow<List<ReflectionNoteEntity>>

  @Query("SELECT * FROM reflection_notes ORDER BY createdAt ASC")
  suspend fun getAllNotesSnapshot(): List<ReflectionNoteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNote(note: ReflectionNoteEntity): Long

  @Update suspend fun updateNote(note: ReflectionNoteEntity)

  @Delete suspend fun deleteNote(note: ReflectionNoteEntity)

  @Query("DELETE FROM reflection_notes")
  suspend fun deleteAllNotes()
}
