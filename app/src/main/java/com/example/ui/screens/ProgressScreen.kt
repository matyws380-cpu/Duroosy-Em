package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.DailyCompletionStat
import com.example.ui.StudyUiState
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.formatPercent
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald

@Composable
fun ProgressScreen(
  uiState: StudyUiState,
  onSelectSubject: (Long) -> Unit,
  onOpenAchievements: () -> Unit,
  onOpenGradeCalculator: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedPeriod by remember { mutableIntStateOf(0) } // 0 = الأسبوع, 1 = الكل

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "إحصائيات المذاكرة والأداء",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
              selected = selectedPeriod == 0,
              onClick = { selectedPeriod = 0 },
              label = { Text("هذا الأسبوع") },
            )
            FilterChip(
              selected = selectedPeriod == 1,
              onClick = { selectedPeriod = 1 },
              label = { Text("الإجمالي") },
            )
          }
        }
      }

      // Summary Hero Card with Completion Ring
      item {
        GlowingGlassCard(accentColor = CosmicVioletPrimary) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("الإتقان العام للمنهج", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "أنجزت ${uiState.doneLessonsCount} من أصل ${uiState.totalLessonsCount} درس",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
                Text(
                  text = "سلسلة ${uiState.currentStreakDays} يوم • ${uiState.xpPoints} XP",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = CosmicGold,
                )
              }
            }
            CompletionRing(
              progress = uiState.overallCompletionFraction,
              ringSize = 90.dp,
              strokeWidth = 9.dp,
              activeColor = CosmicCyan,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "${formatPercent(uiState.overallCompletionFraction)}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }

      // 4 KPI Cards
      item {
        val displayedMinutes =
          if (selectedPeriod == 0) uiState.weeklyStats.sumOf { it.studyMinutes }
          else maxOf(uiState.totalStudySessionMinutes, uiState.totalDoneMinutes)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard(
              title = "ساعات المذاكرة",
              value = formatDurationMinutes(displayedMinutes),
              icon = Icons.Filled.Schedule,
              accent = CosmicCyan,
              modifier = Modifier.weight(1f),
            )
            StatMiniCard(
              title = "الدروس المنجزة",
              value =
                if (selectedPeriod == 0) "${uiState.weeklyStats.sumOf { it.count }} دروس"
                else "${uiState.doneLessonsCount} درس",
              icon = Icons.Filled.MenuBook,
              accent = DoneEmerald,
              modifier = Modifier.weight(1f),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard(
              title = "متوسط الامتحانات",
              value = if (uiState.allExamAttempts.isEmpty()) "—" else "${uiState.averageExamScore}%",
              icon = Icons.Filled.Quiz,
              accent = CosmicMagenta,
              modifier = Modifier.weight(1f),
            )
            StatMiniCard(
              title = "المستوى الحالي",
              value = "المستوى ${uiState.studentLevel}",
              icon = Icons.Filled.EmojiEvents,
              accent = CosmicGold,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Smooth Neon Curve Area Chart
      item {
        GlowingGlassCard(accentColor = CosmicMagenta) {
          Text(
            text = "منحنى المذاكرة خلال 7 أيام (دقيقة)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(14.dp))
          StudyHoursAreaChart(stats = uiState.weeklyStats, modifier = Modifier.fillMaxWidth().height(150.dp))
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            uiState.weeklyStats.forEach { stat ->
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "${stat.studyMinutes}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (stat.isToday) CosmicCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = stat.labelAr,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (stat.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Action Shortcuts
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          CosmicGradientButton(
            text = "الإنجازات والأوسمة",
            icon = Icons.Filled.EmojiEvents,
            onClick = onOpenAchievements,
            modifier = Modifier.weight(1f).testTag("progress_open_achievements"),
          )
          OutlinedButton(
            onClick = onOpenGradeCalculator,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("progress_open_gpa"),
          ) {
            Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("حاسبة المجموع")
          }
        }
      }

      // Subject Distribution Breakdown
      if (uiState.subjects.isNotEmpty()) {
        item {
          Text(
            text = "توزيع التقدم حسب المواد",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(uiState.subjects, key = { it.subject.id }) { group ->
          val accent = subjectColorForIndex(group.subject.colorIndex)
          GlowingGlassCard(
            accentColor = accent,
            onClick = { onSelectSubject(group.subject.id) },
            contentPadding = PaddingValues(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(group.subject.name, fontWeight = FontWeight.Bold)
              Text(
                text = "${group.doneCount}/${group.totalCount} (${formatPercent(group.progressFraction)}%)",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { group.progressFraction },
              color = accent,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatMiniCard(
  title: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  GlowingGlassCard(accentColor = accent, modifier = modifier, contentPadding = PaddingValues(14.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(6.dp))
    Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
  }
}

@Composable
private fun StudyHoursAreaChart(
  stats: List<DailyCompletionStat>,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    if (stats.isEmpty()) return@Canvas
    val maxVal = maxOf(stats.maxOf { it.studyMinutes }, 30).toFloat()
    val w = size.width
    val h = size.height
    val stepX = if (stats.size > 1) w / (stats.size - 1) else w

    val points =
      stats.mapIndexed { idx, s ->
        val x = idx * stepX
        val y = h - (s.studyMinutes.toFloat() / maxVal) * (h * 0.82f) - (h * 0.1f)
        Offset(x, y)
      }

    val linePath = Path().apply {
      moveTo(points.first().x, points.first().y)
      for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val midX = (prev.x + curr.x) / 2f
        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
      }
    }

    val fillPath =
      Path().apply {
        addPath(linePath)
        lineTo(points.last().x, h)
        lineTo(points.first().x, h)
        close()
      }

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(CosmicVioletPrimary.copy(alpha = 0.45f), Color.Transparent)
        ),
    )
    drawPath(
      path = linePath,
      brush = Brush.horizontalGradient(listOf(CosmicVioletPrimary, CosmicMagenta, CosmicCyan)),
      style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
    )

    points.forEachIndexed { idx, pt ->
      drawCircle(
        color = if (idx == points.lastIndex) CosmicCyan else CosmicMagenta,
        radius = 5.dp.toPx(),
        center = pt,
      )
    }
  }
}
