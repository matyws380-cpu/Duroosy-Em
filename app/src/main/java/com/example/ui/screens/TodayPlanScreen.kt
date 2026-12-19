package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChecklistStep
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.LessonWithSubject
import com.example.data.StudyWeekDay
import com.example.data.WeeklyClassEntity
import com.example.data.WeeklyClassWithSubject
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.LessonCard
import com.example.ui.components.formatClockArabic
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.UrgentCoral

@Composable
fun TodayPlanScreen(
  uiState: StudyUiState,
  onSelectDay: (StudyWeekDay) -> Unit,
  onAddWeeklyClass: () -> Unit,
  onDeleteWeeklyClass: (WeeklyClassEntity) -> Unit,
  onMarkClassAttended: (WeeklyClassWithSubject) -> Unit,
  onSendClassToBacklog: (WeeklyClassWithSubject) -> Unit,
  onCycleLessonStatus: (LessonEntity) -> Unit,
  onMarkLessonDone: (LessonEntity) -> Unit,
  onTogglePinToday: (LessonEntity) -> Unit,
  onToggleReview: (LessonEntity) -> Unit,
  onToggleChecklistStep: (LessonEntity, ChecklistStep) -> Unit,
  onStartFocus: (LessonWithSubject) -> Unit,
  onEditLesson: (LessonEntity) -> Unit,
  onDeleteLesson: (LessonEntity) -> Unit,
  onDuplicateLesson: (LessonEntity) -> Unit = {},
  onMoveLessonToSubject: (LessonEntity) -> Unit = {},
  onArchiveLesson: (LessonEntity) -> Unit = {},
  onOpenExamRescue: () -> Unit,
  onSetAutoPlanHours: (Int) -> Unit,
  onPinSmartDayLessons: (List<Long>) -> Unit,
  onRebalanceMissed: () -> Unit = {},
  onExportPlanPdf: (title: String, lines: List<String>) -> Unit,
  onPlayVideo: (FetchedYouTubeVideo) -> Unit,
  onOpenSubjectVideos: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedModeTab by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Weekly, 2 = Monthly

  val goal = uiState.preferences.dailyLessonGoal.coerceAtLeast(1)
  val todayDone = uiState.todayCompletedCount
  val progress = (todayDone.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
  val dayClasses =
    uiState.weeklyClasses.filter { it.weeklyClass.dayIndex == uiState.selectedScheduleDay.index }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
      TabRow(selectedTabIndex = selectedModeTab) {
        Tab(selected = selectedModeTab == 0, onClick = { selectedModeTab = 0 }, text = { Text("خطة اليوم") })
        Tab(selected = selectedModeTab == 1, onClick = { selectedModeTab = 1 }, text = { Text("الأسبوعي الذكي") })
        Tab(selected = selectedModeTab == 2, onClick = { selectedModeTab = 2 }, text = { Text("الشهري (30 يوم)") })
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (selectedModeTab == 1 || selectedModeTab == 2) {
          val schedule =
            if (selectedModeTab == 1) uiState.smartAutoSchedule else uiState.smartMonthlySchedule
          val planTitle =
            if (selectedModeTab == 1) "الخطة الأسبوعية الذكية - دروسي"
            else "الخطة الشهرية (30 يوماً) - دروسي"

          item {
            GlowingGlassCard(accentColor = CosmicCyan) {
              Text(
                text =
                  if (selectedModeTab == 1) "موزع الدروس الأسبوعي الذكي"
                  else "خطة الـ 30 يوماً القادمة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "تراعي أيام الراحة الأسبوعية وتوزّع الدروس حسب قرب الامتحانات والأولوية:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = "ساعات المذاكرة اليومية: ${uiState.preferences.autoPlanHoursPerDay} ساعات",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(2, 3, 4, 6, 8).forEach { hrs ->
                  FilterChip(
                    selected = uiState.preferences.autoPlanHoursPerDay == hrs,
                    onClick = { onSetAutoPlanHours(hrs) },
                    label = { Text("$hrs ساعات") },
                  )
                }
              }
              if (schedule.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  val firstStudyDay = schedule.firstOrNull { !it.isRestDay && it.lessons.isNotEmpty() }
                  if (firstStudyDay != null) {
                    CosmicGradientButton(
                      text = "تثبيت اليوم الأول",
                      icon = Icons.Filled.PushPin,
                      onClick = { onPinSmartDayLessons(firstStudyDay.lessons.map { it.lesson.id }) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  OutlinedButton(
                    onClick = onRebalanceMissed,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp).testTag("rebalance_missed_btn"),
                  ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("توزيع المتأخر")
                  }
                  OutlinedButton(
                    onClick = {
                      val lines =
                        schedule.flatMap { day ->
                          if (day.isRestDay) listOf("=== ${day.labelAr} ===")
                          else listOf("=== ${day.labelAr} (${formatDurationMinutes(day.totalMinutes)}) ===") +
                            day.lessons.map { "• ${it.subject.name}: ${it.lesson.title} (${it.lesson.estimatedMinutes} د)" }
                        }
                      onExportPlanPdf(planTitle, lines)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                  }
                }
              }
            }
          }

          if (schedule.isEmpty()) {
            item {
              DuroosyEmptyState(
                icon = Icons.Filled.EventAvailable,
                title = "كل الدروس مكتملة!",
                subtitle = "لا توجد دروس مؤجلة للتوزيع حالياً 🎉",
              )
            }
          } else {
            items(schedule, key = { "${selectedModeTab}_${it.dayOffset}" }) { dayPlan ->
              GlowingGlassCard(
                accentColor =
                  when {
                    dayPlan.isRestDay -> CosmicGold
                    dayPlan.dayOffset == 0 -> CosmicVioletPrimary
                    else -> CosmicCyan
                  },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dayPlan.isRestDay) {
                      Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(20.dp))
                    }
                    Text(dayPlan.labelAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                  }
                  Text(
                    text = if (dayPlan.isRestDay) "استراحة وهدوء" else "${dayPlan.lessons.size} دروس • ${formatDurationMinutes(dayPlan.totalMinutes)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (dayPlan.isRestDay) CosmicGold else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (!dayPlan.isRestDay) {
                  Spacer(Modifier.height(8.dp))
                  dayPlan.lessons.forEach { item ->
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text("• ${item.subject.name}: ${item.lesson.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                      Text("${item.lesson.estimatedMinutes} د", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            }
          }
        } else {
          item {
            GlowingGlassCard(accentColor = CosmicVioletPrimary) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("هدف النهاردة: $todayDone من $goal دروس", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    text = "الوقت المقدر للخطة: ${formatDurationMinutes(uiState.todayPlanMinutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (uiState.pendingLessons.isNotEmpty()) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onRebalanceMissed, shape = RoundedCornerShape(14.dp)) {
                      Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("توزيع")
                    }
                    OutlinedButton(onClick = onOpenExamRescue, shape = RoundedCornerShape(14.dp)) {
                      Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("إنقاذ")
                    }
                  }
                }
              }
              Spacer(Modifier.height(10.dp))
              LinearProgressIndicator(
                progress = { progress },
                color = DoneEmerald,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
              )
            }
          }

          if (uiState.pendingTodayClasses.isNotEmpty()) {
            item { Text("حصص النهاردة — هل حضرتها؟", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(uiState.pendingTodayClasses, key = { "pending_${it.weeklyClass.id}" }) { item ->
              val color = subjectColorForIndex(item.subject.colorIndex)
              GlowingGlassCard(accentColor = color, contentPadding = PaddingValues(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.subject.name, fontWeight = FontWeight.Bold)
                    Text(
                      text = "${formatClockArabic(item.weeklyClass.startHour, item.weeklyClass.startMinute)} • ${item.weeklyClass.locationNote.ifBlank { "حصة مجدولة" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                      onClick = { onMarkClassAttended(item) },
                      colors = ButtonDefaults.buttonColors(containerColor = DoneEmerald),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("حضرت", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                      onClick = { onSendClassToBacklog(item) },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      Text("راكمها", style = MaterialTheme.typography.labelSmall, color = UrgentCoral)
                    }
                  }
                }
              }
            }
          }

          if (uiState.todayPlanLessons.isNotEmpty()) {
            item { Text("دروس خطة اليوم (${uiState.todayPlanLessons.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(uiState.todayPlanLessons, key = { "today_${it.lesson.id}" }) { item ->
              LessonCard(
                lesson = item.lesson,
                subject = item.subject,
                onCycleStatus = { onCycleLessonStatus(item.lesson) },
                onMarkDone = { onMarkLessonDone(item.lesson) },
                onTogglePinToday = { onTogglePinToday(item.lesson) },
                onToggleReview = { onToggleReview(item.lesson) },
                onToggleChecklistStep = { step -> onToggleChecklistStep(item.lesson, step) },
                onStartFocus = { onStartFocus(item) },
                onEdit = { onEditLesson(item.lesson) },
                onDelete = { onDeleteLesson(item.lesson) },
                onDuplicate = { onDuplicateLesson(item.lesson) },
                onMoveToSubject = { onMoveLessonToSubject(item.lesson) },
                onArchive = { onArchiveLesson(item.lesson) },
                onPlayVideo = onPlayVideo,
                onOpenSubjectVideos = { onOpenSubjectVideos(item.subject.id) },
              )
            }
          }

          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("جدول الحصص الأسبوعي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              OutlinedButton(
                onClick = onAddWeeklyClass,
                enabled = uiState.subjects.isNotEmpty(),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("add_weekly_class_btn"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("حصة جديدة")
              }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              StudyWeekDay.entries.forEach { day ->
                FilterChip(
                  selected = uiState.selectedScheduleDay == day,
                  onClick = { onSelectDay(day) },
                  label = { Text(day.labelAr) },
                )
              }
            }
          }

          if (dayClasses.isEmpty()) {
            item {
              GlowingGlassCard {
                Text("لا توجد حصص مسجلة ليوم ${uiState.selectedScheduleDay.labelAr}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          } else {
            items(dayClasses, key = { "wc_${it.weeklyClass.id}" }) { item ->
              val color = subjectColorForIndex(item.subject.colorIndex)
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(item.subject.name, fontWeight = FontWeight.Bold)
                    Text("${formatClockArabic(item.weeklyClass.startHour, item.weeklyClass.startMinute)} • ${item.weeklyClass.locationNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  IconButton(onClick = { onDeleteWeeklyClass(item.weeklyClass) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الحصة", tint = UrgentCoral)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
