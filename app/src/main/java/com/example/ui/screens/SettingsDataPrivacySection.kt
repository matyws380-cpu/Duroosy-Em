package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppStorageUsage
import com.example.data.PdfToolsHelper
import com.example.data.StudyUserPreferences
import com.example.data.StudyWeekDay
import com.example.data.UiDensityMode
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.UrgentCoral
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDataPrivacySection(
  prefs: StudyUserPreferences,
  storageUsage: AppStorageUsage?,
  onSetUiPreferences: (UiDensityMode, Float, Boolean) -> Unit,
  onSetAppLanguage: (AppLanguage) -> Unit,
  onSetAudioAndHaptics: (soundEnabled: Boolean, uiSoundsEnabled: Boolean, ambientVolume: Float, hapticsEnabled: Boolean) -> Unit,
  onSetQuietHours: (enabled: Boolean, startHour: Int, endHour: Int) -> Unit,
  onSetRestWeekDays: (Set<Int>) -> Unit,
  onToggleHomeSectionVisibility: (String) -> Unit,
  onRefreshStorageUsage: () -> Unit,
  onClearExportCache: () -> Unit,
  onDeleteAllData: () -> Unit,
) {
  var deleteStep by remember { mutableIntStateOf(0) }

  if (deleteStep == 1) {
    DuroosyConfirmDialog(
      title = "حذف جميع البيانات؟",
      message = "سيتم حذف جميع المواد والدروس والملازم والبطاقات وسجلات الأخطاء والامتحانات المحفوظة على جهازك نهائياً.",
      confirmLabel = "متابعة",
      isDestructive = true,
      confirmTestTag = "delete_all_step1_button",
      onConfirm = { deleteStep = 2 },
      onDismiss = { deleteStep = 0 },
    )
  } else if (deleteStep == 2) {
    DuroosyConfirmDialog(
      title = "تأكيد نهائي لا يمكن التراجع عنه",
      message = "هل أنت متأكد تماماً من مسح كل بيانات دروسي وإعادة ضبط التطبيق من الصفر؟",
      confirmLabel = "نعم، احذف الكل",
      isDestructive = true,
      confirmTestTag = "confirm_delete_all_data_button",
      onConfirm = {
        deleteStep = 0
        onDeleteAllData()
      },
      onDismiss = { deleteStep = 0 },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Display, Density, Font Scale, Motion & Language
    GlowingGlassCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Tune, contentDescription = null, tint = CosmicCyan)
        Text("التجربة البصرية واللغة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(10.dp))

      Text("كثافة الواجهة:", style = MaterialTheme.typography.labelMedium)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        UiDensityMode.entries.forEach { mode ->
          FilterChip(
            selected = prefs.uiDensity == mode,
            onClick = { onSetUiPreferences(mode, prefs.fontScale, prefs.reduceMotion) },
            label = { Text(mode.labelAr) },
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = "حجم الخط داخل التطبيق: ${(prefs.fontScale * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelMedium,
      )
      Slider(
        value = prefs.fontScale,
        onValueChange = { onSetUiPreferences(prefs.uiDensity, it, prefs.reduceMotion) },
        valueRange = 0.85f..1.25f,
        modifier = Modifier.testTag("settings_font_scale_slider"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تقليل الحركات والتأثيرات", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = prefs.reduceMotion,
          onCheckedChange = { onSetUiPreferences(prefs.uiDensity, prefs.fontScale, it) },
          modifier = Modifier.testTag("settings_reduce_motion_switch"),
        )
      }

      Spacer(Modifier.height(8.dp))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text("اتجاه الواجهة واللغة:", style = MaterialTheme.typography.labelMedium)
      }
      Spacer(Modifier.height(4.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
          FilterChip(
            selected = prefs.appLanguage == lang,
            onClick = { onSetAppLanguage(lang) },
            label = { Text(lang.labelAr) },
          )
        }
      }
    }

    // 2. Audio & Haptics
    GlowingGlassCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("الأصوات والاهتزاز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("تفعيل مؤثرات الصوت العامة", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = prefs.soundEnabled,
          onCheckedChange = { onSetAudioAndHaptics(it, prefs.uiSoundsEnabled, prefs.ambientVolume, prefs.hapticsEnabled) },
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("نغمات التفاعل وإنجاز الدروس", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = prefs.uiSoundsEnabled,
          onCheckedChange = { onSetAudioAndHaptics(prefs.soundEnabled, it, prefs.ambientVolume, prefs.hapticsEnabled) },
        )
      }
      Text(
        text = "مستوى صوت الضوضاء الهادئة في التركيز: ${(prefs.ambientVolume * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelMedium,
      )
      Slider(
        value = prefs.ambientVolume,
        onValueChange = { onSetAudioAndHaptics(prefs.soundEnabled, prefs.uiSoundsEnabled, it, prefs.hapticsEnabled) },
        valueRange = 0.1f..1.0f,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("استجابة لمسية (Haptics)", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = prefs.hapticsEnabled,
          onCheckedChange = { onSetAudioAndHaptics(prefs.soundEnabled, prefs.uiSoundsEnabled, prefs.ambientVolume, it) },
        )
      }
    }

    // 3. Quiet Hours & Rest Days & Home Visibility
    GlowingGlassCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.DoNotDisturbOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text("أوقات الهدوء وأيام الراحة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("كتم إشعارات المذاكرة أثناء ساعات الهدوء", style = MaterialTheme.typography.bodyMedium)
        Switch(
          checked = prefs.quietHoursEnabled,
          onCheckedChange = { onSetQuietHours(it, prefs.quietStartHour, prefs.quietEndHour) },
        )
      }
      if (prefs.quietHoursEnabled) {
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("من الساعة ${prefs.quietStartHour}:00", style = MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onSetQuietHours(true, (prefs.quietStartHour + 23) % 24, prefs.quietEndHour) }) { Text("-") }
            OutlinedButton(onClick = { onSetQuietHours(true, (prefs.quietStartHour + 1) % 24, prefs.quietEndHour) }) { Text("+") }
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("إلى الساعة ${prefs.quietEndHour}:00", style = MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onSetQuietHours(true, prefs.quietStartHour, (prefs.quietEndHour + 23) % 24) }) { Text("-") }
            OutlinedButton(onClick = { onSetQuietHours(true, prefs.quietStartHour, (prefs.quietEndHour + 1) % 24) }) { Text("+") }
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      Text("أيام الراحة الأسبوعية (يتخطاها المخطط الذكي):", style = MaterialTheme.typography.labelMedium)
      Spacer(Modifier.height(6.dp))
      val selectedRestDays = prefs.restWeekDaysSet
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StudyWeekDay.entries.forEach { day ->
          val active = day.index in selectedRestDays
          FilterChip(
            selected = active,
            onClick = {
              val next = selectedRestDays.toMutableSet()
              if (!next.add(day.index)) next.remove(day.index)
              onSetRestWeekDays(next)
            },
            label = { Text(day.labelAr) },
          )
        }
      }

      Spacer(Modifier.height(10.dp))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = CosmicCyan)
        Text("أقسام الشاشة الرئيسية الظاهرة:", style = MaterialTheme.typography.labelMedium)
      }
      Spacer(Modifier.height(6.dp))
      val hidden = prefs.homeHiddenSectionsSet
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
          "next_action" to "الخطوة المقترحة",
          "tools_grid" to "أدوات الذكاء والمراجعة",
          "upcoming_exams" to "عدّاد الامتحانات",
        ).forEach { (id, title) ->
          FilterChip(
            selected = id !in hidden,
            onClick = { onToggleHomeSectionVisibility(id) },
            label = { Text(title) },
          )
        }
      }
    }

    // 4. Storage Usage & Factory Reset
    GlowingGlassCard(accentColor = UrgentCoral) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Storage, contentDescription = null, tint = CosmicCyan)
          Text("إدارة التخزين والبيانات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onRefreshStorageUsage) {
          Icon(Icons.Filled.Refresh, contentDescription = "تحديث المساحة")
        }
      }
      Spacer(Modifier.height(6.dp))
      if (storageUsage != null) {
        Text(
          text =
            "الملازم: ${PdfToolsHelper.formatSizeMb(storageUsage.handoutsBytes)} • " +
              "الكتب الرسمية: ${PdfToolsHelper.formatSizeMb(storageUsage.officialBooksBytes)} • " +
              "ملفات التصدير: ${PdfToolsHelper.formatSizeMb(storageUsage.exportsCacheBytes)} • " +
              "قاعدة البيانات: ${PdfToolsHelper.formatSizeMb(storageUsage.databaseBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "الإجمالي المستخدم: ${PdfToolsHelper.formatSizeMb(storageUsage.totalBytes)}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      } else {
        Text("جاري حساب المساحة المستخدمة...", style = MaterialTheme.typography.bodySmall)
      }
      Spacer(Modifier.height(10.dp))
      OutlinedButton(
        onClick = onClearExportCache,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("clear_export_cache_button"),
      ) {
        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("تنظيف ملفات التصدير المؤقتة")
      }
      Spacer(Modifier.height(8.dp))
      OutlinedButton(
        onClick = { deleteStep = 1 },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = UrgentCoral),
        modifier = Modifier.fillMaxWidth().testTag("delete_all_data_button"),
      ) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("حذف جميع البيانات وإعادة ضبط التطبيق")
      }
    }
  }
}
