package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChecklistStep
import com.example.data.FlashcardEntity
import com.example.data.LessonDifficulty
import com.example.data.LessonEntity
import com.example.data.LessonPriority
import com.example.data.LessonStatus
import com.example.data.StudyWeekDay
import com.example.data.SubjectEntity
import com.example.data.YouTubePlaylistHelper
import com.example.data.normalizeSafeHttpUrl
import com.example.ui.theme.BacklogAmber
import com.example.ui.theme.BacklogAmberBg
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.InProgressBlue
import com.example.ui.theme.InProgressBlueBg
import com.example.ui.theme.SubjectPalette
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class SubjectIconOption(
  val key: String,
  val labelAr: String,
  val icon: ImageVector,
)

val SubjectIconOptions =
  listOf(
    SubjectIconOption("menu_book", "كتاب", Icons.Filled.MenuBook),
    SubjectIconOption("calculate", "رياضيات", Icons.Filled.Calculate),
    SubjectIconOption("science", "علوم", Icons.Filled.Science),
    SubjectIconOption("biotech", "أحياء", Icons.Filled.Biotech),
    SubjectIconOption("translate", "لغات", Icons.Filled.Translate),
    SubjectIconOption("history_edu", "أدبي", Icons.Filled.HistoryEdu),
    SubjectIconOption("computer", "برمجة", Icons.Filled.Computer),
    SubjectIconOption("palette", "فنون", Icons.Filled.Palette),
  )

fun subjectIconForKey(key: String): ImageVector =
  SubjectIconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Filled.MenuBook

fun subjectColorForIndex(index: Int): Color = SubjectPalette[index.mod(SubjectPalette.size)]

fun formatExamCountdown(days: Int): String =
  when {
    days <= 0 -> "الامتحان اليوم!"
    days == 1 -> "الامتحان بكرة!"
    days == 2 -> "باقي يومين"
    days in 3..10 -> "باقي $days أيام"
    else -> "باقي $days يوم"
  }

fun formatDateArabic(millis: Long): String {
  val formatter = SimpleDateFormat("d MMMM yyyy", Locale("ar"))
  return formatter.format(Date(millis))
}

fun formatClockArabic(hour: Int, minute: Int): String {
  val period = if (hour < 12) "ص" else "م"
  val hour12 = when {
    hour == 0 -> 12
    hour > 12 -> hour - 12
    else -> hour
  }
  return "%d:%02d %s".format(hour12, minute, period)
}

fun openSafeExternalUrl(context: Context, rawUrl: String): Boolean {
  val safeUrl = normalizeSafeHttpUrl(rawUrl)
  if (safeUrl.isEmpty()) return false
  return runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
      context.startActivity(intent)
      true
    }
    .getOrDefault(false)
}

@Composable
fun CompletionRing(
  progress: Float,
  ringSize: Dp = 84.dp,
  strokeWidth: Dp = 9.dp,
  activeColor: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  centerContent: @Composable () -> Unit,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 600),
      label = "ring_progress",
    )

  Box(contentAlignment = Alignment.Center, modifier = Modifier.size(ringSize)) {
    Canvas(modifier = Modifier.size(ringSize)) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (animatedProgress > 0f) {
        drawArc(
          color = activeColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }
    centerContent()
  }
}

