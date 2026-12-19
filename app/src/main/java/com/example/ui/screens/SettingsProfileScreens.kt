package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt
import com.example.R
import com.example.data.AiTutorLevel
import com.example.data.AppLanguage
import com.example.data.AppStorageUsage
import com.example.data.AppThemeStyle
import com.example.data.DarkModePreference
import com.example.data.EducationCountry
import com.example.data.StudyStage
import com.example.data.UiDensityMode
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.components.formatClockArabic
import com.example.ui.theme.CosmicBgDark
import com.example.ui.theme.CosmicBgLight
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.LocalCosmicColors

@Composable
private fun SettingsCardHeader(
  title: String,
  icon: ImageVector,
  accent: Color,
  subtitle: String? = null,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier.size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsAndProfileScreen(
  uiState: StudyUiState,
  storageUsage: AppStorageUsage? = null,
  onBack: () -> Unit,
  onSetStudentName: (String) -> Unit,
  onSetThemeStyle: (AppThemeStyle) -> Unit,
  onSetDarkMode: (DarkModePreference) -> Unit,
  onSetAiTutorLevel: (AiTutorLevel) -> Unit,
  onSetCurriculumRegion: (EducationCountry, StudyStage) -> Unit,
  onOpenTrackSelector: () -> Unit,
  onUpdateDailyGoal: (Int) -> Unit,
  onSetAutoPlanHours: (Int) -> Unit,
  onSetDefaultFocusMinutes: (Int) -> Unit,
  onSetVibrate: (Boolean) -> Unit,
  onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
  onExportBackupUri: (android.net.Uri) -> Unit,
  onRestoreBackupUri: (android.net.Uri) -> Unit,
  onSetUiPreferences: (UiDensityMode, Float, Boolean) -> Unit = { _, _, _ -> },
  onSetAppLanguage: (AppLanguage) -> Unit = {},
  onSetAudioAndHaptics: (Boolean, Boolean, Float, Boolean) -> Unit = { _, _, _, _ -> },
  onSetQuietHours: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onSetRestWeekDays: (Set<Int>) -> Unit = {},
  onToggleHomeSectionVisibility: (String) -> Unit = {},
  onRefreshStorageUsage: () -> Unit = {},
  onClearExportCache: () -> Unit = {},
  onDeleteAllData: () -> Unit = {},
  onSetDynamicColorEnabled: (Boolean) -> Unit = {},
  onSetAiVoiceSpeed: (Float) -> Unit = {},
  onCheckForUpdates: () -> Unit = {},
  onOpenCommunity: () -> Unit = {},
  onUpdateSettingsChange: (Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
  onPickCustomBackground: (android.net.Uri) -> Unit = {},
  onClearCustomBackground: () -> Unit = {},
  onSetCustomBackgroundStyle: (Float, Float) -> Unit = { _, _ -> },
  onOpenGradeCalculator: () -> Unit,
  onOpenAboutPrivacy: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val prefs = uiState.preferences

  LaunchedEffect(Unit) {
    onRefreshStorageUsage()
  }

  var editingName by remember(prefs.studentName) { mutableStateOf(prefs.studentName) }
  var showReminderTimePicker by remember { mutableStateOf(false) }

  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) onUpdateReminder(true, prefs.reminderHour, prefs.reminderMinute)
    }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      if (uri != null) onExportBackupUri(uri)
    }

  val restoreLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onRestoreBackupUri(uri)
    }

  val bgPhotoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) onPickCustomBackground(uri)
    }

  if (showReminderTimePicker) {
    val pickerState =
      rememberTimePickerState(
        initialHour = prefs.reminderHour,
        initialMinute = prefs.reminderMinute,
      )
    AlertDialog(
      onDismissRequest = { showReminderTimePicker = false },
      title = { Text("وقت التذكير اليومي") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateReminder(prefs.reminderEnabled, pickerState.hour, pickerState.minute)
            showReminderTimePicker = false
          }
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showReminderTimePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentColor = MaterialTheme.colorScheme.onBackground,
      topBar = {
        TopAppBar(
          title = {
            Text(
              "الإعدادات والملف الشخصي",
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Transparent,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
              navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
              actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            GlowingGlassCard(accentColor = CosmicVioletPrimary) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                StudentAvatarBadge(studentName = prefs.studentName)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${prefs.studentName} • المستوى ${uiState.studentLevel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${prefs.country.labelAr} • ${prefs.studyStage.labelAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Spacer(Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedTextField(
                  value = editingName,
                  onValueChange = { editingName = it },
                  label = { Text("اسم الطالب") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                Button(
                  onClick = { onSetStudentName(editingName) },
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text("حفظ")
                }
              }
            }
          }

          item {
            GlowingGlassCard(accentColor = MaterialTheme.colorScheme.primary) {
              SettingsCardHeader(
                title = "المظهر والثيمات (${AppThemeStyle.entries.size} ثيم)",
                subtitle = "اختر الوضع الليلي أو النهاري ولوحة الألوان المفضلة",
                icon = Icons.Filled.Palette,
                accent = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(
                  Triple(DarkModePreference.DARK, "الوضع الداكن", CosmicBgDark to Icons.Filled.DarkMode),
                  Triple(DarkModePreference.LIGHT, "الوضع الفاتح", CosmicBgLight to Icons.Filled.LightMode),
                  Triple(DarkModePreference.SYSTEM, "تلقائي", Color(0xFF163466) to Icons.Filled.Public),
                ).forEach { (mode, label, visual) ->
                  val selected = prefs.darkMode == mode
                  Surface(
                    onClick = { onSetDarkMode(mode) },
                    shape = RoundedCornerShape(16.dp),
                    color = visual.first,
                    border =
                      BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                      ),
                    modifier = Modifier.weight(1f),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = visual.second,
                        contentDescription = null,
                        tint = if (mode == DarkModePreference.LIGHT) Color(0xFF1247A8) else Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        color = if (mode == DarkModePreference.LIGHT) Color(0xFF0A1D3B) else Color.White,
                      )
                    }
                  }
                }
              }

              Spacer(Modifier.height(14.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  "لوحات الألوان:",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  "اسحب لاستعراض الكل ←",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(8.dp))
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(AppThemeStyle.entries, key = { it.name }) { style ->
                  val sel = prefs.themeStyle == style
                  val col = Color(style.accentPreviewHex)
                  val secCol = Color(style.secondaryPreviewHex)
                  val darkBg = Color(style.darkBgPreviewHex)
                  Surface(
                    onClick = { onSetThemeStyle(style) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (sel) col.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) col else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                    modifier = Modifier.width(114.dp).testTag("settings_theme_${style.name.lowercase()}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(darkBg)
                      ) {
                        Box(
                          modifier =
                            Modifier.fillMaxWidth()
                              .height(18.dp)
                              .background(Brush.horizontalGradient(listOf(col, secCol)))
                        )
                        if (sel) {
                          Box(
                            modifier =
                              Modifier.align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(col),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                          }
                        } else {
                          Row(
                            modifier = Modifier.align(Alignment.BottomStart).padding(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(secCol))
                          }
                        }
                      }
                      Text(
                        text = style.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Spacer(Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(stringResource(R.string.dynamic_color_label), style = MaterialTheme.typography.bodyMedium)
                  Switch(
                    checked = prefs.dynamicColorEnabled,
                    onCheckedChange = onSetDynamicColorEnabled,
                    modifier = Modifier.testTag("settings_dynamic_color_switch"),
                  )
                }
              }
            }
          }

          item {
            val cosmic = LocalCosmicColors.current
            val bgFile = remember(prefs.customBgPath) { prefs.customBgPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() } }
            val scheme = MaterialTheme.colorScheme
            GlowingGlassCard(accentColor = scheme.tertiary) {
              SettingsCardHeader(
                title = "صورة خلفية مخصصة",
                subtitle = "اختر أي صورة من جهازك مع تحكم كامل في وضوح الخط",
                icon = Icons.Filled.Wallpaper,
                accent = scheme.tertiary,
              )
              Spacer(Modifier.height(12.dp))
              // Live preview showing background photo + adaptive scrim + translucent card sample
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                      if (bgFile == null) {
                        Brush.linearGradient(
                          listOf(scheme.background, scheme.primary.copy(alpha = 0.45f), scheme.tertiary.copy(alpha = 0.35f))
                        )
                      } else {
                        Brush.linearGradient(listOf(scheme.background, scheme.background))
                      }
                    ),
                contentAlignment = Alignment.Center,
              ) {
                if (bgFile != null) {
                  AsyncImage(
                    model = bgFile,
                    contentDescription = "معاينة صورة الخلفية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.verticalGradient(
                            listOf(
                              scheme.background.copy(alpha = (prefs.customBgDimAlpha + 0.08f).coerceAtMost(0.92f)),
                              scheme.background.copy(alpha = prefs.customBgDimAlpha.coerceIn(0.2f, 0.88f)),
                              scheme.background.copy(alpha = (prefs.customBgDimAlpha + 0.12f).coerceAtMost(0.94f)),
                            )
                          )
                        )
                  )
                }
                Surface(
                  color = scheme.surface.copy(alpha = prefs.customBgCardOpacity.coerceIn(0.65f, 0.98f)),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, cosmic.glassBorder),
                  modifier = Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = "معاينة وضوح النص فوق الخلفية",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = scheme.onSurface,
                    )
                    Text(
                      text = if (bgFile != null) "خط واضح ومريح للعين أثناء المذاكرة" else "اضغط «اختيار صورة» لوضع خلفيتك المفضلة",
                      style = MaterialTheme.typography.labelSmall,
                      color = scheme.onSurfaceVariant,
                    )
                  }
                }
              }
              Spacer(Modifier.height(10.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    bgPhotoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("pick_custom_bg_button"),
                ) {
                  Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (bgFile != null) "تغيير الصورة" else "اختيار صورة")
                }
                if (bgFile != null) {
                  OutlinedButton(
                    onClick = onClearCustomBackground,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("clear_custom_bg_button"),
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إزالة")
                  }
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("تعتيم الخلفية لوضوح الخط", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                Text("${(prefs.customBgDimAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
              }
              Slider(
                value = prefs.customBgDimAlpha.coerceIn(0.2f, 0.88f),
                onValueChange = { onSetCustomBackgroundStyle(it, prefs.customBgCardOpacity) },
                valueRange = 0.2f..0.88f,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("وضوح البطاقات فوق الصورة", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                Text("${(prefs.customBgCardOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
              }
              Slider(
                value = prefs.customBgCardOpacity.coerceIn(0.65f, 0.98f),
                onValueChange = { onSetCustomBackgroundStyle(prefs.customBgDimAlpha, it) },
                valueRange = 0.65f..0.98f,
              )
            }
          }

          item {
            GlowingGlassCard {
              SettingsCardHeader(
                title = "مستوى المدرس الذكي (AI)",
                icon = Icons.Filled.Psychology,
                accent = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AiTutorLevel.entries.forEach { level ->
                  FilterChip(
                    selected = prefs.aiTutorLevel == level,
                    onClick = { onSetAiTutorLevel(level) },
                    label = { Text(level.labelAr) },
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              Text("سرعة القراءة الصوتية لدُرّي AI:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(0.85f to "هادئة 0.85×", 1.0f to "عادية 1.0×", 1.25f to "سريعة 1.25×").forEach { (speed, label) ->
                  FilterChip(
                    selected = kotlin.math.abs(prefs.aiVoiceSpeed - speed) < 0.05f,
                    onClick = { onSetAiVoiceSpeed(speed) },
                    label = { Text(label) },
                  )
                }
              }
            }
          }

          item {
            GlowingGlassCard {
              SettingsCardHeader(
                title = "المنهج والدولة والشعبة",
                icon = Icons.Filled.School,
                accent = CosmicGold,
              )
              Spacer(Modifier.height(10.dp))
              Text("الدولة:", style = MaterialTheme.typography.labelMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EducationCountry.entries.forEach { country ->
                  FilterChip(
                    selected = prefs.country == country,
                    onClick = { onSetCurriculumRegion(country, prefs.studyStage) },
                    label = { Text(country.labelAr) },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Text("المرحلة:", style = MaterialTheme.typography.labelMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StudyStage.entries.forEach { stage ->
                  FilterChip(
                    selected = prefs.studyStage == stage,
                    onClick = { onSetCurriculumRegion(prefs.country, stage) },
                    label = { Text(stage.labelAr) },
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              OutlinedButton(onClick = onOpenTrackSelector, modifier = Modifier.fillMaxWidth()) {
                Text("تغيير شعبة البكالوريا وإضافة المواد (${prefs.bacTrack.labelAr})")
              }
            }
          }

          item {
            GlowingGlassCard {
              SettingsCardHeader(
                title = "أهداف المذاكرة والمؤقت والإشعارات",
                icon = Icons.Filled.Timer,
                accent = MaterialTheme.colorScheme.secondary,
              )
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("هدف الدروس اليومي: ${prefs.dailyLessonGoal} دروس", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  OutlinedButton(onClick = { onUpdateDailyGoal(-1) }) { Text("-") }
                  OutlinedButton(onClick = { onUpdateDailyGoal(1) }) { Text("+") }
                }
              }
              Spacer(Modifier.height(8.dp))
              Text("ساعات المذاكرة اليومية للمخطط التلقائي: ${prefs.autoPlanHoursPerDay} ساعات", style = MaterialTheme.typography.bodySmall)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(2, 3, 4, 6, 8).forEach { hrs ->
                  FilterChip(
                    selected = prefs.autoPlanHoursPerDay == hrs,
                    onClick = { onSetAutoPlanHours(hrs) },
                    label = { Text("$hrs س") },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Text("مدة جلسة التركيز الافتراضية: ${prefs.defaultFocusMinutes} دقيقة", style = MaterialTheme.typography.bodySmall)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(15, 25, 45, 60).forEach { mins ->
                  FilterChip(
                    selected = prefs.defaultFocusMinutes == mins,
                    onClick = { onSetDefaultFocusMinutes(mins) },
                    label = { Text("$mins د") },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("اهتزاز عند انتهاء المؤقت", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = prefs.vibrateOnTimerEnd, onCheckedChange = onSetVibrate)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text("التذكير اليومي (${formatClockArabic(prefs.reminderHour, prefs.reminderMinute)})")
                }
                Switch(
                  checked = prefs.reminderEnabled,
                  onCheckedChange = { enable ->
                    if (!enable) {
                      onUpdateReminder(false, prefs.reminderHour, prefs.reminderMinute)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                      notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      onUpdateReminder(true, prefs.reminderHour, prefs.reminderMinute)
                    }
                  },
                )
              }
              if (prefs.reminderEnabled) {
                TextButton(onClick = { showReminderTimePicker = true }) {
                  Text("تغيير وقت التذكير اليومي")
                }
              }
            }
          }

          item {
            SettingsDataPrivacySection(
              prefs = prefs,
              storageUsage = storageUsage,
              onSetUiPreferences = onSetUiPreferences,
              onSetAppLanguage = onSetAppLanguage,
              onSetAudioAndHaptics = onSetAudioAndHaptics,
              onSetQuietHours = onSetQuietHours,
              onSetRestWeekDays = onSetRestWeekDays,
              onToggleHomeSectionVisibility = onToggleHomeSectionVisibility,
              onRefreshStorageUsage = onRefreshStorageUsage,
              onClearExportCache = onClearExportCache,
              onDeleteAllData = onDeleteAllData,
            )
          }

          item {
            GlowingGlassCard(accentColor = DoneEmerald) {
              SettingsCardHeader(
                title = "النسخ الاحتياطي واستعادة البيانات",
                icon = Icons.Filled.Backup,
                accent = DoneEmerald,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "احفظ موادك ودروسك وبطاقاتك ودفتر الأخطاء والملاحظات وملازم PDF في ملف ZIP مشمول ببصمة SHA-256. يدعم أيضاً استعادة نسخ JSON القديمة (v1–v3).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(10.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { exportLauncher.launch("duroosy-backup-v5.zip") },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("export_backup_button"),
                ) {
                  Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("حفظ نسخة ZIP")
                }
                OutlinedButton(
                  onClick = { restoreLauncher.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*")) },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("restore_backup_button"),
                ) {
                  Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("استعادة")
                }
              }
            }
          }

          item {
            GlowingGlassCard(accentColor = CosmicVioletPrimary) {
              SettingsCardHeader(
                title = "التحديثات ومجتمع دروسي",
                icon = Icons.Filled.SystemUpdate,
                accent = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(8.dp))
              val lastCheckText =
                if (prefs.lastUpdateCheckMillis > 0L)
                  android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", java.util.Date(prefs.lastUpdateCheckMillis)).toString()
                else "لم يُفحص بعد"
              Text(
                text = "الإصدار الحالي: دروسي ${com.example.BuildConfig.VERSION_NAME} • آخر فحص: $lastCheckText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("فحص تلقائي للتحديثات", style = MaterialTheme.typography.bodySmall)
                Switch(
                  checked = prefs.autoCheckUpdates,
                  onCheckedChange = {
                    onUpdateSettingsChange(it, prefs.autoDownloadUpdates, prefs.wifiOnlyUpdates, prefs.updateNotificationsEnabled)
                  },
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("التنزيل عبر Wi-Fi فقط", style = MaterialTheme.typography.bodySmall)
                Switch(
                  checked = prefs.wifiOnlyUpdates,
                  onCheckedChange = {
                    onUpdateSettingsChange(prefs.autoCheckUpdates, prefs.autoDownloadUpdates, it, prefs.updateNotificationsEnabled)
                  },
                )
              }
              Spacer(Modifier.height(8.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = onCheckForUpdates,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("check_updates_button"),
                ) {
                  Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("مركز التحديثات")
                }
                OutlinedButton(
                  onClick = onOpenCommunity,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("open_community_button"),
                ) {
                  Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("مجتمع دروسي")
                }
              }
            }
          }

          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = onOpenGradeCalculator,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حاسبة المجموع (400)")
              }
              OutlinedButton(
                onClick = onOpenAboutPrivacy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حول والخصوصية")
              }
            }
          }
        }
      }
    }
  }
}
