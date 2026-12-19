package com.example.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.data.StudyPreferencesRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

object UpdateNotifications {
  private const val CHANNEL_ID = "duroosy_updates_channel"
  const val NOTIF_ID_AVAILABLE = 5001
  const val NOTIF_ID_PROGRESS = 5002
  const val NOTIF_ID_READY = 5003
  const val NOTIF_ID_COMMUNITY_STATUS = 5004

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "تحديثات دروسي والمجتمع",
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = "إشعارات التحديثات الجديدة وتقدّم التنزيل وحالة اقتراحاتك."
          }
        nm.createNotificationChannel(channel)
      }
    }
  }

  private fun openAppIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    return PendingIntent.getActivity(
      context,
      900,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun showUpdateAvailable(context: Context, versionName: String, forced: Boolean) {
    ensureChannel(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val text =
      if (forced) "الإصدار $versionName متاح ومهم لاستمرار التوافق. افتح مركز التحديثات للتحديث."
      else "الإصدار $versionName من دروسي جاهز الآن بمزايا وتحسينات جديدة."
    val n =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle("تحديث جديد لدروسي ($versionName)")
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(openAppIntent(context))
        .setAutoCancel(true)
        .setOnlyAlertOnce(true)
        .build()
    nm.notify(NOTIF_ID_AVAILABLE, n)
  }

  fun showDownloadProgress(
    context: Context,
    versionName: String,
    percent: Int,
    bytesDownloaded: Long,
    totalBytes: Long,
  ) {
    ensureChannel(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val sub =
      if (totalBytes > 0L) {
        "${UpdateVersionComparator.formatBytesMb(bytesDownloaded)} / ${UpdateVersionComparator.formatBytesMb(totalBytes)}"
      } else {
        "$percent%"
      }
    val n =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle("جارٍ تنزيل دروسي $versionName")
        .setContentText(sub)
        .setProgress(100, percent.coerceIn(0, 100), totalBytes <= 0L)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setContentIntent(openAppIntent(context))
        .build()
    nm.notify(NOTIF_ID_PROGRESS, n)
  }

  fun cancelProgress(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    nm.cancel(NOTIF_ID_PROGRESS)
  }

  fun showReadyToInstall(context: Context, versionName: String) {
    ensureChannel(context)
    cancelProgress(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val n =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle("التحديث $versionName جاهز للتثبيت")
        .setContentText("تم التحقق من البصمة وشهادة التوقيع بنجاح. اضغط لفتح التثبيت.")
        .setContentIntent(openAppIntent(context))
        .setAutoCancel(true)
        .setOnlyAlertOnce(true)
        .build()
    nm.notify(NOTIF_ID_READY, n)
  }

  fun showCommunityStatusUpdate(context: Context, title: String, message: String) {
    ensureChannel(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val n =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle(title)
        .setContentText(message)
        .setContentIntent(openAppIntent(context))
        .setAutoCancel(true)
        .setOnlyAlertOnce(true)
        .build()
    nm.notify(NOTIF_ID_COMMUNITY_STATUS, n)
  }
}

class UpdateCheckWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val prefsRepo = StudyPreferencesRepository(applicationContext)
    val prefs = prefsRepo.preferences.first()
    if (!prefs.autoCheckUpdates || !UpdateConfig.isConfigured) {
      return Result.success()
    }
    if (prefs.wifiOnlyUpdates && !UpdateRepository.isWifiConnected(applicationContext)) {
      return Result.retry()
    }

    return when (val state = UpdateRepository.checkForUpdatesDetailed(applicationContext, BuildConfig.VERSION_CODE)) {
      is UpdateCenterState.Available -> {
        prefsRepo.setLastUpdateCheckMillis(System.currentTimeMillis())
        val info = state.info
        val shouldNotify =
          prefs.updateNotificationsEnabled &&
            prefs.lastNotifiedUpdateVersionCode < info.versionCode &&
            prefs.skippedUpdateVersionCode < info.versionCode
        if (shouldNotify) {
          UpdateNotifications.showUpdateAvailable(applicationContext, info.versionName, state.isForced)
          prefsRepo.setLastNotifiedUpdateVersionCode(info.versionCode)
        }
        if (prefs.autoDownloadUpdates && (!prefs.wifiOnlyUpdates || UpdateRepository.isWifiConnected(applicationContext))) {
          UpdateScheduler.enqueueDownload(applicationContext, info, prefs.wifiOnlyUpdates)
        }
        Result.success()
      }
      is UpdateCenterState.UpToDate -> {
        prefsRepo.setLastUpdateCheckMillis(System.currentTimeMillis())
        Result.success()
      }
      is UpdateCenterState.Offline -> Result.retry()
      else -> Result.success()
    }
  }
}

class UpdateDownloadWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val rawInfo = inputData.getString(KEY_UPDATE_JSON) ?: return Result.failure()
    val info = runCatching { UpdateRepository.parseLatestJson(rawInfo) }.getOrNull() ?: return Result.failure()
    val prefsRepo = StudyPreferencesRepository(applicationContext)
    val prefs = prefsRepo.preferences.first()

    return try {
      val file =
        UpdateRepository.downloadAndVerifyApkResumable(
          context = applicationContext,
          info = info,
          isCancelledCheck = { isStopped },
          onTelemetry = { telemetry ->
            setProgressAsync(
              Data.Builder()
                .putString(PROGRESS_PHASE, "DOWNLOADING")
                .putInt(PROGRESS_PERCENT, telemetry.percent)
                .putLong(PROGRESS_BYTES, telemetry.bytesDownloaded)
                .putLong(PROGRESS_TOTAL, telemetry.totalBytes)
                .putLong(PROGRESS_SPEED, telemetry.speedBytesPerSec)
                .putLong(PROGRESS_ETA, telemetry.etaSeconds ?: -1L)
                .build()
            )
            if (prefs.updateNotificationsEnabled) {
              UpdateNotifications.showDownloadProgress(
                applicationContext,
                info.versionName,
                telemetry.percent,
                telemetry.bytesDownloaded,
                telemetry.totalBytes,
              )
            }
          },
          onVerifying = {
            setProgressAsync(
              Data.Builder().putString(PROGRESS_PHASE, "VERIFYING").putInt(PROGRESS_PERCENT, 99).build()
            )
          },
        )
      prefsRepo.savePendingVerifiedUpdate(
        apkPath = file.absolutePath,
        versionCode = info.versionCode,
        versionName = info.versionName,
        sha256 = info.sha256,
        installCancelled = false,
      )
      if (prefs.updateNotificationsEnabled) {
        UpdateNotifications.showReadyToInstall(applicationContext, info.versionName)
      }
      Result.success(
        Data.Builder()
          .putString(OUTPUT_APK_PATH, file.absolutePath)
          .putInt(OUTPUT_VERSION_CODE, info.versionCode)
          .build()
      )
    } catch (ce: CancellationException) {
      UpdateNotifications.cancelProgress(applicationContext)
      val partial = UpdateRepository.partialApkFile(applicationContext, info.versionCode)
      prefsRepo.saveUpdateProgress(
        statusKey = "PAUSED",
        downloadedBytes = if (partial.exists()) partial.length() else 0L,
        totalBytes = info.sizeBytes,
        versionCode = info.versionCode,
        versionName = info.versionName,
      )
      throw ce
    } catch (e: Exception) {
      UpdateNotifications.cancelProgress(applicationContext)
      val msg = e.localizedMessage ?: "تعذر تنزيل أو التحقق من التحديث"
      val isVerificationError =
        msg.contains("SHA-256") || msg.contains("شهادة") || msg.contains("هوية الحزمة") || msg.contains("تالف")
      if (!isVerificationError && runAttemptCount < 2) {
        Result.retry()
      } else {
        Result.failure(Data.Builder().putString(OUTPUT_ERROR, msg).putBoolean(OUTPUT_IS_VERIFY_ERROR, isVerificationError).build())
      }
    }
  }

  companion object {
    const val KEY_UPDATE_JSON = "update_info_json"
    const val PROGRESS_PHASE = "phase"
    const val PROGRESS_PERCENT = "percent"
    const val PROGRESS_BYTES = "bytes"
    const val PROGRESS_TOTAL = "total"
    const val PROGRESS_SPEED = "speed"
    const val PROGRESS_ETA = "eta"
    const val OUTPUT_APK_PATH = "apk_path"
    const val OUTPUT_VERSION_CODE = "version_code"
    const val OUTPUT_ERROR = "error"
    const val OUTPUT_IS_VERIFY_ERROR = "is_verify_error"
  }
}