@Composable
fun StatusPill(status: LessonStatus, modifier: Modifier = Modifier) {
  val (bg, fg) =
    when (status) {
      LessonStatus.BACKLOG -> BacklogAmberBg to BacklogAmber
      LessonStatus.IN_PROGRESS -> InProgressBlueBg to InProgressBlue
      LessonStatus.DONE -> DoneEmeraldBg to DoneEmerald
    }
  Surface(color = bg, shape = RoundedCornerShape(50), modifier = modifier) {
    Text(
      text = status.labelAr,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun PriorityPill(priority: LessonPriority, modifier: Modifier = Modifier) {
  val (bg, fg) =
    when (priority) {
      LessonPriority.URGENT -> UrgentCoralBg to UrgentCoral
      LessonPriority.MEDIUM -> BacklogAmberBg to BacklogAmber
      LessonPriority.NORMAL ->
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(color = bg, shape = RoundedCornerShape(50), modifier = modifier) {
    Text(
      text = priority.labelAr,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonCard(
  lesson: LessonEntity,
  subject: SubjectEntity?,
  onCycleStatus: () -> Unit,
  onMarkDone: () -> Unit,
  onTogglePinToday: () -> Unit,
  onToggleReview: () -> Unit,
  onToggleChecklistStep: (ChecklistStep) -> Unit,
  onStartFocus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onDuplicate: (() -> Unit)? = null,
  onMoveToSubject: (() -> Unit)? = null,
  onArchive: (() -> Unit)? = null,
  onPlayVideo: ((com.example.data.FetchedYouTubeVideo) -> Unit)? = null,
  onOpenSubjectVideos: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isDone = lesson.status == LessonStatus.DONE
  val subjectColor =
    subject?.let { subjectColorForIndex(it.colorIndex) } ?: MaterialTheme.colorScheme.primary
  val cosmic = com.example.ui.theme.LocalCosmicColors.current
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  if (showDeleteConfirm) {
    DuroosyConfirmDialog(
      title = "حذف الدرس؟",
      message = "هل أنت متأكد من حذف \"${lesson.title}\" نهائياً؟",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      confirmTestTag = "confirm_delete_lesson_${lesson.id}",
      onConfirm = {
        showDeleteConfirm = false
        onDelete()
      },
      onDismiss = { showDeleteConfirm = false },
    )
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("lesson_card_${lesson.id}"),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          else cosmic.glassSurface,
      ),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when {
            lesson.isPinnedToday && !isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            lesson.priority == LessonPriority.URGENT && !isDone -> UrgentCoral.copy(alpha = 0.45f)
            else -> cosmic.glassBorder
          },
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 2.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          IconButton(
            onClick = onCycleStatus,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("lesson_toggle_${lesson.id}"),
          ) {
            Icon(
              imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.Bookmark,
              contentDescription = if (isDone) "تم إنجاز الدرس" else "تغيير حالة الدرس",
              tint =
                when (lesson.status) {
                  LessonStatus.DONE -> DoneEmerald
                  LessonStatus.IN_PROGRESS -> InProgressBlue
                  LessonStatus.BACKLOG -> BacklogAmber
                },
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = lesson.title,
              style = MaterialTheme.typography.titleMedium,
              color =
                if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
              textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (subject != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp),
              ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(subjectColor))
                Text(
                  text = subject.name,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!isDone) {
            IconButton(
              onClick = onTogglePinToday,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("pin_today_${lesson.id}"),
            ) {
              Icon(
                imageVector =
                  if (lesson.isPinnedToday) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = "تثبيت في خطة اليوم",
                tint =
                  if (lesson.isPinnedToday) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }
          IconButton(
            onClick = onToggleReview,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("toggle_review_${lesson.id}"),
          ) {
            Icon(
              imageVector = if (lesson.needsReview) Icons.Filled.Flag else Icons.Outlined.Flag,
              contentDescription = "علامة مراجعة",
              tint =
                if (lesson.needsReview) UrgentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onEdit,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("edit_lesson_${lesson.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = stringResource(R.string.action_edit),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("delete_lesson_${lesson.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
              modifier = Modifier.size(19.dp),
            )
          }
          if (onDuplicate != null || onMoveToSubject != null || onArchive != null) {
            Box {
              IconButton(
                onClick = { showOverflowMenu = true },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("lesson_more_${lesson.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.MoreVert,
                  contentDescription = "خيارات الدرس",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(19.dp),
                )
              }
              DropdownMenu(
                expanded = showOverflowMenu,
                onDismissRequest = { showOverflowMenu = false },
              ) {
                if (onDuplicate != null) {
                  DropdownMenuItem(
                    text = { Text("نسخ الدرس") },
                    onClick = {
                      showOverflowMenu = false
                      onDuplicate()
                    },
                  )
                }
                if (onMoveToSubject != null) {
                  DropdownMenuItem(
                    text = { Text("نقل لمادة أخرى") },
                    onClick = {
                      showOverflowMenu = false
                      onMoveToSubject()
                    },
                  )
                }
                if (onArchive != null) {
                  DropdownMenuItem(
                    text = { Text(if (lesson.isArchived) "استعادة من الأرشيف" else "أرشفة الدرس") },
                    onClick = {
                      showOverflowMenu = false
                      onArchive()
                    },
                  )
                }
              }
            }
          }
        }
      }

      if (lesson.notes.isNotBlank()) {
        Text(
          text = lesson.notes,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(start = 8.dp),
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (lesson.pageRef.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AutoStories,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = lesson.pageRef,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (lesson.resourceUrl.isNotBlank()) {
          val ytVideoId = YouTubePlaylistHelper.extractYouTubeVideoId(lesson.resourceUrl)
          OutlinedButton(
            onClick = {
              if (ytVideoId != null && onPlayVideo != null) {
                onPlayVideo(
                  com.example.data.FetchedYouTubeVideo(
                    title = lesson.title,
                    url = lesson.resourceUrl,
                    author = subject?.name.orEmpty(),
                  )
                )
              } else {
                openSafeExternalUrl(context, lesson.resourceUrl)
              }
            },
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier.height(30.dp).testTag("open_resource_${lesson.id}"),
          ) {
            Icon(
              imageVector = if (ytVideoId != null) Icons.Filled.PlayArrow else Icons.Filled.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (ytVideoId != null) "تشغيل الشرح" else stringResource(R.string.action_open_resource),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }

        OutlinedButton(
          onClick = {
            if (onOpenSubjectVideos != null) {
              onOpenSubjectVideos()
            } else {
              YouTubePlaylistHelper.openYouTubeLessonSearch(
                context = context,
                lessonTitle = lesson.title,
                subjectName = subject?.name.orEmpty(),
              )
            }
          },
          shape = RoundedCornerShape(50),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
          modifier = Modifier.height(30.dp).testTag("youtube_search_${lesson.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.OndemandVideo,
            contentDescription = null,
            tint = UrgentCoral,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = "شروحات المادة",
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }

      if (!isDone) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ChecklistPill(
            label = "شرح",
            checked = lesson.hasWatched,
            onClick = { onToggleChecklistStep(ChecklistStep.WATCHED) },
            modifier = Modifier.weight(1f),
          )
          ChecklistPill(
            label = "تلخيص",
            checked = lesson.hasSummarized,
            onClick = { onToggleChecklistStep(ChecklistStep.SUMMARIZED) },
            modifier = Modifier.weight(1f),
          )
          ChecklistPill(
            label = "حل تدريبات",
            checked = lesson.hasPracticed,
            onClick = { onToggleChecklistStep(ChecklistStep.PRACTICED) },
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusPill(status = lesson.status)
          if (!isDone) {
            PriorityPill(priority = lesson.priority)
          } else if (lesson.needsReview) {
            Surface(color = UrgentCoralBg, shape = RoundedCornerShape(50)) {
              Text(
                text = "للمراجعة",
                style = MaterialTheme.typography.labelSmall,
                color = UrgentCoral,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AccessTime,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${lesson.estimatedMinutes} د",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (!isDone) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = onStartFocus,
              shape = RoundedCornerShape(50),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("focus_lesson_${lesson.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(text = "تركيز", style = MaterialTheme.typography.labelSmall)
            }

            Button(
              onClick = onMarkDone,
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("complete_lesson_${lesson.id}"),
            ) {
              Text(
                text = stringResource(R.string.action_mark_done),
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChecklistPill(
  label: String,
  checked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (checked) DoneEmeraldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border =
      BorderStroke(
        1.dp,
        if (checked) DoneEmerald.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
      ),
    modifier = modifier.height(32.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (checked) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = DoneEmerald,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (checked) DoneEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SubjectFormDialog(
  initialSubject: SubjectEntity? = null,
  onDismiss: () -> Unit,
  onConfirm:
    (
      name: String,
      colorIndex: Int,
      iconKey: String,
      targetNote: String,
      examDateMillis: Long?,
    ) -> Unit,
) {
  var name by remember { mutableStateOf(initialSubject?.name ?: "") }
  var targetNote by remember { mutableStateOf(initialSubject?.targetNote ?: "") }
  var selectedColorIndex by remember { mutableIntStateOf(initialSubject?.colorIndex ?: 0) }
  var selectedIconKey by remember { mutableStateOf(initialSubject?.iconKey ?: "menu_book") }
  var examDateMillis by remember { mutableStateOf(initialSubject?.examDateMillis) }
  var showDatePicker by remember { mutableStateOf(false) }
  var nameError by remember { mutableStateOf(false) }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = examDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            examDateMillis = datePickerState.selectedDateMillis
            showDatePicker = false
          }
        ) {
          Text("اختيار")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (initialSubject == null) stringResource(R.string.add_subject_btn)
          else "تعديل المادة",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            nameError = false
          },
          label = { Text(stringResource(R.string.label_subject_name)) },
          placeholder = { Text(stringResource(R.string.hint_subject_name)) },
          isError = nameError,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("subject_name_input"),
        )

        OutlinedTextField(
          value = targetNote,
          onValueChange = { targetNote = it },
          label = { Text(stringResource(R.string.label_subject_note)) },
          placeholder = { Text(stringResource(R.string.hint_subject_note)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("subject_note_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.label_subject_exam),
            style = MaterialTheme.typography.labelLarge,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { showDatePicker = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("pick_exam_date_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = examDateMillis?.let { formatDateArabic(it) } ?: "تحديد تاريخ الامتحان",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (examDateMillis != null) {
              IconButton(
                onClick = { examDateMillis = null },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "إزالة التاريخ")
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.label_subject_color),
            style = MaterialTheme.typography.labelLarge,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SubjectPalette.forEachIndexed { index, color ->
              val isSelected = selectedColorIndex == index
              Box(
                modifier =
                  Modifier.size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                      if (isSelected)
                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                      else Modifier
                    )
                    .clickable { selectedColorIndex = index }
                    .testTag("color_option_$index"),
                contentAlignment = Alignment.Center,
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.label_subject_icon),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SubjectIconOptions.forEach { option ->
              val selected = selectedIconKey == option.key
              FilterChip(
                selected = selected,
                onClick = { selectedIconKey = option.key },
                label = { Text(option.labelAr) },
                leadingIcon = {
                  Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SubjectPalette[selectedColorIndex].copy(alpha = 0.18f),
                    selectedLabelColor = SubjectPalette[selectedColorIndex],
                    selectedLeadingIconColor = SubjectPalette[selectedColorIndex],
                  ),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isEmpty()) {
            nameError = true
          } else {
            onConfirm(
              name.trim(),
              selectedColorIndex,
              selectedIconKey,
              targetNote.trim(),
              examDateMillis,
            )
          }
        },
        modifier = Modifier.testTag("save_subject_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonFormDialog(
  subjects: List<SubjectEntity>,
  defaultSubjectId: Long,
  initialLesson: LessonEntity? = null,
  onDismiss: () -> Unit,
  onConfirm:
    (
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
) {
  var selectedSubjectId by remember { mutableStateOf(initialLesson?.subjectId ?: defaultSubjectId) }
  var title by remember { mutableStateOf(initialLesson?.title ?: "") }
  var notes by remember { mutableStateOf(initialLesson?.notes ?: "") }
  var resourceUrl by remember { mutableStateOf(initialLesson?.resourceUrl ?: "") }
  var pageRef by remember { mutableStateOf(initialLesson?.pageRef ?: "") }
  var status by remember { mutableStateOf(initialLesson?.status ?: LessonStatus.BACKLOG) }
  var priority by remember { mutableStateOf(initialLesson?.priority ?: LessonPriority.MEDIUM) }
  var difficulty by remember {
    mutableStateOf(initialLesson?.difficulty ?: LessonDifficulty.MODERATE)
  }
  var estimatedMinutes by remember { mutableIntStateOf(initialLesson?.estimatedMinutes ?: 30) }
  var isPinnedToday by remember { mutableStateOf(initialLesson?.isPinnedToday ?: false) }
  var titleError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (initialLesson == null) stringResource(R.string.add_lesson_btn)
          else "تعديل الدرس",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (subjects.size > 1 && initialLesson == null) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "المادة", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              subjects.forEach { subj ->
                FilterChip(
                  selected = selectedSubjectId == subj.id,
                  onClick = { selectedSubjectId = subj.id },
                  label = { Text(subj.name) },
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            titleError = false
          },
          label = { Text(stringResource(R.string.label_lesson_title)) },
          placeholder = { Text(stringResource(R.string.hint_lesson_title)) },
          isError = titleError,
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("lesson_title_input"),
        )

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(stringResource(R.string.label_lesson_notes)) },
          placeholder = { Text(stringResource(R.string.hint_lesson_notes)) },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("lesson_notes_input"),
        )

        OutlinedTextField(
          value = resourceUrl,
          onValueChange = { resourceUrl = it },
          label = { Text(stringResource(R.string.label_lesson_url)) },
          placeholder = { Text(stringResource(R.string.hint_lesson_url)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("lesson_url_input"),
        )

        OutlinedTextField(
          value = pageRef,
          onValueChange = { pageRef = it },
          label = { Text(stringResource(R.string.label_lesson_page)) },
          placeholder = { Text(stringResource(R.string.hint_lesson_page)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("lesson_page_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.label_lesson_status),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LessonStatus.entries.forEach { item ->
              FilterChip(
                selected = status == item,
                onClick = { status = item },
                label = { Text(item.labelAr) },
              )
            }
          }
        }

        if (status != LessonStatus.DONE) {
          FilterChip(
            selected = isPinnedToday,
            onClick = { isPinnedToday = !isPinnedToday },
            label = { Text("تثبيت في خطة النهاردة") },
            leadingIcon = {
              Icon(
                imageVector =
                  if (isPinnedToday) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.label_lesson_priority),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LessonPriority.entries.forEach { item ->
              FilterChip(
                selected = priority == item,
                onClick = { priority = item },
                label = { Text(item.labelAr) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.label_lesson_difficulty),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LessonDifficulty.entries.forEach { item ->
              FilterChip(
                selected = difficulty == item,
                onClick = { difficulty = item },
                label = { Text(item.labelAr) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.label_estimated_minutes),
            style = MaterialTheme.typography.labelLarge,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(15, 30, 45, 60, 90).forEach { mins ->
              FilterChip(
                selected = estimatedMinutes == mins,
                onClick = { estimatedMinutes = mins },
                label = { Text("$mins د") },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().isEmpty()) {
            titleError = true
          } else {
            onConfirm(
              selectedSubjectId,
              title.trim(),
              notes.trim(),
              resourceUrl.trim(),
              pageRef.trim(),
              status,
              priority,
              difficulty,
              estimatedMinutes,
              isPinnedToday,
            )
          }
        },
        modifier = Modifier.testTag("save_lesson_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchAddLessonsDialog(
  subjectName: String,
  onDismiss: () -> Unit,
  onConfirm:
    (
      rawLines: String,
      status: LessonStatus,
      priority: LessonPriority,
      estimatedMinutes: Int,
    ) -> Unit,
) {
  var rawText by remember { mutableStateOf("") }
  var status by remember { mutableStateOf(LessonStatus.BACKLOG) }
  var priority by remember { mutableStateOf(LessonPriority.MEDIUM) }
  var estimatedMinutes by remember { mutableIntStateOf(30) }
  var emptyError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(text = "إضافة عدة دروس في $subjectName", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "اكتب كل درس في سطر لوحده لإضافتهم كلهم مرة واحدة:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = rawText,
          onValueChange = {
            rawText = it
            emptyError = false
          },
          placeholder = { Text("الدرس الأول\nالدرس الثاني\nمراجعة الباب الأول") },
          isError = emptyError,
          minLines = 4,
          maxLines = 7,
          modifier = Modifier.fillMaxWidth().testTag("batch_lessons_input"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LessonStatus.entries.forEach { item ->
            FilterChip(
              selected = status == item,
              onClick = { status = item },
              label = { Text(item.labelAr) },
            )
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LessonPriority.entries.forEach { item ->
            FilterChip(
              selected = priority == item,
              onClick = { priority = item },
              label = { Text(item.labelAr) },
            )
          }
        }

        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(15, 30, 45, 60).forEach { mins ->
            FilterChip(
              selected = estimatedMinutes == mins,
              onClick = { estimatedMinutes = mins },
              label = { Text("$mins د") },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (rawText.lines().none { it.trim().isNotEmpty() }) {
            emptyError = true
          } else {
            onConfirm(rawText, status, priority, estimatedMinutes)
          }
        },
        modifier = Modifier.testTag("save_batch_lessons_button"),
      ) {
        Text("إضافة الكل")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyClassFormDialog(
  subjects: List<SubjectEntity>,
  defaultDay: StudyWeekDay,
  onDismiss: () -> Unit,
  onConfirm: (subjectId: Long, dayIndex: Int, hour: Int, minute: Int, locationNote: String) -> Unit,
) {
  var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id ?: 0L) }
  var selectedDay by remember { mutableStateOf(defaultDay) }
  var hour by remember { mutableIntIntStateCompat(16) }
  var minute by remember { mutableIntIntStateCompat(0) }
  var locationNote by remember { mutableStateOf("") }
  var showTimePicker by remember { mutableStateOf(false) }

  if (showTimePicker) {
    val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute)
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      title = { Text("اختيار موعد الحصة") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            hour = timeState.hour
            minute = timeState.minute
            showTimePicker = false
          }
        ) {
          Text("تأكيد")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة حصة للجدول", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("المادة", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            subjects.forEach { subj ->
              FilterChip(
                selected = selectedSubjectId == subj.id,
                onClick = { selectedSubjectId = subj.id },
                label = { Text(subj.name) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("اليوم", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StudyWeekDay.entries.forEach { day ->
              FilterChip(
                selected = selectedDay == day,
                onClick = { selectedDay = day },
                label = { Text(day.labelAr) },
              )
            }
          }
        }

        OutlinedButton(
          onClick = { showTimePicker = true },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("pick_class_time_button"),
        ) {
          Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("الوقت: ${formatClockArabic(hour, minute)}")
        }

        OutlinedTextField(
          value = locationNote,
          onValueChange = { locationNote = it },
          label = { Text("المكان أو المدرس (اختياري)") },
          placeholder = { Text("مثال: سنتر النور أو أونلاين") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (selectedSubjectId != 0L) {
            onConfirm(selectedSubjectId, selectedDay.index, hour, minute, locationNote.trim())
          }
        },
        modifier = Modifier.testTag("save_weekly_class_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun rememberIntStateCompat(initial: Int) = remember { mutableIntStateOf(initial) }

private fun mutableIntIntStateCompat(initial: Int) = mutableIntStateOf(initial)

@Composable
fun FlashcardFormDialog(
  initialCard: FlashcardEntity? = null,
  subjects: List<SubjectEntity> = emptyList(),
  selectedSubjectId: Long = 0L,
  onSelectSubject: (Long) -> Unit = {},
  onDismiss: () -> Unit,
  onConfirm: (question: String, answer: String) -> Unit,
) {
  var question by remember { mutableStateOf(initialCard?.question ?: "") }
  var answer by remember { mutableStateOf(initialCard?.answer ?: "") }
  var error by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialCard == null) "إضافة بطاقة مراجعة" else "تعديل البطاقة",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (initialCard == null && subjects.size > 1) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("المادة", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              subjects.forEach { subj ->
                FilterChip(
                  selected = selectedSubjectId == subj.id,
                  onClick = { onSelectSubject(subj.id) },
                  label = { Text(subj.name) },
                )
              }
            }
          }
        }
        OutlinedTextField(
          value = question,
          onValueChange = {
            question = it
            error = false
          },
          label = { Text("السؤال أو عنوان القانون (الوش)") },
          placeholder = { Text("مثال: اذكر نص قانون أوم؟") },
          isError = error && question.isBlank(),
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("flashcard_question_input"),
        )
        OutlinedTextField(
          value = answer,
          onValueChange = {
            answer = it
            error = false
          },
          label = { Text("الإجابة أو الشرح (الضهر)") },
          placeholder = { Text("مثال: V = I × R") },
          isError = error && answer.isBlank(),
          minLines = 2,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("flashcard_answer_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (question.trim().isEmpty() || answer.trim().isEmpty()) {
            error = true
          } else {
            onConfirm(question.trim(), answer.trim())
          }
        },
        modifier = Modifier.testTag("save_flashcard_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

fun formatDurationMinutes(totalMinutes: Int): String {
  if (totalMinutes <= 0) return "0 د"
  val hours = totalMinutes / 60
  val mins = totalMinutes % 60
  return when {
    hours > 0 && mins > 0 -> "$hours س $mins د"
    hours > 0 -> "$hours س"
    else -> "$mins د"
  }
}

fun formatPercent(fraction: Float): Int = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
