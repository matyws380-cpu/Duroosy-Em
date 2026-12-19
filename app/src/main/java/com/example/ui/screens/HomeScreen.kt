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
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SystemUpdate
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
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.StaggeredSectionEntrance
import com.example.ui.components.StudentAvatarBadge
import java.util.Calendar
import com.example.ui.components.StudioTileItem
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.formatExamCountdown
import com.example.ui.components.formatPercent
import com.example.ui.components.subjectColorForIndex
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.CosmicCyan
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
                modifier = Modifier.size(38.dp).clickable { onNavigateOverlay(AppOverlayRoute.SETTINGS) },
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

      // 2. Unified Compact Hero Command Card (Dorry + Goal Ring + Next Best Action in one sleek card)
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
          GlowingGlassCard(
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onNavigateTab(BottomTab.TODAY) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.testTag("home_dorry_tip_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DorryMascot(expression = dorryExpr, size = 44.dp)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = if (showNba) nba.titleAr else stringResource(R.string.hero_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "اليوم ${uiState.todayCompletedCount}/$goal • تركيز ${formatDurationMinutes(uiState.todayFocusMinutes)} • متراكم ${uiState.backlogLessonsCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              CompletionRing(
                progress = todayProgress,
                ringSize = 54.dp,
                strokeWidth = 6.dp,
                activeColor = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  "${formatPercent(todayProgress)}%",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
            if (showNba || uiState.priorityCatchUpLessons.isNotEmpty()) {
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (showNba) {
                  CosmicGradientButton(
                    text = nba.ctaLabelAr,
                    onClick = { onExecuteNextBestAction(nba) },
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier.weight(1f).height(40.dp).testTag("home_next_best_action_cta"),
                  )
                }
                if (uiState.pendingLessons.isNotEmpty()) {
                  Surface(
                    onClick = onOpenExamRescue,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.height(40.dp).testTag("home_exam_rescue_btn"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        "إنقاذ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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

      // 6. Slim, non-intrusive empty subjects strip instead of a giant middle box
      if (uiState.subjects.isEmpty()) {
        item {
          GlowingGlassCard(contentPadding = PaddingValues(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.empty_subjects_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "أضف مادة بسرعة بنقرة واحدة:",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                onClick = onAddSubjectClick,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                  Text("مادة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
              }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(PresetSubjectTemplates, key = { it.name }) { preset ->
                OutlinedButton(
                  onClick = { onAddPresetSubject(preset.name, preset.colorIndex, preset.iconKey) },
                  shape = RoundedCornerShape(50),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.height(34.dp),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(13.dp))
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
  Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
    Text(
      "أدوات التفوق السريعة",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    val firstSubjectId = uiState.subjects.firstOrNull()?.subject?.id ?: 0L
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "مناهج البكالوريا",
          subtitle = "2026–2027 • كل المسارات",
          icon = Icons.Filled.MenuBook,
          gradientColors = listOf(Color(0xFF0F3F96), Color(0xFF06B6D4)),
          badgeText = "13 مادة",
          onClick = { onNavigateOverlay(AppOverlayRoute.CURRICULUM_BROWSER) },
          modifier = Modifier.weight(1f),
          testTag = "tile_curriculum_2026",
        )
        StudioTileItem(
          title = "مكتبة الكتب PDF",
          subtitle = "قارئ ليلي + أوفلاين",
          icon = Icons.Filled.PictureAsPdf,
          gradientColors = listOf(Color(0xFF059669), Color(0xFF14B8A6)),
          badgeText = "رسمي",
          onClick = { onNavigateOverlay(AppOverlayRoute.PDF_LIBRARY) },
          modifier = Modifier.weight(1f),
          testTag = "tile_pdf_library",
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "المواد",
          subtitle = "${uiState.subjects.size} مادة دراسية",
          icon = Icons.Filled.MenuBook,
          gradientColors = listOf(Color(0xFF1247A8), Color(0xFF2B6CE0)),
          badgeText = if (uiState.subjects.isNotEmpty()) "${uiState.subjects.size}" else null,
          onClick = { if (firstSubjectId > 0L) onSelectSubject(firstSubjectId) else onAddSubjectClick() },
          modifier = Modifier.weight(1f),
          testTag = "tile_subjects",
        )
        StudioTileItem(
          title = "الدروس والفيديو",
          subtitle = "قنوات ومنصات مجانية",
          icon = Icons.Filled.OndemandVideo,
          gradientColors = listOf(Color(0xFFEF4444), Color(0xFFF97316)),
          badgeText = "تشغيل",
          onClick = { onOpenSubjectVideos(firstSubjectId) },
          modifier = Modifier.weight(1f),
          testTag = "tile_videos",
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "المتراكم",
          subtitle = "${uiState.backlogLessonsCount} درس مؤجل",
          icon = Icons.Filled.Bookmark,
          gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFFB923C)),
          badgeText = if (uiState.backlogLessonsCount > 0) "${uiState.backlogLessonsCount}" else "صفر",
          onClick = { onNavigateTab(BottomTab.BACKLOG) },
          modifier = Modifier.weight(1f),
          testTag = "tile_backlog",
        )
        StudioTileItem(
          title = "الجدول الذكي",
          subtitle = "${uiState.smartAutoSchedule.size} أيام موزعة",
          icon = Icons.Filled.CalendarMonth,
          gradientColors = listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)),
          onClick = { onNavigateTab(BottomTab.TODAY) },
          modifier = Modifier.weight(1f),
          testTag = "tile_schedule",
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "المكتبة والـ PDF",
          subtitle = "${uiState.allFiles.size} ملزمة وكتاب",
          icon = Icons.Filled.Description,
          gradientColors = listOf(Color(0xFF10B981), Color(0xFF059669)),
          onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_AI_LIBRARY) },
          modifier = Modifier.weight(1f),
          testTag = "tile_library",
        )
        StudioTileItem(
          title = "المدرس الذكي",
          subtitle = "اسأل وحل المسائل",
          icon = Icons.Filled.AutoAwesome,
          gradientColors = listOf(Color(0xFF071B3A), Color(0xFF1247A8)),
          badgeText = "AI",
          onClick = { onNavigateTab(BottomTab.TUTOR) },
          modifier = Modifier.weight(1f),
          testTag = "tile_ai_tutor",
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "المراجعة المتباعدة",
          subtitle = "${uiState.dueFlashcardsCount} بطاقة مستحقة",
          icon = Icons.Filled.Style,
          gradientColors = listOf(Color(0xFF0F3F96), Color(0xFF38BDF8)),
          badgeText = if (uiState.dueFlashcardsCount > 0) "${uiState.dueFlashcardsCount}" else null,
          onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_FLASHCARDS) },
          modifier = Modifier.weight(1f),
          testTag = "tile_spaced_rep",
        )
        StudioTileItem(
          title = "الامتحانات والأخطاء",
          subtitle = "${uiState.unresolvedErrorNotesCount} خطأ للمراجعة",
          icon = Icons.Filled.Quiz,
          gradientColors = listOf(Color(0xFF1D4ED8), Color(0xFFE5B64B)),
          onClick = { onNavigateOverlay(AppOverlayRoute.GLOBAL_MOCK_EXAM) },
          modifier = Modifier.weight(1f),
          testTag = "tile_exams",
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioTileItem(
          title = "مجتمع دروسي",
          subtitle = "رأيك يطوّرنا",
          icon = Icons.Filled.Forum,
          gradientColors = listOf(Color(0xFF0A2A66), Color(0xFF2563EB)),
          onClick = { onNavigateOverlay(AppOverlayRoute.COMMUNITY) },
          modifier = Modifier.weight(1f),
          testTag = "tile_community",
        )
        StudioTileItem(
          title = "مركز التحديثات",
          subtitle = "الإصدار والتحقق الآمن",
          icon = Icons.Filled.SystemUpdate,
          gradientColors = listOf(Color(0xFF0284C7), Color(0xFF1247A8)),
          onClick = { onNavigateOverlay(AppOverlayRoute.UPDATE_CENTER) },
          modifier = Modifier.weight(1f),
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
            Modifier.size(46.dp)
              .clip(RoundedCornerShape(15.dp))
              .background(Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.7f)))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(subjectIconForKey(subject.iconKey), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(subject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          val meta =
            buildString {
              append("${group.doneCount} منجز • ${group.pendingCount} متبقي")
              if (examDays != null && examDays >= 0) append(" • ${formatExamCountdown(examDays)}")
            }
          Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(onClick = onOpenVideos, shape = CircleShape, color = UrgentCoral.copy(alpha = 0.16f)) {
          Icon(Icons.Filled.OndemandVideo, contentDescription = "فيديوهات المادة", tint = UrgentCoral, modifier = Modifier.padding(8.dp).size(18.dp))
        }
        Text("${formatPercent(group.progressFraction)}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accentColor)
      }
    }
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
      progress = { group.progressFraction },
      color = accentColor,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
    )
  }
}
