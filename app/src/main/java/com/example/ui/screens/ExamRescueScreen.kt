package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LessonEntity
import com.example.data.LessonStatus
import com.example.data.SubjectWithLessons
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg

private data class RescueDayPlan(
  val dayNumber: Int,
  val titleAr: String,
  val lessons: List<LessonEntity>,
  val includeErrorReview: Boolean,
  val includeMockExam: Boolean,
  val totalMinutes: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamRescueScreen(
  uiState: StudyUiState,
  initialSubjectId: Long?,
  onBack: () -> Unit,
  onPinDayOneLessons: (List<Long>) -> Unit,
  onOpenMockExam: (Long) -> Unit,
  onExportRescuePdf: (title: String, lines: List<String>) -> Unit,
) {
  BackHandler(onBack = onBack)

  val defaultSubjectId =
    initialSubjectId
      ?: uiState.upcomingExams.firstOrNull()?.subject?.id
      ?: uiState.subjects.maxByOrNull { it.pendingCount }?.subject?.id

  var selectedSubjectId by remember(defaultSubjectId) { mutableStateOf(defaultSubjectId) }
  val selectedGroup: SubjectWithLessons? =
    uiState.subjects.firstOrNull { it.subject.id == selectedSubjectId } ?: uiState.subjects.firstOrNull()

  val suggestedDays = selectedGroup?.subject?.daysUntilExam()?.coerceIn(1, 21) ?: 7
  var daysLeft by remember(selectedGroup?.subject?.id) { mutableIntStateOf(suggestedDays) }
  var hoursPerDay by remember { mutableIntStateOf(2) }

  val rescuePlan: List<RescueDayPlan> =
    remember(selectedGroup, daysLeft, hoursPerDay) {
      buildRescuePlan(selectedGroup, daysLeft, hoursPerDay)
    }

  val accentColor =
    selectedGroup?.let { subjectColorForIndex(it.subject.colorIndex) } ?: CosmicVioletPrimary

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("منقذ الامتحانات الذكي", fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("rescue_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          actions = {
            if (selectedGroup != null && rescuePlan.isNotEmpty()) {
              IconButton(
                onClick = {
                  val lines =
                    rescuePlan.flatMap { day ->
                      listOf("${day.titleAr} (${day.totalMinutes} د)") +
                        day.lessons.map { "  - ${it.title} (${it.estimatedMinutes} د)" } +
                        (if (day.includeErrorReview) listOf("  * مراجعة دفتر الأخطاء") else emptyList()) +
                        (if (day.includeMockExam) listOf("  * بروفة امتحان شاملة") else emptyList())
                    }
                  onExportRescuePdf("خطة إنقاذ ${selectedGroup.subject.name}", lines)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "تصدير الخطة PDF", tint = CosmicCyan)
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (uiState.subjects.isEmpty()) {
            item {
              GlowingGlassCard(contentPadding = PaddingValues(24.dp)) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Filled.Bolt, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(40.dp))
                  Text("أضف موادك ودروسك أولاً ليبني المنقذ خطة الطوارئ!", style = MaterialTheme.typography.titleMedium)
                }
              }
            }
          } else {
            item {
              GlowingGlassCard(accentColor = accentColor) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text("اختر المادة لبناء خطة الإنقاذ:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    uiState.subjects.forEach { group ->
                      FilterChip(
                        selected = selectedGroup?.subject?.id == group.subject.id,
                        onClick = { selectedSubjectId = group.subject.id },
                        label = { Text("${group.subject.name} (${group.pendingCount})") },
                      )
                    }
                  }

                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperStatBox(
                      label = "الأيام المتبقية",
                      valueText = "$daysLeft يوم",
                      onMinus = { if (daysLeft > 1) daysLeft-- },
                      onPlus = { if (daysLeft < 21) daysLeft++ },
                      modifier = Modifier.weight(1f),
                    )
                    StepperStatBox(
                      label = "ساعات يومياً",
                      valueText = "$hoursPerDay س",
                      onMinus = { if (hoursPerDay > 1) hoursPerDay-- },
                      onPlus = { if (hoursPerDay < 8) hoursPerDay++ },
                      modifier = Modifier.weight(1f),
                    )
                  }

                  if (selectedGroup != null) {
                    val dayOneIds = rescuePlan.firstOrNull()?.lessons?.map { it.id }.orEmpty()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      CosmicGradientButton(
                        text = "ثبّت اليوم الأول في خطتي",
                        icon = Icons.Filled.PushPin,
                        enabled = dayOneIds.isNotEmpty(),
                        colors = listOf(CosmicVioletPrimary, CosmicMagenta),
                        onClick = { onPinDayOneLessons(dayOneIds) },
                        modifier = Modifier.weight(1f).testTag("pin_rescue_day_one_button"),
                      )
                      if (selectedGroup.filesCount > 0) {
                        Button(onClick = { onOpenMockExam(selectedGroup.subject.id) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(48.dp)) {
                          Text("بروفة", maxLines = 1)
                        }
                      }
                    }
                  }
                }
              }
            }

            if (selectedGroup != null && selectedGroup.pendingCount == 0 && selectedGroup.unresolvedErrorsCount == 0) {
              item {
                GlowingGlassCard(accentColor = DoneEmerald) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DoneEmerald)
                    Text(
                      text = "رائع! لا توجد دروس متراكمة أو أخطاء معلقة في ${selectedGroup.subject.name}. ابدأ بروفة امتحان شاملة!",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            } else {
              itemsIndexed(rescuePlan) { _, dayPlan ->
                GlowingGlassCard(
                  accentColor = if (dayPlan.dayNumber == 1) accentColor else null,
                  contentPadding = PaddingValues(14.dp),
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accentColor))
                        Text(text = dayPlan.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      }
                      Text(
                        text = formatDurationMinutes(dayPlan.totalMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = CosmicCyan,
                        fontWeight = FontWeight.Bold,
                      )
                    }

                    if (dayPlan.lessons.isEmpty()) {
                      Text("يوم للمراجعة النهائية وحل الأسئلة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                      dayPlan.lessons.forEach { lesson ->
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                          shape = RoundedCornerShape(10.dp),
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Text("• ${lesson.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("${lesson.estimatedMinutes} د", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          }
                        }
                      }
                    }

                    if (dayPlan.includeErrorReview) {
                      Surface(color = UrgentCoralBg, shape = RoundedCornerShape(10.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = UrgentCoral, modifier = Modifier.size(16.dp))
                          Text(
                            text = "مراجعة دفتر الأخطاء (${selectedGroup?.unresolvedErrorsCount ?: 0} خطأ)",
                            style = MaterialTheme.typography.labelMedium,
                            color = UrgentCoral,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                      }
                    }

                    if (dayPlan.includeMockExam) {
                      Surface(color = accentColor.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(Icons.Filled.Bolt, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                          Text("بروفة امتحان شاملة بمؤقت للتثبيت النهائي", style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          item { Spacer(Modifier.height(40.dp)) }
        }
      }
    }
  }
}

@Composable
private fun StepperStatBox(
  label: String,
  valueText: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMinus, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
        }
        Text(valueText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        IconButton(onClick = onPlus, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Add, contentDescription = "زيادة")
        }
      }
    }
  }
}

