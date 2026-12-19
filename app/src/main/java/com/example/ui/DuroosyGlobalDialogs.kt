package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotificationEntity
import com.example.data.AppThemeStyle
import com.example.data.BacTrack
import com.example.data.DarkModePreference
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonDifficulty
import com.example.data.LessonEntity
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.StudyWeekDay
import com.example.data.SubjectEntity
import com.example.ui.components.BatchAddLessonsDialog
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.InAppVideoPlayerDialog
import com.example.ui.components.LessonFormDialog
import com.example.ui.components.SubjectFormDialog
import com.example.ui.components.ThemeAndBacDialog
import com.example.ui.components.WeeklyClassFormDialog
import com.example.ui.components.YouTubeImportDialog
import com.example.ui.theme.CosmicCyan

@Composable
fun DuroosyGlobalDialogs(
  subjects: List<SubjectEntity>,
  selectedScheduleDay: StudyWeekDay,
  currentTheme: AppThemeStyle,
  currentDarkMode: DarkModePreference,
  currentTrack: BacTrack,
  youtubeState: YouTubeImportUiState,
  showAddSubjectDialog: Boolean,
  editingSubject: SubjectEntity?,
  batchAddSubject: SubjectEntity?,
  addLessonDefaultSubjectId: Long?,
  editingLesson: LessonEntity?,
  movingLesson: LessonEntity?,
  showWeeklyClassDialog: Boolean,
  showThemeAndBacDialog: Boolean,
  showYouTubeDialog: Boolean,
  youtubeDefaultSubjectId: Long?,
  playingVideo: FetchedYouTubeVideo?,
  onDismissSubjectDialog: () -> Unit,
  onSaveSubject: (name: String, colorIndex: Int, iconKey: String, targetNote: String, examDateMillis: Long?) -> Unit,
  onDismissBatchAdd: () -> Unit,
  onConfirmBatchAdd: (subjectId: Long, rawLines: String, status: LessonStatus, priority: LessonPriority, estimatedMinutes: Int) -> Unit,
  onDismissLessonDialog: () -> Unit,
  onSaveLesson: (
    subjectId: Long,
    title: String,
    notes: String,
    resourceUrl: String,
    pageRef: String,
    status: LessonStatus,
    priority: LessonPriority,
    difficulty: LessonDifficulty,
    estimatedMinutes: Int,
    isPinnedToday: Boolean,
  ) -> Unit,
  onDismissMoveLesson: () -> Unit,
  onConfirmMoveLesson: (lessonId: Long, newSubjectId: Long) -> Unit,
  onDismissWeeklyClass: () -> Unit,
  onSaveWeeklyClass: (subjectId: Long, dayIndex: Int, hour: Int, minute: Int, locationNote: String) -> Unit,
  onSelectTheme: (AppThemeStyle) -> Unit,
  onSelectDarkMode: (DarkModePreference) -> Unit,
  onApplyTrack: (BacTrack, Boolean) -> Unit,
  onDismissThemeBac: () -> Unit,
  onFetchYouTube: (String) -> Unit,
  onImportYouTube: (Long, List<FetchedYouTubeVideo>) -> Unit,
  onDismissYouTube: () -> Unit,
  onDismissVideoPlayer: () -> Unit,
) {
  if (showAddSubjectDialog || editingSubject != null) {
    SubjectFormDialog(
      initialSubject = editingSubject,
      onDismiss = onDismissSubjectDialog,
      onConfirm = onSaveSubject,
    )
  }

  if (batchAddSubject != null) {
    BatchAddLessonsDialog(
      subjectName = batchAddSubject.name,
      onDismiss = onDismissBatchAdd,
      onConfirm = { rawLines, status, priority, estimatedMinutes ->
        onConfirmBatchAdd(batchAddSubject.id, rawLines, status, priority, estimatedMinutes)
      },
    )
  }

  if (addLessonDefaultSubjectId != null || editingLesson != null) {
    val defaultSubId =
      addLessonDefaultSubjectId ?: editingLesson?.subjectId ?: subjects.firstOrNull()?.id
    if (defaultSubId != null && subjects.isNotEmpty()) {
      LessonFormDialog(
        subjects = subjects,
        defaultSubjectId = defaultSubId,
        initialLesson = editingLesson,
        onDismiss = onDismissLessonDialog,
        onConfirm = onSaveLesson,
      )
    }
  }

  if (movingLesson != null && subjects.isNotEmpty()) {
    MoveLessonToSubjectDialog(
      lesson = movingLesson,
      subjects = subjects,
      onDismiss = onDismissMoveLesson,
      onSelectSubject = { targetId -> onConfirmMoveLesson(movingLesson.id, targetId) },
    )
  }

  if (showWeeklyClassDialog && subjects.isNotEmpty()) {
    WeeklyClassFormDialog(
      subjects = subjects,
      defaultDay = selectedScheduleDay,
      onDismiss = onDismissWeeklyClass,
      onConfirm = onSaveWeeklyClass,
    )
  }

  if (showThemeAndBacDialog) {
    ThemeAndBacDialog(
      currentTheme = currentTheme,
      currentDarkMode = currentDarkMode,
      currentTrack = currentTrack,
      onSelectTheme = onSelectTheme,
      onSelectDarkMode = onSelectDarkMode,
      onApplyTrack = onApplyTrack,
      onDismiss = onDismissThemeBac,
    )
  }

  if (showYouTubeDialog) {
    YouTubeImportDialog(
      subjects = subjects,
      defaultSubjectId = youtubeDefaultSubjectId,
      youtubeState = youtubeState,
      onFetchUrl = onFetchYouTube,
      onImportSelected = onImportYouTube,
      onDismiss = onDismissYouTube,
    )
  }

  if (playingVideo != null) {
    InAppVideoPlayerDialog(
      video = playingVideo,
      onDismiss = onDismissVideoPlayer,
    )
  }
}

@Composable
private fun MoveLessonToSubjectDialog(
  lesson: LessonEntity,
  subjects: List<SubjectEntity>,
  onDismiss: () -> Unit,
  onSelectSubject: (Long) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("نقل الدرس لمادة أخرى", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "الدرس: ${lesson.title}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        subjects.forEach { subj ->
          val isCurrent = subj.id == lesson.subjectId
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isCurrent) { onSelectSubject(subj.id) }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = isCurrent, onClick = { if (!isCurrent) onSelectSubject(subj.id) })
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isCurrent) "${subj.name} (الحالية)" else subj.name,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsInboxSheet(
  notifications: List<AppNotificationEntity>,
  onMarkAllRead: () -> Unit,
  onClearAll: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Notifications, contentDescription = null, tint = CosmicCyan)
          Text("صندوق الإشعارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        if (notifications.isNotEmpty()) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("notifications_mark_read")) {
              Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("قراءة الكل")
            }
            TextButton(onClick = onClearAll, modifier = Modifier.testTag("notifications_clear_all")) {
              Text("مسح")
            }
          }
        }
      }

      if (notifications.isEmpty()) {
        DuroosyEmptyState(
          icon = Icons.Filled.NotificationsNone,
          title = "لا توجد إشعارات حالياً",
          subtitle = "ستظهر هنا تنبيهات المذاكرة وإنجازات الخطة فور تفعيل التذكير اليومي.",
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(notifications, key = { it.id }) { item ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color =
                if (!item.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  if (!item.isRead) {
                    Text("جديد", style = MaterialTheme.typography.labelSmall, color = CosmicCyan, fontWeight = FontWeight.Bold)
                  }
                }
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}
