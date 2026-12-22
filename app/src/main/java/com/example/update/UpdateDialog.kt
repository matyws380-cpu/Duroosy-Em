package com.example.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral
import java.io.File

@Composable
fun UpdateStatusDialog(
  state: UpdateState,
  onDownload: (UpdateInfo) -> Unit,
  onSkipVersion: (Int) -> Unit,
  onDismiss: () -> Unit,
  onOpenUpdateCenter: (() -> Unit)? = null,
  onRetryCheck: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  when (state) {
    UpdateState.Idle -> Unit
    UpdateState.Checking -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("جاري التحقق من التحديثات...") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            DorryMascot(expression = DorryExpression.THINKING, size = 64.dp)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
              "نبحث عن أحدث إصدار للتطبيق وتحديثات المناهج...",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إخفاء") } },
      )
    }
    UpdateState.UpToDate -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("لديك أحدث إصدار!") },
        text = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DorryMascot(expression = DorryExpression.CELEBRATING, size = 56.dp)
            Text("دروسي ${BuildConfig.VERSION_NAME} محدّث بالكامل ولا توجد إصدارات أحدث حالياً.")
          }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("تمام") } },
      )
    }
    is UpdateState.NotConfigured -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("التحديث عبر GitHub غير مضبوط بعد") },
        text = { Text(state.message) },
        confirmButton = { Button(onClick = onDismiss) { Text("حسناً") } },
      )
    }
    is UpdateState.Available -> {
      val info = state.info
      val forced = UpdateVersionComparator.isForceRequired(BuildConfig.VERSION_CODE, info)
      val badgeColor = if (forced) UrgentCoral else CosmicCyan
      AlertDialog(
        onDismissRequest = { if (!forced) onDismiss() },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = badgeColor)
            Text("تحديث جديد متاح!", fontWeight = FontWeight.ExtraBold)
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              DorryMascot(expression = if (forced) DorryExpression.THINKING else DorryExpression.HAPPY, size = 52.dp)
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  "الإصدار ${BuildConfig.VERSION_NAME} ← ${info.versionName}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = badgeColor,
                )
                val metaParts = buildList {
                  if (info.sizeBytes > 0L) add(UpdateVersionComparator.formatBytesMb(info.sizeBytes))
                  if (info.releaseDate.isNotBlank()) add(info.releaseDate.take(10))
                }
                if (metaParts.isNotEmpty()) {
                  Text(metaParts.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = badgeColor.copy(alpha = 0.12f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                Text(
                  text =
                    if (forced) "تحديث ضروري لضمان استقرار التطبيق وأمان بياناتك."
                    else "تحقق تلقائي من البصمة الرقمية SHA-256 قبل التثبيت.",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = badgeColor,
                )
              }
            }

            if (info.changelogAr.isNotEmpty()) {
              Spacer(Modifier.height(2.dp))
              Text("ما الجديد في هذا الإصدار:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = CosmicGold)
              info.changelogAr.take(6).forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
              }
            }

            if (onOpenUpdateCenter != null) {
              OutlinedButton(
                onClick = onOpenUpdateCenter,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("update_open_center_btn"),
              ) {
                Text("عرض التفاصيل في مركز التحديثات", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        },
        confirmButton = {
          Button(onClick = { onDownload(info) }, modifier = Modifier.testTag("update_download_button")) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تحديث الآن", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          if (!forced) {
            Row {
              TextButton(onClick = { onSkipVersion(info.versionCode) }) { Text("تخطي الإصدار") }
              TextButton(onClick = onDismiss) { Text("لاحقاً") }
            }
          }
        },
      )
    }
    is UpdateState.Downloading -> {
      AlertDialog(
        onDismissRequest = {},
        title = { Text("جاري تنزيل دروسي ${state.info.versionName}...") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(
              progress = { (state.percent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth(),
            )
            Text("التقدم: ${state.percent}% • سيتم التحقق من بصمة SHA-256 بعد التنزيل")
          }
        },
        confirmButton = {},
      )
    }
    is UpdateState.ReadyToInstall -> {
      val needsPerm = !UpdateRepository.canInstallUnknownPackages(context)
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تم التحقق من سلامة التحديث") },
        text = {
          Text(
            if (needsPerm) "لإكمال تثبيت الإصدار ${state.info.versionName}، اسمح أولاً لتطبيق دروسي بتثبيت التحديثات من إعدادات النظام."
            else "ملف التحديث مطابق لبصمة SHA-256 وجاهز للتثبيت الآن."
          )
        },
        confirmButton = {
          Button(
            onClick = {
              if (needsPerm) {
                UpdateRepository.openInstallPermissionSettings(context)
              } else {
                UpdateRepository.launchApkInstaller(context, File(state.apkPath))
              }
            },
            modifier = Modifier.testTag("update_install_button"),
          ) {
            Text(if (needsPerm) "فتح إذن التثبيت" else "تثبيت الآن")
          }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لاحقاً") } },
      )
    }
    is UpdateState.Error -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعذر إتمام التحديث", color = Color(0xFFEF4444)) },
        text = { Text(state.message) },
        confirmButton = {
          if (onRetryCheck != null) {
            Button(onClick = onRetryCheck, modifier = Modifier.testTag("update_retry_btn")) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("إعادة المحاولة")
            }
          } else {
            Button(onClick = onDismiss) { Text("إغلاق") }
          }
        },
        dismissButton = if (onRetryCheck != null) {
          { TextButton(onClick = onDismiss) { Text("إغلاق") } }
        } else null,
      )
    }
  }
}