private fun buildRescuePlan(
  group: SubjectWithLessons?,
  daysLeft: Int,
  hoursPerDay: Int,
): List<RescueDayPlan> {
  if (group == null) return emptyList()
  val safeDays = daysLeft.coerceIn(1, 21)
  val pending =
    group.lessons
      .filter { it.status != LessonStatus.DONE }
      .sortedWith(
        compareByDescending<LessonEntity> { if (it.isPinnedToday) 1 else 0 }
          .thenByDescending { it.priority.weight }
          .thenByDescending { if (it.needsReview) 1 else 0 }
          .thenBy { it.createdAt }
      )

  val lessonDaysCount = if (safeDays >= 3 && pending.isNotEmpty()) safeDays - 1 else safeDays
  val buckets = Array(safeDays) { mutableListOf<LessonEntity>() }
  val bucketMinutes = IntArray(safeDays)
  val dailyBudget = hoursPerDay * 60

  pending.forEach { lesson ->
    val targetIdx =
      (0 until lessonDaysCount).minByOrNull { idx ->
        val load = bucketMinutes[idx]
        if (load + lesson.estimatedMinutes <= dailyBudget) load else load + 1000
      } ?: 0
    buckets[targetIdx].add(lesson)
    bucketMinutes[targetIdx] += lesson.estimatedMinutes
  }

  val hasErrors = group.unresolvedErrorsCount > 0
  return (0 until safeDays).map { idx ->
    val isLastDay = idx == safeDays - 1
    val lessonsForDay = buckets[idx]
    val includeErrors = hasErrors && (isLastDay || (safeDays == 1))
    val includeMock = isLastDay || (safeDays >= 5 && idx == safeDays / 2)
    val extraMinutes = (if (includeErrors) 25 else 0) + (if (includeMock) 30 else 0)
    RescueDayPlan(
      dayNumber = idx + 1,
      titleAr =
        when {
          idx == 0 -> "اليوم 1 (ابدأ فوراً)"
          isLastDay && safeDays >= 2 -> "اليوم ${idx + 1} (المراجعة والبروفة)"
          else -> "اليوم ${idx + 1}"
        },
      lessons = lessonsForDay,
      includeErrorReview = includeErrors,
      includeMockExam = includeMock,
      totalMinutes = lessonsForDay.sumOf { it.estimatedMinutes } + extraMinutes,
    )
  }
}
