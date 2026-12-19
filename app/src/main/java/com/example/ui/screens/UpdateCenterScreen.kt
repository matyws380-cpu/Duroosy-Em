package com.example.ui.screens

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.example.BuildConfig
import com.example.data.StudyUserPreferences
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.UrgentCoral
import com.example.update.UpdateCenterState
import com.example.update.UpdateDownloadWorker
import com.example.update.UpdateInfo
import com.example.update.UpdateRepository
import com.example.update.UpdateScheduler
import com.example.update.UpdateVersionComparator
import java.io.File
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UpdateCenterScreen(
  prefs: StudyUserPreferences,
  onBack: () -> Unit,
  onRecordCheck: () -> Unit,
  onUpdateSettingsChange: (autoCheck: Boolean, autoDownload: Boolean, wifiOnly: Boolean, notifications: Boolean) -> Unit,
  onMarkInstallCancelled: (Boolean) -> Unit,
  onClearPendingUpdate: () -> Unit,
  onOpenBackupExport: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current

  var state by remember { mutableStateOf<UpdateCenterState>(UpdateCenterState.Checking) }
  var lastKnownInfo by remember { mutableStateOf<UpdateInfo?>(null) }
  var awaitingInstallerReturn by remember { mutableStateOf(false) }

  val workInfos by UpdateScheduler.observeDownloadWork(context).collectAsStateWithLifecycle(initialValue = emptyList())

  fun runCheck() {
    state = UpdateCenterState.Checking
    onRecordCheck()
    scope.launch {
      val result = UpdateRepository.checkForUpdatesDetailed(context, BuildConfig.VERSION_CODE)
      if (result is UpdateCenterState.Available) {
        lastKnownInfo = result.info
      }
      state = result
    }
  }

  // Restore verified APK pending install (if any) before running fresh network check
  LaunchedEffect(Unit) {
    val pendingFile = prefs.pendingUpdateApkPath.takeIf { it.isNotBlank() }?.let { File(it) }
    if (pendingFile != null && pendingFile.exists() && prefs.pendingUpdateVersionCode > BuildConfig.VERSION_CODE) {
      val restoredInfo =
        UpdateInfo(
          versionName = prefs.pendingUpdateVersionName.ifBlank { "جديد" },
          versionCode = prefs.pendingUpdateVersionCode,
          apkUrl = "",
          sha256 = prefs.pendingUpdateSha256,
          sizeBytes = pendingFile.length(),
          minSupportedVersionCode = 1,
          forceUpdate = false,
          releaseDate = "",
          changelogAr = emptyList(),
          changelogEn = emptyList(),
        )
      lastKnownInfo = restoredInfo
      state =
        if (prefs.updateInstallCancelled) {
          UpdateCenterState.InstallCancelled(restoredInfo, pendingFile.absolutePath)
        } else {
          UpdateCenterState.ReadyToInstall(restoredInfo, pendingFile.absolutePath)
        }
    } else {
      if (prefs.pendingUpdateVersionCode in 1..BuildConfig.VERSION_CODE) {
        onClearPendingUpdate()
      }
      runCheck()
    }
  }

  // Reflect live WorkManager download progress into all real UpdateCenterState states
  LaunchedEffect(workInfos) {
    val active = workInfos.firstOrNull() ?: return@LaunchedEffect
    val info = lastKnownInfo ?: return@LaunchedEffect
    when (active.state) {
      WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> {
        val partial = UpdateRepository.partialApkFile(context, info.versionCode)
        val bytes = if (partial.exists()) partial.length() else 0L
        state =
          if (bytes > 0L) UpdateCenterState.Resuming(info, bytes, info.sizeBytes)
          else UpdateCenterState.Downloading(info, 0L, info.sizeBytes, 0L, null, 0)
      }
      WorkInfo.State.RUNNING -> {
        val phase = active.progress.getString(UpdateDownloadWorker.PROGRESS_PHASE) ?: "DOWNLOADING"
        if (phase == "VERIFYING") {
          state = UpdateCenterState.Verifying(info)
        } else {
          val bytes = active.progress.getLong(UpdateDownloadWorker.PROGRESS_BYTES, 0L)
          val total = active.progress.getLong(UpdateDownloadWorker.PROGRESS_TOTAL, info.sizeBytes)
          val speed = active.progress.getLong(UpdateDownloadWorker.PROGRESS_SPEED, 0L)
          val etaRaw = active.progress.getLong(UpdateDownloadWorker.PROGRESS_ETA, -1L)
          val pct = active.progress.getInt(UpdateDownloadWorker.PROGRESS_PERCENT, UpdateVersionComparator.computePercent(bytes, total))
          state = UpdateCenterState.Downloading(info, bytes, total, speed, etaRaw.takeIf { it >= 0L }, pct)
        }
      }
      WorkInfo.State.SUCCEEDED -> {
        val apkPath = active.outputData.getString(UpdateDownloadWorker.OUTPUT_APK_PATH).orEmpty()
        if (apkPath.isNotBlank() && File(apkPath).exists()) {
          state = UpdateCenterState.ReadyToInstall(info, apkPath, shaVerified = true, signatureVerified = true)
        }
      }
      WorkInfo.State.CANCELLED -> {
        val partial = UpdateRepository.partialApkFile(context, info.versionCode)
        state = UpdateCenterState.Paused(info, if (partial.exists()) partial.length() else 0L, info.sizeBytes)
      }
      WorkInfo.State.FAILED -> {
        val errMsg = active.outputData.getString(UpdateDownloadWorker.OUTPUT_ERROR) ?: "تعذر تنزيل التحديث."
        val isVerify = active.outputData.getBoolean(UpdateDownloadWorker.OUTPUT_IS_VERIFY_ERROR, false)
        state =
          if (isVerify) UpdateCenterState.VerificationFailed(info, errMsg)
          else UpdateCenterState.DownloadFailed(info, errMsg)
      }
    }
  }

  // Verify installed versionCode after returning from Package Installer
  DisposableEffect(lifecycleOwner, awaitingInstallerReturn, lastKnownInfo) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && awaitingInstallerReturn) {
        awaitingInstallerReturn = false
        val info = lastKnownInfo
        val targetPath =
          when (val s = state) {
            is UpdateCenterState.ReadyToInstall -> s.apkPath
            is UpdateCenterState.InstallCancelled -> s.apkPath
            is UpdateCenterState.InstallFailed -> s.apkPath
            else -> prefs.pendingUpdateApkPath
          }
        if (info != null && BuildConfig.VERSION_CODE >= info.versionCode) {
          onClearPendingUpdate()
          state = UpdateCenterState.UpToDate
        } else if (info != null && targetPath.isNotBlank() && File(targetPath).exists()) {
          onMarkInstallCancelled(true)
          state = UpdateCenterState.InstallCancelled(info, targetPath)
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  val dorryExpression =
    when (state) {
      is UpdateCenterState.UpToDate -> DorryExpression.CELEBRATING
      is UpdateCenterState.ReadyToInstall -> DorryExpression.CELEBRATING
      is UpdateCenterState.Available -> DorryExpression.CELEBRATING
      is UpdateCenterState.Downloading, is UpdateCenterState.Resuming -> DorryExpression.ENCOURAGING
      is UpdateCenterState.Verifying -> DorryExpression.THINKING
      is UpdateCenterState.DownloadFailed, is UpdateCenterState.VerificationFailed, is UpdateCenterState.InstallFailed ->
        DorryExpression.WARNING
      is UpdateCenterState.Offline, is UpdateCenterState.Paused, is UpdateCenterState.InstallCancelled ->
        DorryExpression.STUDYING
      else -> DorryExpression.AI_ASSISTANT
    }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "مركز التحديثات",
              fontWeight = FontWeight.ExtraBold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("update_center_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            IconButton(
              onClick = ::runCheck,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("update_center_refresh"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "فحص التحديثات")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Hero Banner Card (Royal Blue + Deep Navy + Gold inspired by Reference Image 2)
          item {
            Surface(
              shape = RoundedCornerShape(28.dp),
              color = Color.Transparent,
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.38f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(
                      Brush.linearGradient(
                        listOf(DeepNavy, RoyalBlue, Color(0xFF1D4ED8))
                      )
                    )
                    .padding(18.dp),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    DorryMascot(
                      expression = dorryExpression,
                      size = 84.dp,
                    )
                    Column(
                      horizontalAlignment = Alignment.End,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = "دروسي • DUROOSY",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                      )
                      Text(
                        text = statusBadgeLabel(state),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent,
                      )
                    }
                  }

                  val targetVersionName =
                    when (val s = state) {
                      is UpdateCenterState.Available -> s.info.versionName
                      is UpdateCenterState.Downloading -> s.info.versionName
                      is UpdateCenterState.Paused -> s.info.versionName
                      is UpdateCenterState.Resuming -> s.info.versionName
                      is UpdateCenterState.Verifying -> s.info.versionName
                      is UpdateCenterState.ReadyToInstall -> s.info.versionName
                      is UpdateCenterState.InstallCancelled -> s.info.versionName
                      else -> null
                    }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    VersionChipCard(
                      label = "الإصدار الحالي",
                      version = BuildConfig.VERSION_NAME,
                      highlighted = false,
                      modifier = Modifier.weight(1f),
                    )
                    if (targetVersionName != null) {
                      VersionChipCard(
                        label = "الإصدار الجديد",
                        version = targetVersionName,
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                      )
                    } else {
                      VersionChipCard(
                        label = "آخر فحص",
                        version = formatLastCheck(prefs.lastUpdateCheckMillis),
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }
            }
          }

          // State-specific active panel
          item {
            GlowingGlassCard(
              accentColor =
                when (state) {
                  is UpdateCenterState.ReadyToInstall, is UpdateCenterState.UpToDate -> DoneEmerald
                  is UpdateCenterState.DownloadFailed,
                  is UpdateCenterState.VerificationFailed,
                  is UpdateCenterState.InstallFailed -> UrgentCoral
                  is UpdateCenterState.Available -> GoldAccent
                  else -> RoyalBlueBright
                },
            ) {
              when (val s = state) {
                is UpdateCenterState.Checking -> {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Column {
                      Text("جارٍ التحقق من وجود تحديثات...", fontWeight = FontWeight.Bold)
                      Text(
                        "نتحقق من الإصدارات الرسمية المنشورة على GitHub Releases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }

                is UpdateCenterState.UpToDate -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.CheckCircle,
                    tint = DoneEmerald,
                    title = "أنت على أحدث إصدار",
                    body = "لديك أحدث نسخة من تطبيق دروسي (${BuildConfig.VERSION_NAME}).",
                  )
                }

                is UpdateCenterState.NotConfigured -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.SystemUpdate,
                    tint = SkyBlueAccent,
                    title = "جاهز للربط بمستودع GitHub",
                    body = s.message,
                  )
                }

                is UpdateCenterState.Offline -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.WifiOff,
                    tint = GoldAccent,
                    title = "لا يوجد اتصال بالإنترنت",
                    body = s.message,
                  )
                  Spacer(Modifier.height(10.dp))
                  Button(onClick = ::runCheck, modifier = Modifier.fillMaxWidth().testTag("update_retry_btn")) {
                    Text("إعادة المحاولة")
                  }
                }

                is UpdateCenterState.Available -> {
                  if (s.isForced) {
                    Surface(
                      color = GoldAccent.copy(alpha = 0.16f),
                      shape = RoundedCornerShape(14.dp),
                      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                      modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = GoldAccent)
                          Text("تحديث مهم ومطلوب للتوافق", fontWeight = FontWeight.Bold, color = GoldAccent)
                        }
                        Text(
                          "هذا الإصدار يحتوي على تحسينات أمان وتوافق أساسية. لن تُفقد بياناتك المحلية ويمكنك دائماً تصدير نسخة احتياطية قبل التحديث.",
                          style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(
                          onClick = onOpenBackupExport,
                          modifier = Modifier.testTag("update_backup_before_btn"),
                        ) {
                          Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("حفظ نسخة احتياطية الآن")
                        }
                      }
                    }
                  }

                  Text(
                    "تحديث جديد متاح (${s.info.versionName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    "الحجم: ${UpdateVersionComparator.formatBytesMb(s.info.sizeBytes)}" +
                      if (s.info.releaseDate.isNotBlank()) " • التاريخ: ${s.info.releaseDate}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(12.dp))
                  Button(
                    onClick = {
                      lastKnownInfo = s.info
                      UpdateScheduler.enqueueDownload(context, s.info, prefs.wifiOnlyUpdates)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_download_btn"),
                    shape = RoundedCornerShape(16.dp),
                  ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تنزيل التحديث الآن", fontWeight = FontWeight.Bold)
                  }
                }

                is UpdateCenterState.Downloading, is UpdateCenterState.Resuming -> {
                  val bytes = if (s is UpdateCenterState.Downloading) s.bytesDownloaded else (s as UpdateCenterState.Resuming).bytesDownloaded
                  val total = if (s is UpdateCenterState.Downloading) s.totalBytes else (s as UpdateCenterState.Resuming).totalBytes
                  val pct = if (s is UpdateCenterState.Downloading) s.percent else UpdateVersionComparator.computePercent(bytes, total)
                  val speed = if (s is UpdateCenterState.Downloading) s.speedBytesPerSec else 0L
                  val eta = if (s is UpdateCenterState.Downloading) s.etaSeconds else null
                  val title = if (s is UpdateCenterState.Resuming) "جارٍ استئناف التنزيل..." else "جارٍ تنزيل التحديث..."

                  val animPct by animateFloatAsState(
                    targetValue = (pct / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(300),
                    label = "dl_pct",
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                      Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                          color = RoyalBlue.copy(alpha = 0.22f),
                          startAngle = 0f,
                          sweepAngle = 360f,
                          useCenter = false,
                          style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                          brush = Brush.sweepGradient(listOf(RoyalBlueBright, SkyBlueAccent, GoldAccent, RoyalBlueBright)),
                          startAngle = -90f,
                          sweepAngle = 360f * animPct,
                          useCenter = false,
                          style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        )
                      }
                      Text("$pct%", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                      LinearProgressIndicator(
                        progress = { animPct },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                      )
                    }
                  }
                  Spacer(Modifier.height(12.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    TelemetryChip(
                      icon = Icons.Filled.Storage,
                      text = "${UpdateVersionComparator.formatBytesMb(bytes)} / ${UpdateVersionComparator.formatBytesMb(total)}",
                    )
                    TelemetryChip(
                      icon = Icons.Filled.Speed,
                      text = UpdateVersionComparator.formatSpeed(speed),
                    )
                    TelemetryChip(
                      icon = Icons.Filled.Timer,
                      text = UpdateVersionComparator.formatEtaArabic(eta),
                    )
                  }
                  Spacer(Modifier.height(12.dp))
                  OutlinedButton(
                    onClick = { UpdateScheduler.pauseDownload(context) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_pause_btn"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(Icons.Filled.Pause, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("إيقاف مؤقت")
                  }
                }

                is UpdateCenterState.Paused -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.Pause,
                    tint = GoldAccent,
                    title = "تم إيقاف التنزيل مؤقتاً",
                    body = "${UpdateVersionComparator.formatBytesMb(s.bytesDownloaded)} من ${UpdateVersionComparator.formatBytesMb(s.totalBytes)} — ${s.reason}",
                  )
                  Spacer(Modifier.height(10.dp))
                  Button(
                    onClick = { UpdateScheduler.enqueueDownload(context, s.info, prefs.wifiOnlyUpdates) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_resume_btn"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("استئناف التنزيل")
                  }
                }

                is UpdateCenterState.Verifying -> {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(30.dp))
                    Column {
                      Text("جارٍ التحقق الأمني من الملف...", fontWeight = FontWeight.Bold)
                      Text(s.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }

                is UpdateCenterState.ReadyToInstall -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.VerifiedUser,
                    tint = DoneEmerald,
                    title = "التحديث جاهز للتثبيت بأمان",
                    body = "تم التحقق من بصمة SHA-256 وهوية الحزمة وشهادة التوقيع المطابقة للتطبيق الأصلي.",
                  )
                  Spacer(Modifier.height(12.dp))
                  Button(
                    onClick = {
                      if (!UpdateRepository.canInstallUnknownPackages(context)) {
                        UpdateRepository.openInstallPermissionSettings(context)
                      } else {
                        val launched = UpdateRepository.launchApkInstaller(context, File(s.apkPath))
                        if (launched) {
                          awaitingInstallerReturn = true
                        } else {
                          state = UpdateCenterState.InstallFailed(s.info, s.apkPath, "تعذر فتح مثبّت النظام. حاول مجدداً.")
                        }
                      }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DoneEmerald, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_install_now_btn"),
                    shape = RoundedCornerShape(16.dp),
                  ) {
                    Icon(Icons.Filled.InstallMobile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                      if (UpdateRepository.canInstallUnknownPackages(context)) "تثبيت الآن"
                      else "السماح بتثبيت التطبيقات ثم التحديث",
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }

                is UpdateCenterState.InstallCancelled -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.WarningAmber,
                    tint = GoldAccent,
                    title = "التحديث بانتظار التثبيت",
                    body = s.message,
                  )
                  Spacer(Modifier.height(12.dp))
                  Button(
                    onClick = {
                      if (!UpdateRepository.canInstallUnknownPackages(context)) {
                        UpdateRepository.openInstallPermissionSettings(context)
                      } else {
                        val launched = UpdateRepository.launchApkInstaller(context, File(s.apkPath))
                        if (launched) {
                          awaitingInstallerReturn = true
                          onMarkInstallCancelled(false)
                        } else {
                          state = UpdateCenterState.InstallFailed(s.info, s.apkPath, "تعذر فتح مثبّت النظام.")
                        }
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_install_pending_btn"),
                    shape = RoundedCornerShape(16.dp),
                  ) {
                    Icon(Icons.Filled.InstallMobile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تثبيت الآن", fontWeight = FontWeight.Bold)
                  }
                }

                is UpdateCenterState.DownloadFailed -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.ErrorOutline,
                    tint = UrgentCoral,
                    title = "تعذر إكمال التنزيل",
                    body = s.message,
                  )
                  Spacer(Modifier.height(10.dp))
                  Button(
                    onClick = {
                      val info = s.info
                      if (info != null) UpdateScheduler.enqueueDownload(context, info, prefs.wifiOnlyUpdates)
                      else runCheck()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                  ) {
                    Text("إعادة المحاولة")
                  }
                }

                is UpdateCenterState.VerificationFailed -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.Security,
                    tint = UrgentCoral,
                    title = "فشل التحقق الأمني",
                    body = s.message,
                  )
                  Spacer(Modifier.height(10.dp))
                  OutlinedButton(onClick = ::runCheck, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("إعادة التحقق من GitHub")
                  }
                }

                is UpdateCenterState.InstallFailed -> {
                  StatusMessageBlock(
                    icon = Icons.Filled.ErrorOutline,
                    tint = UrgentCoral,
                    title = "تعذر بدء التثبيت",
                    body = s.message,
                  )
                  Spacer(Modifier.height(10.dp))
                  Button(
                    onClick = {
                      if (!UpdateRepository.canInstallUnknownPackages(context)) {
                        UpdateRepository.openInstallPermissionSettings(context)
                      } else {
                        UpdateRepository.launchApkInstaller(context, File(s.apkPath))
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                  ) {
                    Text("المحاولة مرة أخرى")
                  }
                }
              }
            }
          }

          // Changelog feature chips when available
          val changelogItems = lastKnownInfo?.changelogAr.orEmpty()
          if (changelogItems.isNotEmpty()) {
            item {
              GlowingGlassCard(accentColor = GoldAccent.copy(alpha = 0.7f)) {
                Text(
                  text = "مميزات التحديث (${lastKnownInfo?.versionName.orEmpty()})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  changelogItems.forEach { note ->
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                      Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          // Security guarantee strip
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
              border = BorderStroke(1.dp, DoneEmerald.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = DoneEmerald)
                Text(
                  text = "يتم التحقق من HTTPS وبصمة SHA-256 وهوية الحزمة وشهادة التوقيع قبل فتح مثبّت Android الرسمي.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Compact Update Preferences
          item {
            GlowingGlassCard {
              Text("إعدادات التحديثات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(8.dp))
              UpdateToggleRow(
                title = "التحقق التلقائي من التحديثات",
                checked = prefs.autoCheckUpdates,
                testTag = "toggle_auto_check",
              ) { onUpdateSettingsChange(it, prefs.autoDownloadUpdates, prefs.wifiOnlyUpdates, prefs.updateNotificationsEnabled) }
              UpdateToggleRow(
                title = "التنزيل التلقائي في الخلفية",
                checked = prefs.autoDownloadUpdates,
                testTag = "toggle_auto_download",
              ) { onUpdateSettingsChange(prefs.autoCheckUpdates, it, prefs.wifiOnlyUpdates, prefs.updateNotificationsEnabled) }
              UpdateToggleRow(
                title = "عبر Wi-Fi فقط",
                checked = prefs.wifiOnlyUpdates,
                testTag = "toggle_wifi_only",
              ) { onUpdateSettingsChange(prefs.autoCheckUpdates, prefs.autoDownloadUpdates, it, prefs.updateNotificationsEnabled) }
              UpdateToggleRow(
                title = "إشعارات التحديثات الجديدة",
                checked = prefs.updateNotificationsEnabled,
                testTag = "toggle_update_notifs",
              ) { onUpdateSettingsChange(prefs.autoCheckUpdates, prefs.autoDownloadUpdates, prefs.wifiOnlyUpdates, it) }
            }
          }
        }
      }
    }
  }
}

private fun statusBadgeLabel(state: UpdateCenterState): String =
  when (state) {
    is UpdateCenterState.Checking -> "جارٍ الفحص..."
    is UpdateCenterState.UpToDate -> "أحدث إصدار"
    is UpdateCenterState.NotConfigured -> "بانتظار ربط GitHub"
    is UpdateCenterState.Offline -> "دون اتصال"
    is UpdateCenterState.Available -> if (state.isForced) "تحديث مطلوب" else "تحديث جديد متاح"
    is UpdateCenterState.Downloading -> "جارٍ التنزيل ${state.percent}%"
    is UpdateCenterState.Paused -> "متوقف مؤقتاً"
    is UpdateCenterState.Resuming -> "جارٍ الاستئناف"
    is UpdateCenterState.Verifying -> "تحقق أمني..."
    is UpdateCenterState.ReadyToInstall -> "جاهز للتثبيت"
    is UpdateCenterState.InstallCancelled -> "بانتظار التثبيت"
    is UpdateCenterState.DownloadFailed -> "فشل التنزيل"
    is UpdateCenterState.VerificationFailed -> "فشل التحقق"
    is UpdateCenterState.InstallFailed -> "فشل التثبيت"
  }

private fun formatLastCheck(millis: Long): String {
  if (millis <= 0L) return "الآن"
  return DateFormat.format("dd/MM HH:mm", Date(millis)).toString()
}

@Composable
private fun VersionChipCard(
  label: String,
  version: String,
  highlighted: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = if (highlighted) GoldAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, if (highlighted) GoldAccent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.22f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
      Text(
        text = version,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = if (highlighted) GoldAccent else Color.White,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun StatusMessageBlock(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  title: String,
  body: String,
) {
  Row(
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun TelemetryChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun UpdateToggleRow(
  title: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
