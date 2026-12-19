package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PsychologyAlt
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.theme.LocalCosmicColors

@Composable
private fun DrawerSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
  )
}

@Composable
private fun DrawerMenuItem(
  label: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  badgeCount: Int = 0,
  testTag: String? = null,
) {
  NavigationDrawerItem(
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    selected = false,
    icon = {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
      }
    },
    badge = {
      if (badgeCount > 0) {
        Badge(containerColor = accent, contentColor = Color.White) { Text("$badgeCount") }
      }
    },
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    colors =
      NavigationDrawerItemDefaults.colors(
        unselectedContainerColor = Color.Transparent,
        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
      ),
    modifier =
      Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  )
}

@Composable
fun DuroosyDrawerContent(
  uiState: StudyUiState,
  onOpenNotifications: () -> Unit,
  onOpenOverlay: (AppOverlayRoute) -> Unit,
  onOpenExamRescue: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val primary = scheme.primary
  val tertiary = scheme.tertiary
  val secondary = scheme.secondary

  ModalDrawerSheet(
    drawerContainerColor = scheme.surface,
    drawerContentColor = scheme.onSurface,
  ) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.linearGradient(
                listOf(
                  primary,
                  primary.copy(alpha = 0.85f),
                  tertiary,
                )
              )
            )
            .padding(horizontal = 18.dp, vertical = 20.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DorryMascot(expression = DorryExpression.WELCOME, size = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "دروسي • Duroosy 5.0",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
              )
              Text(
                text = uiState.preferences.bacTrack.labelAr,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
              )
            }
          }
          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StudentAvatarBadge(uiState.preferences.studentName)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = uiState.preferences.studentName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "المستوى ${uiState.studentLevel} • ${uiState.xpPoints} XP",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.9f),
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      DrawerSectionLabel("الدراسة والتنظيم")
      DrawerMenuItem(
        label = "مناهج البكالوريا 2026–2027",
        icon = Icons.Filled.MenuBook,
        accent = primary,
        onClick = { onOpenOverlay(AppOverlayRoute.CURRICULUM_BROWSER) },
        testTag = "drawer_curriculum_item",
      )
      DrawerMenuItem(
        label = "مكتبة الكتب والملفات PDF",
        icon = Icons.Filled.PictureAsPdf,
        accent = Color(0xFF06B6D4),
        onClick = { onOpenOverlay(AppOverlayRoute.PDF_LIBRARY) },
        testTag = "drawer_pdf_library_item",
      )
      DrawerMenuItem(
        label = "الإشعارات والتنبيهات",
        icon = Icons.Filled.Notifications,
        accent = primary,
        badgeCount = uiState.unreadNotificationsCount,
        onClick = onOpenNotifications,
      )
      DrawerMenuItem(
        label = "الإنجازات والشارات",
        icon = Icons.Filled.EmojiEvents,
        accent = secondary,
        onClick = { onOpenOverlay(AppOverlayRoute.ACHIEVEMENTS) },
      )
      DrawerMenuItem(
        label = "حاسبة المجموع (البكالوريا 400)",
        icon = Icons.Filled.Calculate,
        accent = Color(0xFF10B981),
        onClick = { onOpenOverlay(AppOverlayRoute.GRADE_CALCULATOR) },
      )

      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        color = scheme.outline.copy(alpha = 0.28f),
      )
      DrawerSectionLabel("الأدوات الذكية")
      DrawerMenuItem(
        label = "منقذ الامتحانات السريع",
        icon = Icons.Filled.Bolt,
        accent = Color(0xFFF59E0B),
        onClick = onOpenExamRescue,
      )
      DrawerMenuItem(
        label = stringResource(R.string.memorization_helper_title),
        icon = Icons.Filled.PsychologyAlt,
        accent = Color(0xFF8B5CF6),
        onClick = { onOpenOverlay(AppOverlayRoute.MEMORIZATION) },
        testTag = "drawer_memorization_item",
      )
      DrawerMenuItem(
        label = stringResource(R.string.reflection_notes_title),
        icon = Icons.Filled.Lightbulb,
        accent = Color(0xFFF97316),
        onClick = { onOpenOverlay(AppOverlayRoute.REFLECTIONS) },
        testTag = "drawer_reflections_item",
      )
      DrawerMenuItem(
        label = stringResource(R.string.question_bank_title),
        icon = Icons.Filled.Quiz,
        accent = tertiary,
        onClick = { onOpenOverlay(AppOverlayRoute.QUESTION_BANK) },
        testTag = "drawer_question_bank_item",
      )

      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        color = scheme.outline.copy(alpha = 0.28f),
      )
      DrawerSectionLabel("المجتمع والتحديثات")
      DrawerMenuItem(
        label = "مجتمع دروسي — رأيك يطوّرنا",
        icon = Icons.Filled.Forum,
        accent = Color(0xFF06B6D4),
        onClick = { onOpenOverlay(AppOverlayRoute.COMMUNITY) },
        testTag = "drawer_community_item",
      )
      DrawerMenuItem(
        label = "مركز التحديثات الذكي",
        icon = Icons.Filled.SystemUpdate,
        accent = primary,
        onClick = { onOpenOverlay(AppOverlayRoute.UPDATE_CENTER) },
        testTag = "drawer_update_center_item",
      )

      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        color = scheme.outline.copy(alpha = 0.28f),
      )
      DrawerSectionLabel("الإعدادات")
      DrawerMenuItem(
        label = "المظهر والثيمات والنسخ الاحتياطي",
        icon = Icons.Filled.Settings,
        accent = scheme.onSurfaceVariant,
        onClick = { onOpenOverlay(AppOverlayRoute.SETTINGS) },
      )
      DrawerMenuItem(
        label = "حول التطبيق والخصوصية",
        icon = Icons.Filled.Info,
        accent = scheme.onSurfaceVariant,
        onClick = { onOpenOverlay(AppOverlayRoute.ABOUT_PRIVACY) },
      )
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun DuroosyBottomBar(
  activeTab: BottomTab,
  todayRemainingCount: Int,
  pendingCount: Int,
  onSelectTab: (BottomTab) -> Unit,
) {
  val cosmic = LocalCosmicColors.current
  val scheme = MaterialTheme.colorScheme
  val itemColors =
    NavigationBarItemDefaults.colors(
      selectedIconColor = scheme.primary,
      selectedTextColor = scheme.primary,
      indicatorColor = scheme.primary.copy(alpha = if (cosmic.isDark) 0.22f else 0.14f),
      unselectedIconColor = scheme.onSurfaceVariant,
      unselectedTextColor = scheme.onSurfaceVariant,
    )
  NavigationBar(
    containerColor = cosmic.glassSurface.copy(alpha = if (cosmic.hasCustomBackground) 0.94f else 0.98f),
    contentColor = scheme.onSurface,
    tonalElevation = 4.dp,
  ) {
    NavigationBarItem(
      selected = activeTab == BottomTab.HOME,
      onClick = { onSelectTab(BottomTab.HOME) },
      icon = { Icon(if (activeTab == BottomTab.HOME) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_home), maxLines = 1) },
      colors = itemColors,
      modifier = Modifier.testTag("nav_home"),
    )
    NavigationBarItem(
      selected = activeTab == BottomTab.TODAY,
      onClick = { onSelectTab(BottomTab.TODAY) },
      icon = {
        BadgedBox(badge = { if (todayRemainingCount > 0) Badge { Text("$todayRemainingCount") } }) {
          Icon(if (activeTab == BottomTab.TODAY) Icons.Filled.EventAvailable else Icons.Outlined.EventAvailable, contentDescription = null)
        }
      },
      label = { Text(stringResource(R.string.nav_today), maxLines = 1) },
      colors = itemColors,
      modifier = Modifier.testTag("nav_today"),
    )
    NavigationBarItem(
      selected = activeTab == BottomTab.BACKLOG,
      onClick = { onSelectTab(BottomTab.BACKLOG) },
      icon = {
        BadgedBox(badge = { if (pendingCount > 0) Badge { Text("$pendingCount") } }) {
          Icon(if (activeTab == BottomTab.BACKLOG) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, contentDescription = null)
        }
      },
      label = { Text(stringResource(R.string.nav_backlog), maxLines = 1) },
      colors = itemColors,
      modifier = Modifier.testTag("nav_backlog"),
    )
    NavigationBarItem(
      selected = activeTab == BottomTab.TUTOR,
      onClick = { onSelectTab(BottomTab.TUTOR) },
      icon = { Icon(if (activeTab == BottomTab.TUTOR) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_tutor), maxLines = 1) },
      colors = itemColors,
      modifier = Modifier.testTag("nav_tutor"),
    )
    NavigationBarItem(
      selected = activeTab == BottomTab.PROGRESS,
      onClick = { onSelectTab(BottomTab.PROGRESS) },
      icon = { Icon(if (activeTab == BottomTab.PROGRESS) Icons.Filled.Insights else Icons.Outlined.Insights, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_progress), maxLines = 1) },
      colors = itemColors,
      modifier = Modifier.testTag("nav_progress"),
    )
  }
}