object UpdateScheduler {
  private const val WORK_PERIODIC_CHECK = "duroosy_periodic_update_check"
  private const val WORK_DOWNLOAD = "duroosy_update_download"

  fun encodeUpdateInfoJson(info: UpdateInfo): String =
    JSONObject()
      .put("versionName", info.versionName)
      .put("versionCode", info.versionCode)
      .put("apkUrl", info.apkUrl)
      .put("sha256", info.sha256)
      .put("sizeBytes", info.sizeBytes)
      .put("minSupportedVersionCode", info.minSupportedVersionCode)
      .put("forceUpdate", info.forceUpdate)
      .put("releaseDate", info.releaseDate)
      .put("changelogAr", JSONArray(info.changelogAr))
      .put("changelogEn", JSONArray(info.changelogEn))
      .toString()

  fun schedulePeriodicCheck(context: Context, enabled: Boolean, wifiOnly: Boolean) {
    val wm = WorkManager.getInstance(context)
    if (!enabled) {
      wm.cancelUniqueWork(WORK_PERIODIC_CHECK)
      return
    }
    val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
    val constraints = Constraints.Builder().setRequiredNetworkType(networkType).build()
    val request =
      PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
        .build()
    wm.enqueueUniquePeriodicWork(WORK_PERIODIC_CHECK, ExistingPeriodicWorkPolicy.KEEP, request)
  }

  fun enqueueDownload(context: Context, info: UpdateInfo, wifiOnly: Boolean) {
    val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
    val constraints = Constraints.Builder().setRequiredNetworkType(networkType).build()
    val data = Data.Builder().putString(UpdateDownloadWorker.KEY_UPDATE_JSON, encodeUpdateInfoJson(info)).build()
    val request =
      OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
        .setInputData(data)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(WORK_DOWNLOAD, ExistingWorkPolicy.REPLACE, request)
  }

  fun pauseDownload(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(WORK_DOWNLOAD)
  }

  fun observeDownloadWork(context: Context): Flow<List<WorkInfo>> =
    WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WORK_DOWNLOAD)
}
