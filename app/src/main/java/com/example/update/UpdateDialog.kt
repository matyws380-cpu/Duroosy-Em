package com.example.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import java.io.File

@Composable
fun UpdateStatusDialog(
  state: UpdateState,
  onDownload: (UpdateInfo) -> Unit,
  onSkipVersion: (Int) -> Unit,
  onDismiss: () -> Unit,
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
      AlertDialog(
        onDismissRequest = { if (!forced) onDismiss() },
        title = { Text("تحديث جديد: دروسي ${info.versionName}") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              DorryMascot(expression = DorryExpression.HAPPY, size = 52.dp)
              Text(
                text =
                  if (forced) "هذا تحديث ضروري لضمان استقرار التطبيق وأمان البيانات."
                  else "الإصدار الجديد جاهز للتحميل والتحقق التلقائي عبر SHA-256.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
            if (info.changelogAr.isNotEmpty()) {
              Spacer(Modifier.height(4.dp))
              Text("أبرز الجديد:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              info.changelogAr.take(6).forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        },
        confirmButton = {
          Button(onClick = { onDownload(info) }, modifier = Modifier.testTag("update_download_button")) {
            Text("تنزيل وتثبيت")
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
        title = { Text("تعذر إتمام التحديث") },
        text = { Text(state.message) },
        confirmButton = { Button(onClick = onDismiss) { Text("إغلاق") } },
      )
    }
  }
}
