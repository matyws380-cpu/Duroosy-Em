package com.example.ui

import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.StudyPreferencesRepository
import com.example.data.StudyRepository
import com.example.data.StudySessionEntity
import com.example.data.StudyUserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FocusTimerController(
  private val repository: StudyRepository,
  private val preferencesRepository: StudyPreferencesRepository,
  private val scope: CoroutineScope,
  private val onMessage: (String) -> Unit,
) {
  private val _focusState = MutableStateFlow(FocusTimerState())
  val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()

  private var timerJob: Job? = null
  private var endWallMillis: Long = 0L
  private var hasAttemptedRestore = false

  fun restoreIfNeeded(prefs: StudyUserPreferences, lessons: List<LessonWithSubject>) {
    if (hasAttemptedRestore) return
    val targetId = prefs.activeFocusLessonId ?: return
    val matched = lessons.firstOrNull { it.lesson.id == targetId } ?: return
    hasAttemptedRestore = true

    val totalSecs = prefs.activeFocusTotalSeconds.coerceIn(60, 180 * 60)
    if (prefs.activeFocusIsRunning && prefs.activeFocusEndWallMillis > 0L) {
      val remaining = ((prefs.activeFocusEndWallMillis - System.currentTimeMillis()) / 1000L).toInt()
      if (remaining <= 0) {
        scope.launch {
          val mins = (totalSecs / 60).coerceAtLeast(1)
          repository.recordStudySession(
            StudySessionEntity(
              subjectId = matched.subject.id,
              lessonId = matched.lesson.id,
              lessonTitle = matched.lesson.title,
              durationMinutes = mins,
            )
          )
          clearPersistedTimer()
          _focusState.value =
            FocusTimerState(
              lessonWithSubject = matched,
              totalSeconds = totalSecs,
              remainingSeconds = 0,
              isRunning = false,
              completionSignal = 1,
            )
          onMessage("انتهت جلسة التركيز أثناء إغلاق التطبيق وتم تسجيل $mins دقيقة ✓")
        }
      } else {
        endWallMillis = prefs.activeFocusEndWallMillis
        _focusState.value =
          FocusTimerState(
            lessonWithSubject = matched,
            totalSeconds = totalSecs,
            remainingSeconds = remaining.coerceAtMost(totalSecs),
            isRunning = true,
            completionSignal = 0,
          )
        startTickerLoop()
      }
    } else if (prefs.activeFocusPausedRemainingSeconds > 0) {
      val pausedRem = prefs.activeFocusPausedRemainingSeconds.coerceIn(1, totalSecs)
      _focusState.value =
        FocusTimerState(
          lessonWithSubject = matched,
          totalSeconds = totalSecs,
          remainingSeconds = pausedRem,
          isRunning = false,
          completionSignal = 0,
        )
    }
  }

  fun startSession(lessonWithSubject: LessonWithSubject, defaultFocusMinutes: Int) {
    timerJob?.cancel()
    hasAttemptedRestore = true
    val defaultMins =
      lessonWithSubject.lesson.estimatedMinutes.takeIf { it >= 10 } ?: defaultFocusMinutes
    val secs = defaultMins.coerceIn(5, 120) * 60
    endWallMillis = 0L
    _focusState.value =
      FocusTimerState(
        lessonWithSubject = lessonWithSubject,
        totalSeconds = secs,
        remainingSeconds = secs,
        isRunning = false,
        completionSignal = 0,
      )
    scope.launch {
      if (lessonWithSubject.lesson.status == LessonStatus.BACKLOG) {
        repository.setLessonStatus(lessonWithSubject.lesson.id, LessonStatus.IN_PROGRESS)
      }
      preferencesRepository.saveFocusTimerState(
        lessonId = lessonWithSubject.lesson.id,
        endWallMillis = 0L,
        totalSeconds = secs,
        pausedRemainingSeconds = secs,
        isRunning = false,
      )
    }
  }

  fun setDurationMinutes(minutes: Int) {
    timerJob?.cancel()
    val secs = minutes.coerceIn(1, 120) * 60
    endWallMillis = 0L
    _focusState.update { it.copy(totalSeconds = secs, remainingSeconds = secs, isRunning = false) }
    persistPausedSnapshot()
  }

  fun addMinutesDelta(deltaMinutes: Int) {
    val deltaSecs = deltaMinutes * 60
    var nextTotal = 0
    var nextRem = 0
    var running = false
    _focusState.update { state ->
      nextTotal = (state.totalSeconds + deltaSecs).coerceIn(60, 120 * 60)
      nextRem = (state.remainingSeconds + deltaSecs).coerceIn(60, 120 * 60)
      running = state.isRunning
      state.copy(totalSeconds = nextTotal, remainingSeconds = nextRem)
    }
    if (running) {
      endWallMillis = System.currentTimeMillis() + nextRem * 1000L
      persistRunningSnapshot(endWallMillis)
    } else {
      persistPausedSnapshot()
    }
  }

  fun toggleRunning() {
    val current = _focusState.value
    if (current.lessonWithSubject == null) return
    if (current.isRunning) {
      timerJob?.cancel()
      val remaining =
        if (endWallMillis > 0L) {
          ((endWallMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
        } else {
          current.remainingSeconds
        }
      endWallMillis = 0L
      _focusState.update { it.copy(remainingSeconds = remaining, isRunning = false) }
      persistPausedSnapshot()
    } else {
      val rem = current.remainingSeconds.takeIf { it > 0 } ?: current.totalSeconds
      endWallMillis = System.currentTimeMillis() + rem * 1000L
      _focusState.update { it.copy(remainingSeconds = rem, isRunning = true) }
      persistRunningSnapshot(endWallMillis)
      startTickerLoop()
    }
  }

  fun resetTimer() {
    timerJob?.cancel()
    endWallMillis = 0L
    _focusState.update { it.copy(remainingSeconds = it.totalSeconds, isRunning = false) }
    persistPausedSnapshot()
  }

  fun completeFocusedLesson() {
    val current = _focusState.value
    val lws = current.lessonWithSubject ?: return
    val elapsedMins = ((current.totalSeconds - current.remainingSeconds) / 60).coerceAtLeast(1)
    timerJob?.cancel()
    endWallMillis = 0L
    _focusState.value = FocusTimerState()
    scope.launch {
      clearPersistedTimer()
      repository.recordStudySession(
        StudySessionEntity(
          subjectId = lws.subject.id,
          lessonId = lws.lesson.id,
          lessonTitle = lws.lesson.title,
          durationMinutes = elapsedMins,
        )
      )
      repository.setLessonStatus(lws.lesson.id, LessonStatus.DONE)
      onMessage("عاش! تم تسجيل الدرس كمُنجز وحفظ $elapsedMins دقيقة تركيز")
    }
  }

  fun exitSession() {
    timerJob?.cancel()
    endWallMillis = 0L
    _focusState.value = FocusTimerState()
    scope.launch { clearPersistedTimer() }
  }

  fun cancel() {
    timerJob?.cancel()
  }

  private fun startTickerLoop() {
    timerJob?.cancel()
    timerJob =
      scope.launch {
        while (_focusState.value.isRunning) {
          val rem = ((endWallMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
          if (rem == 0) {
            val lws = _focusState.value.lessonWithSubject
            val mins = (_focusState.value.totalSeconds / 60).coerceAtLeast(1)
            _focusState.update { state ->
              state.copy(
                remainingSeconds = 0,
                isRunning = false,
                completionSignal = state.completionSignal + 1,
              )
            }
            endWallMillis = 0L
            clearPersistedTimer()
            if (lws != null) {
              repository.recordStudySession(
                StudySessionEntity(
                  subjectId = lws.subject.id,
                  lessonId = lws.lesson.id,
                  lessonTitle = lws.lesson.title,
                  durationMinutes = mins,
                )
              )
            }
            onMessage("انتهت جلسة التركيز! أحسنت وتم تسجيل وقت المذاكرة")
            break
          } else {
            _focusState.update { state ->
              if (state.remainingSeconds != rem) state.copy(remainingSeconds = rem) else state
            }
            delay(500L)
          }
        }
      }
  }

  private fun persistRunningSnapshot(endMillis: Long) {
    val s = _focusState.value
    val lessonId = s.lessonWithSubject?.lesson?.id ?: return
    scope.launch {
      preferencesRepository.saveFocusTimerState(
        lessonId = lessonId,
        endWallMillis = endMillis,
        totalSeconds = s.totalSeconds,
        pausedRemainingSeconds = s.remainingSeconds,
        isRunning = true,
      )
    }
  }

  private fun persistPausedSnapshot() {
    val s = _focusState.value
    val lessonId = s.lessonWithSubject?.lesson?.id ?: return
    scope.launch {
      preferencesRepository.saveFocusTimerState(
        lessonId = lessonId,
        endWallMillis = 0L,
        totalSeconds = s.totalSeconds,
        pausedRemainingSeconds = s.remainingSeconds,
        isRunning = false,
      )
    }
  }

  private suspend fun clearPersistedTimer() {
    preferencesRepository.saveFocusTimerState(
      lessonId = null,
      endWallMillis = 0L,
      totalSeconds = 25 * 60,
      pausedRemainingSeconds = 0,
      isRunning = false,
    )
  }
}