@Composable
fun DuroosyNavRail(
  activeTab: BottomTab,
  todayRemainingCount: Int,
  pendingCount: Int,
  onSelectTab: (BottomTab) -> Unit,
) {
  val cosmic = LocalCosmicColors.current
  val scheme = MaterialTheme.colorScheme
  val itemColors =
    NavigationRailItemDefaults.colors(
      selectedIconColor = scheme.primary,
      selectedTextColor = scheme.primary,
      indicatorColor = scheme.primary.copy(alpha = if (cosmic.isDark) 0.22f else 0.14f),
      unselectedIconColor = scheme.onSurfaceVariant,
      unselectedTextColor = scheme.onSurfaceVariant,
    )
  NavigationRail(
    containerColor = cosmic.glassSurface.copy(alpha = if (cosmic.hasCustomBackground) 0.94f else 0.98f),
    contentColor = scheme.onSurface,
  ) {
    NavigationRailItem(
      selected = activeTab == BottomTab.HOME,
      onClick = { onSelectTab(BottomTab.HOME) },
      icon = { Icon(if (activeTab == BottomTab.HOME) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_home)) },
      colors = itemColors,
    )
    NavigationRailItem(
      selected = activeTab == BottomTab.TODAY,
      onClick = { onSelectTab(BottomTab.TODAY) },
      icon = {
        BadgedBox(badge = { if (todayRemainingCount > 0) Badge { Text("$todayRemainingCount") } }) {
          Icon(if (activeTab == BottomTab.TODAY) Icons.Filled.EventAvailable else Icons.Outlined.EventAvailable, contentDescription = null)
        }
      },
      label = { Text(stringResource(R.string.nav_today)) },
      colors = itemColors,
    )
    NavigationRailItem(
      selected = activeTab == BottomTab.BACKLOG,
      onClick = { onSelectTab(BottomTab.BACKLOG) },
      icon = {
        BadgedBox(badge = { if (pendingCount > 0) Badge { Text("$pendingCount") } }) {
          Icon(if (activeTab == BottomTab.BACKLOG) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, contentDescription = null)
        }
      },
      label = { Text(stringResource(R.string.nav_backlog)) },
      colors = itemColors,
    )
    NavigationRailItem(
      selected = activeTab == BottomTab.TUTOR,
      onClick = { onSelectTab(BottomTab.TUTOR) },
      icon = { Icon(if (activeTab == BottomTab.TUTOR) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_tutor)) },
      colors = itemColors,
    )
    NavigationRailItem(
      selected = activeTab == BottomTab.PROGRESS,
      onClick = { onSelectTab(BottomTab.PROGRESS) },
      icon = { Icon(if (activeTab == BottomTab.PROGRESS) Icons.Filled.Insights else Icons.Outlined.Insights, contentDescription = null) },
      label = { Text(stringResource(R.string.nav_progress)) },
      colors = itemColors,
    )
  }
}

