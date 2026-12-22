package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LessonEntity
import com.example.data.LessonWithSubject
import com.example.data.SubjectWithLessons
import com.example.ui.AppOverlayRoute
import com.example.ui.BottomTab
import com.example.ui.NextBestAction
import com.example.ui.StudyUiState
import com.example.ui.components.BentoSpotlightCard
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.HeroCommandBanner
import com.example.ui.components.HeroStatPill
import com.example.ui.components.QuickActionChipCard
import com.example.ui.components.StaggeredSectionEntrance
import com.example.ui.components.StudentAvatarBadge
import java.util.Calendar
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.formatExamCountdown
import com.example.ui.components.formatPercent
import com.example.ui.components.subjectColorForIndex
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.LocalCosmicColors
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg

private data class PresetSubjectTemplate(val name: String, val colorIndex: Int, val iconKey: String)

private val PresetSubjectTemplates =
  listOf(
    PresetSubjectTemplate("الفيزياء", 0, "science"),
    PresetSubjectTemplate("الرياضيات", 1, "calculate"),
    PresetSubjectTemplate("الكيمياء", 2, "biotech"),
    PresetSubjectTemplate("اللغة العربية", 3, "menu_book"),
    PresetSubjectTemplate("اللغة الإنجليزية", 4, "translate"),
    PresetSubjectTemplate("التاريخ المصري", 5, "history_edu"),
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  uiState: StudyUiState,
  onSelectSubject: (Long) -> Unit,
  onAddSubjectClick: () -> Unit,
  onAddPresetSubject: (name: String, colorIndex: Int, iconKey: String) -> Unit,
  onStartFocus: (LessonWithSubject) -> Unit,
  onMarkLessonDone: (LessonEntity) -> Unit,
  onOpenExamRescue: () -> Unit,
  onNavigateTab: (BottomTab) -> Unit,
  onNavigateOverlay: (AppOverlayRoute) -> Unit,
  onOpenSubjectVideos: (Long) -> Unit,
  onOpenAchievements: () -> Unit,
  onOpenNotifications: () -> Unit = {},
  onExecuteNextBestAction: (NextBestAction) -> Unit = {},
  onContinueCurriculumLesson: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val cosmic = LocalCosmicColors.current
  val hiddenSections = uiState.preferences.homeHiddenSectionsSet
  val goal = uiState.preferences.dailyLessonGoal.coerceAtLeast(1)
  val todayProgress = (uiState.todayCompletedCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

  BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isTabletWide = maxWidth >= 680.dp
    LazyColumn(
      modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 100.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // 1. Compact Header
      item {
        StaggeredSectionEntrance(0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              StudentAvatarBadge(
                studentName = uiState.preferences.studentName,
                modifier = Modifier.minimumInteractiveComponentSize().size(44.dp).clickable { onNavigateOverlay(AppOverlayRoute.SETTINGS) },
              )
              Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val greetingPrefix =
                  when (hour) {
                    in 5..11 -> "صباح الخير"
                    in 12..16 -> "نهارك سعيد"
                    in 17..22 -> "مساء الخير"
                    else -> "مذاكرة موفقة"
                  }
                Text(
                  text = "$greetingPrefix، ${uiState.preferences.studentName}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "الصف الثاني الثانوي • البكالوريا المصرية 2026–2027",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("home_notifications_button"),
              ) {
                BadgedBox(
                  badge = {
                    if (uiState.unreadNotificationsCount > 0) {
                      Badge { Text("${uiState.unreadNotificationsCount}") }
                    }
                  }
                ) {
                  Icon(
                    Icons.Filled.Notifications,
                    contentDescription = "الإشعارات والتنبيهات",
                    tint = MaterialTheme.colorScheme.onBackground,
                  )
                }
              }
              Surface(
                onClick = onOpenAchievements,
                shape = RoundedCornerShape(50),
                color = CosmicGold.copy(alpha = if (cosmic.isDark) 0.22f else 0.16f),
                border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.55f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = if (cosmic.isDark) CosmicGold else Color(0xFFB45309), modifier = Modifier.size(14.dp))
                  Text(
                    "م.${uiState.studentLevel}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (cosmic.isDark) CosmicGold else Color(0xFF92400E),
                  )
                }
              }
            }
          }
        }
      }

      // 1b. Quick resume banner for last opened curriculum lesson
      uiState.lastOpenedCurriculumLessonId?.let { lastLessonId ->
        item(key = "home_continue_curriculum") {
          GlowingGlassCard(
            accentColor = CosmicCyan,
            onClick = { onContinueCurriculumLesson(lastLessonId) },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().testTag("home_continue_curriculum_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Filled.MenuBook,
                contentDescription = null,
                tint = CosmicCyan,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "استكمل المذاكرة من حيث توقفت",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "افتح آخر درس تصفحته في المنهج الرسمي",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "متابعة",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = CosmicCyan,
              )
            }
          }
        }
      }

      // 2. Flagship Atmospheric Hero Command Banner (Dorry + Orbital Glow + Live Pills + Goal Ring)
      item {
        val nearestExamDays = uiState.upcomingExams.firstOrNull()?.subject?.daysUntilExam()
        val dorryExpr =
          when {
            uiState.todayCompletedCount >= goal -> DorryExpression.CELEBRATING
            nearestExamDays != null && nearestExamDays in 0..3 -> DorryExpression.WARNING
            uiState.dueFlashcardsCount > 0 -> DorryExpression.THINKING
            uiState.backlogLessonsCount > 0 -> DorryExpression.ENCOURAGING
            else -> DorryExpression.HAPPY
          }
        val nba = uiState.nextBestAction
        val showNba = "next_action" !in hiddenSections
        StaggeredSectionEntrance(1) {
          HeroCommandBanner(
            onClick = { onNavigateTab(BottomTab.TODAY) },
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("home_dorry_tip_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
              ) {
                DorryMascot(expression = dorryExpr, size = 54.dp)
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = CosmicGold.copy(alpha = 0.24f),
                  border = BorderStroke(0.75.dp, CosmicGold.copy(alpha = 0.55f)),
                ) {
                  Text(
                    text = "رفيقك في البكالوريا • 2026–2027",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CosmicGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                  )
                }
                Text(
                  text = if (showNba) nba.titleAr else stringResource(R.string.hero_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              CompletionRing(
                progress = todayProgress,
                ringSize = 64.dp,
                strokeWidth = 7.dp,
                activeColor = CosmicGold,
                trackColor = Color.White.copy(alpha = 0.20f),
              ) {
                Text(
                  "${formatPercent(todayProgress)}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                )
              }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              HeroStatPill(
                text = "اليوم ${uiState.todayCompletedCount}/$goal",
                icon = Icons.Filled.TaskAlt,
                accentColor = CosmicEmerald,
              )
              HeroStatPill(
                text = "تركيز ${formatDurationMinutes(uiState.todayFocusMinutes)}",
                icon = Icons.Filled.Schedule,
                accentColor = CosmicCyan,
              )
              HeroStatPill(
                text = "متراكم ${uiState.backlogLessonsCount}",
                icon = Icons.Filled.Bookmark,
                accentColor = CosmicGold,
              )
            }
            if (showNba || uiState.priorityCatchUpLessons.isNotEmpty() || uiState.pendingLessons.isNotEmpty()) {
              Spacer(Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (showNba) {
                  CosmicGradientButton(
                    text = nba.ctaLabelAr,
                    onClick = { onExecuteNextBestAction(nba) },
                    colors = listOf(Color(0xFF2563EB), Color(0xFF06B6D4)),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("home_next_best_action_cta"),
                  )
                }
                if (uiState.pendingLessons.isNotEmpty()) {
                  Surface(
                    onClick = onOpenExamRescue,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                    modifier = Modifier.height(44.dp).testTag("home_exam_rescue_btn"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        tint = CosmicGold,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        "إنقاذ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 3. Compact Quick Tools Grid immediately visible above the fold
      if ("tools_grid" !in hiddenSections) {
        item {
          StaggeredSectionEntrance(2) {
            HomeToolsGridSection(
              uiState = uiState,
              onSelectSubject = onSelectSubject,
              onAddSubjectClick = onAddSubjectClick,
              onOpenSubjectVideos = onOpenSubjectVideos,
              onNavigateTab = onNavigateTab,
              onNavigateOverlay = onNavigateOverlay,
            )
          }
        }
      }

      // 4. Compact Upcoming Exams Strip
      if ("upcoming_exams" !in hiddenSections && uiState.upcomingExams.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              "الامتحانات القادمة",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(uiState.upcomingExams, key = { it.subject.id }) { group ->
                val days = group.subject.daysUntilExam() ?: 0
                val isUrgent = days <= 5
                val color = subjectColorForIndex(group.subject.colorIndex)
                Surface(
                  onClick = { onSelectSubject(group.subject.id) },
                  shape = RoundedCornerShape(14.dp),
                  color = if (isUrgent) UrgentCoralBg.copy(alpha = if (cosmic.isDark) 0.22f else 0.9f) else cosmic.glassSurface,
                  border = BorderStroke(1.dp, if (isUrgent) UrgentCoral else color.copy(alpha = 0.45f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = if (isUrgent) Icons.Filled.WarningAmber else Icons.Filled.EventNote,
                      contentDescription = null,
                      tint = if (isUrgent) UrgentCoral else color,
                      modifier = Modifier.size(16.dp),
                    )
                    Column {
                      Text(
                        group.subject.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        formatExamCountdown(days),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUrgent) UrgentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 5. Compact Subjects Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            stringResource(R.string.subjects_section_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          TextButton(onClick = onAddSubjectClick, modifier = Modifier.testTag("header_add_subject_btn")) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(3.dp))
            Text(stringResource(R.string.add_subject_btn), style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // 6. Slim empty subjects strip with direct CTA to the full official curriculum
      if (uiState.subjects.isEmpty()) {
        item {
          GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.empty_subjects_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "أضف موادك لخطة المذاكرة أو تصفّح الـ 13 مادة الرسمية فوراً:",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                onClick = { onNavigateOverlay(AppOverlayRoute.CURRICULUM_BROWSER) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                  Text("المنهج", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
              }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(PresetSubjectTemplates, key = { it.name }) { preset ->
                OutlinedButton(
                  onClick = { onAddPresetSubject(preset.name, preset.colorIndex, preset.iconKey) },
                  shape = RoundedCornerShape(50),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(3.dp))
                  Text(preset.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
              }
            }
          }
        }
      } else if (isTabletWide) {
        val rows = uiState.subjects.chunked(2)
        items(rows, key = { row -> row.joinToString("-") { it.subject.id.toString() } }) { pair ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { group ->
              Box(modifier = Modifier.weight(1f)) {
                SubjectCard(
                  group = group,
                  onClick = { onSelectSubject(group.subject.id) },
                  onOpenVideos = { onOpenSubjectVideos(group.subject.id) },
                )
              }
            }
            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
          }
        }
      } else {
        items(uiState.subjects, key = { it.subject.id }) { group ->
          SubjectCard(
            group = group,
            onClick = { onSelectSubject(group.subject.id) },
            onOpenVideos = { onOpenSubjectVideos(group.subject.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun HomeToolsGridSection(
  uiState: StudyUiState,
  onSelectSubject: (Long) -> Unit,
  onAddSubjectClick: () -> Unit,
  onOpenSubjectVideos: (Long) -> Unit,
  onNavigateTab: (BottomTab) -> Unit,
  onNavigateOverlay: (AppOverlayRoute) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        "أدوات التفوق السريعة",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        "13 مادة • 114 درساً",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    val firstSubjectId = uiState.subjects.firstOrNull()?.subject?.id ?: 0L

    // Row 1: Primary Bento Spotlights (bold gradients, live verified counts)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BentoSpotlightCard(
        title = "مناهج البكالوريا",
        subtitle = "13 مادة • 114 درساً",
        icon = Icons.Filled.MenuBook,
        gradientColors = listOf(Color(0xFF0A2A66), Color(0xFF1247A8), Color(0xFF0284C7)),
        badgeText = "2026–2027",
        badgeColor = CosmicGold,
        onClick = { onNavigateOverlay(AppOverlayRoute.CURRICULUM_BROWSER) },
        modifier = Modifier.weight(1f),
        testTag = "tile_curriculum_2026",
      )
      BentoSpotlightCard(
        title = "دُرّي AI الذكي",
        subtitle = "11 أسلوب شرح • 24/7",
        icon = Icons.Filled.AutoAwesome,
        gradientColors = listOf(Color(0xFF071B3A), Color(0xFF1E3A8A), Color(0xFF2563EB)),
        badgeText = "AI",
        badgeColor = CosmicCyan,
        onClick = { onNavigateTab(BottomTab.TUTOR) },
        modifier = Modifier.weight(1f),
        testTag = "tile_ai_tutor",
      )
    }

    // Row 2: Secondary Bento Spotlights
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BentoSpotlightCard(
        title = "مكتبة الكتب PDF",
        subtitle = "68 كتاباً رسمياً • أوفلاين",
        icon = Icons.Filled.PictureAsPdf,
        gradientColors = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF0D9488)),
        badgeText = "رسمي",
        badgeColor = Color(0xFFD1FAE5),
        onClick = { onNavigateOverlay(AppOverlayRoute.PDF_LIBRARY) },
        modifier = Modifier.weight(1f),
        testTag = "tile_pdf_library",
      )
      BentoSpotlightCard(
        title = "الامتحانات والأخطاء",
        subtitle = "853 سؤالاً وتصحيح فوري",
        icon = Icons.Filled.Quiz,
        gradientColors = listOf(Color(0xFF1D4ED8), Color(0xFF0F3F96), Color(0xFFB45309)),
        badgeText = if (uiState.unresolvedErrorNotesCount > 0) "${uiState.unresolvedErrorNotesCount} خطأ" else "تدرّب",
        badgeColor = CosmicGold,
        onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_MOCK_EXAM) },
        modifier = Modifier.weight(1f),
        testTag = "tile_exams",
      )
    }

    // Row 3: Sleek horizontal fast-tools rail (zero vertical bloat, all tools 1 tap away)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item {
        QuickActionChipCard(
          title = "الفيديو",
          icon = Icons.Filled.OndemandVideo,
          accentColor = Color(0xFFEF4444),
          badgeText = "228",
          onClick = { onOpenSubjectVideos(firstSubjectId) },
          testTag = "tile_videos",
        )
      }
      item {
        QuickActionChipCard(
          title = "الجدول الذكي",
          icon = Icons.Filled.CalendarMonth,
          accentColor = Color(0xFF0284C7),
          badgeText = if (uiState.smartAutoSchedule.isNotEmpty()) "${uiState.smartAutoSchedule.size}ي" else null,
          onClick = { onNavigateTab(BottomTab.TODAY) },
          testTag = "tile_schedule",
        )
      }
      item {
        QuickActionChipCard(
          title = "المتراكم",
          icon = Icons.Filled.Bookmark,
          accentColor = Color(0xFFF59E0B),
          badgeText = if (uiState.backlogLessonsCount > 0) "${uiState.backlogLessonsCount}" else "0",
          onClick = { onNavigateTab(BottomTab.BACKLOG) },
          testTag = "tile_backlog",
        )
      }
      item {
        QuickActionChipCard(
          title = "المراجعة المتباعدة",
          icon = Icons.Filled.Style,
          accentColor = Color(0xFF2563EB),
          badgeText = if (uiState.dueFlashcardsCount > 0) "${uiState.dueFlashcardsCount}" else null,
          onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_FLASHCARDS) },
          testTag = "tile_spaced_rep",
        )
      }
      item {
        QuickActionChipCard(
          title = "المكتبة الخاصة",
          icon = Icons.Filled.Description,
          accentColor = Color(0xFF10B981),
          badgeText = if (uiState.allFiles.isNotEmpty()) "${uiState.allFiles.size}" else null,
          onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_AI_LIBRARY) },
          testTag = "tile_library",
        )
      }
      item {
        QuickActionChipCard(
          title = "المواد",
          icon = Icons.Filled.MenuBook,
          accentColor = Color(0xFF1247A8),
          badgeText = if (uiState.subjects.isNotEmpty()) "${uiState.subjects.size}" else null,
          onClick = { if (firstSubjectId > 0L) onSelectSubject(firstSubjectId) else onAddSubjectClick() },
          testTag = "tile_subjects",
        )
      }
      item {
        QuickActionChipCard(
          title = "مجتمع دروسي",
          icon = Icons.Filled.Forum,
          accentColor = Color(0xFF0A2A66),
          onClick = { onNavigateOverlay(AppOverlayRoute.COMMUNITY) },
          testTag = "tile_community",
        )
      }
      item {
        QuickActionChipCard(
          title = "مركز التحديثات",
          icon = Icons.Filled.SystemUpdate,
          accentColor = Color(0xFF0EA5E9),
          onClick = { onNavigateOverlay(AppOverlayRoute.UPDATE_CENTER) },
          testTag = "tile_update_center",
        )
      }
    }
  }
}

@Composable
private fun SubjectCard(
  group: SubjectWithLessons,
  onClick: () -> Unit,
  onOpenVideos: () -> Unit,
) {
  val subject = group.subject
  val accentColor = subjectColorForIndex(subject.colorIndex)
  val examDays = subject.daysUntilExam()

  GlowingGlassCard(
    accentColor = accentColor,
    onClick = onClick,
    contentPadding = PaddingValues(14.dp),
    modifier = Modifier.testTag("subject_card_${subject.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(50.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.68f)))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(subjectIconForKey(subject.iconKey), contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(subject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          val meta =
            buildString {
              append("${group.doneCount} منجز • ${group.pendingCount} متبقي")
              if (examDays != null && examDays >= 0) append(" • ${formatExamCountdown(examDays)}")
            }
          Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(
          onClick = onOpenVideos,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Surface(shape = CircleShape, color = UrgentCoral.copy(alpha = 0.16f)) {
            Icon(Icons.Filled.OndemandVideo, contentDescription = "فيديوهات المادة", tint = UrgentCoral, modifier = Modifier.padding(8.dp).size(18.dp))
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = accentColor.copy(alpha = 0.16f),
          border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.4f)),
        ) {
          Text(
            "${formatPercent(group.progressFraction)}%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }
    }
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
      progress = { group.progressFraction },
      color = accentColor,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
    )
  }
}
