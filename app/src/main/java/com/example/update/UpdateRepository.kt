package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class DownloadTelemetry(
  val bytesDownloaded: Long,
  val totalBytes: Long,
  val speedBytesPerSec: Long,
  val etaSeconds: Long?,
  val percent: Int,
)

object UpdateRepository {

  private const val CONNECT_TIMEOUT_MS = 12_000
  private const val READ_TIMEOUT_MS = 25_000
  private const val MAX_JSON_BYTES = 128 * 1024
  private const val MAX_APK_BYTES = 180L * 1024L * 1024L
  private const val MIN_EXTRA_FREE_BYTES = 20L * 1024L * 1024L

  /**
   * Parses `latest.json` supporting both the canonical keys (`changelogAr`, `minSupportedVersionCode`, `releaseDate`)
   * and alias keys (`releaseNotesAr`, `minimumSupportedVersion`, `publishedAt`).
   */
  fun parseLatestJson(rawJson: String): UpdateInfo {
    val root = JSONObject(rawJson)
    val versionCode = root.getInt("versionCode")
    val versionName = root.getString("versionName").trim()
    val apkUrl = root.getString("apkUrl").trim()
    require(versionCode > 0 && versionName.isNotBlank()) { "بيانات الإصدار في latest.json غير صالحة" }
    require(UpdateVersionComparator.isAllowedApkUrl(apkUrl)) {
      "رابط التحديث يجب أن يكون عبر HTTPS من GitHub Releases"
    }
    val sha256 = root.optString("sha256", "").trim().lowercase()
    require(sha256.length == 64 && sha256.all { it in '0'..'9' || it in 'a'..'f' }) {
      "بصمة SHA-256 غير صالحة في ملف التحديث"
    }

    val arNotes = mutableListOf<String>()
    val arArray = root.optJSONArray("releaseNotesAr") ?: root.optJSONArray("changelogAr")
    if (arArray != null) {
      for (i in 0 until arArray.length()) {
        val line = arArray.optString(i).trim()
        if (line.isNotEmpty()) arNotes.add(line)
      }
    } else {
      val singleNote = root.optString("releaseNotesAr", root.optString("changelogAr", "")).trim()
      if (singleNote.isNotEmpty()) {
        singleNote.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }
          .filter { it.isNotEmpty() }
          .forEach { arNotes.add(it) }
      }
    }

    val enNotes = mutableListOf<String>()
    val enArray = root.optJSONArray("changelogEn") ?: root.optJSONArray("releaseNotesEn")
    enArray?.let { arr ->
      for (i in 0 until arr.length()) {
        val line = arr.optString(i).trim()
        if (line.isNotEmpty()) enNotes.add(line)
      }
    }

    val minSupported =
      when {
        root.has("minSupportedVersionCode") -> root.optInt("minSupportedVersionCode", 1)
        root.has("minimumSupportedVersion") -> root.optInt("minimumSupportedVersion", 1)
        else -> 1
      }.coerceAtLeast(1)

    val releaseDate =
      root.optString("publishedAt", "").trim().ifBlank { root.optString("releaseDate", "").trim() }

    return UpdateInfo(
      versionName = versionName,
      versionCode = versionCode,
      apkUrl = apkUrl,
      sha256 = sha256,
      sizeBytes = root.optLong("sizeBytes", 0L).coerceAtLeast(0L),
      minSupportedVersionCode = minSupported,
      forceUpdate = root.optBoolean("forceUpdate", false),
      releaseDate = releaseDate,
      changelogAr = arNotes,
      changelogEn = enNotes,
    )
  }

  fun isNetworkAvailable(context: Context): Boolean {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }

  fun isWifiConnected(context: Context): Boolean {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val net = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(net) ?: return false
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }.getOrDefault(false)
  }

  fun computeFileSha256(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buf = ByteArray(16 * 1024)
      var r = input.read(buf)
      while (r > 0) {
        md.update(buf, 0, r)
        r = input.read(buf)
      }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
  }

  fun updatesDirectory(context: Context): File = File(context.cacheDir, "updates").apply { mkdirs() }

  fun targetApkFile(context: Context, versionCode: Int): File =
    File(updatesDirectory(context), "duroosy-$versionCode.apk")

  fun partialApkFile(context: Context, versionCode: Int): File =
    File(updatesDirectory(context), "duroosy-$versionCode.apk.part")

  fun cleanupOldUpdateFiles(context: Context, keepVersionCode: Int) {
    runCatching {
      updatesDirectory(context).listFiles()?.forEach { f ->
        if (!f.name.contains("-$keepVersionCode.")) {
          f.delete()
        }
      }
    }
  }

  fun hasEnoughFreeSpace(context: Context, requiredBytes: Long): Boolean {
    if (requiredBytes <= 0L) return true
    return runCatching {
      val dir = updatesDirectory(context)
      val stat = StatFs(dir.absolutePath)
      val available = stat.availableBytes
      available >= requiredBytes + MIN_EXTRA_FREE_BYTES
    }.getOrDefault(true)
  }

  @Suppress("DEPRECATION")
  fun extractSigningCertDigests(packageInfo: PackageInfo): Set<String> {
    val md = MessageDigest.getInstance("SHA-256")
    val sigBytesList =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = packageInfo.signingInfo ?: return emptySet()
        val sigs = if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        sigs?.map { it.toByteArray() } ?: emptyList()
      } else {
        packageInfo.signatures?.map { it.toByteArray() } ?: emptyList()
      }
    return sigBytesList.map { bytes ->
      md.reset()
      md.digest(bytes).joinToString("") { "%02x".format(it) }
    }.toSet()
  }

  @Suppress("DEPRECATION")
  fun getPackageVersionCode(packageInfo: PackageInfo): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      packageInfo.longVersionCode.toInt()
    } else {
      packageInfo.versionCode
    }
  }

  /**
   * Full strict APK verification before opening Android's Package Installer:
   * 1. Expected SHA-256 digest match.
   * 2. Valid APK archive parseable by PackageManager.
   * 3. Exact packageName match.
   * 4. Archive versionCode strictly newer than installed versionCode.
   * 5. Signing certificate SHA-256 digest matches the currently installed app.
   */
  @Suppress("DEPRECATION")
  fun verifyDownloadedApk(
    context: Context,
    apkFile: File,
    expectedSha256: String,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
  ): ApkVerificationResult {
    if (!apkFile.exists() || apkFile.length() == 0L) {
      return ApkVerificationResult(false, VerificationErrorReason.INVALID_ARCHIVE)
    }

    val actualSha =
      runCatching { computeFileSha256(apkFile) }.getOrNull()
        ?: return ApkVerificationResult(false, VerificationErrorReason.INVALID_ARCHIVE)

    if (!actualSha.equals(expectedSha256.trim(), ignoreCase = true)) {
      return ApkVerificationResult(false, VerificationErrorReason.SHA256_MISMATCH, "Expected=$expectedSha256 Actual=$actualSha")
    }

    val pm = context.packageManager
    val flags =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_META_DATA
      } else {
        PackageManager.GET_SIGNATURES or PackageManager.GET_META_DATA
      }

    val archiveInfo =
      pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        ?: return ApkVerificationResult(false, VerificationErrorReason.INVALID_ARCHIVE)

    if (archiveInfo.packageName != context.packageName) {
      return ApkVerificationResult(
        false,
        VerificationErrorReason.PACKAGE_MISMATCH,
        "Archive=${archiveInfo.packageName}",
      )
    }

    val archiveVersionCode = getPackageVersionCode(archiveInfo)
    if (!UpdateVersionComparator.isNewer(currentVersionCode, archiveVersionCode)) {
      return ApkVerificationResult(
        false,
        VerificationErrorReason.VERSION_NOT_NEWER,
        "Archive=$archiveVersionCode Current=$currentVersionCode",
      )
    }

    val installedInfo =
      runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull()
        ?: return ApkVerificationResult(false, VerificationErrorReason.SIGNATURE_MISMATCH, "Installed info missing")

    val installedDigests = extractSigningCertDigests(installedInfo)
    val archiveDigests = extractSigningCertDigests(archiveInfo)
    if (installedDigests.isEmpty() || archiveDigests.isEmpty() || installedDigests.intersect(archiveDigests).isEmpty()) {
      return ApkVerificationResult(false, VerificationErrorReason.SIGNATURE_MISMATCH)
    }

    return ApkVerificationResult(isValid = true)
  }

  /** Legacy-compatible check helper used by UpdateStatusDialog callers. */
  suspend fun checkForUpdates(
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
  ): UpdateState =
    when (val center = checkForUpdatesDetailed(currentVersionCode = currentVersionCode)) {
      is UpdateCenterState.NotConfigured -> UpdateState.NotConfigured(center.message)
      is UpdateCenterState.Available -> UpdateState.Available(center.info)
      is UpdateCenterState.UpToDate -> UpdateState.UpToDate
      is UpdateCenterState.Offline -> UpdateState.Error(center.message)
      is UpdateCenterState.DownloadFailed -> UpdateState.Error(center.message)
      is UpdateCenterState.VerificationFailed -> UpdateState.Error(center.message)
      else -> UpdateState.Error("تعذر التحقق من التحديثات الآن.")
    }

  /** Detailed check returning exact UpdateCenterState values including Offline & forceUpdate. */
  suspend fun checkForUpdatesDetailed(
    context: Context? = null,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
  ): UpdateCenterState =
    withContext(Dispatchers.IO) {
      if (!UpdateConfig.isConfigured) {
        return@withContext UpdateCenterState.NotConfigured(
          "نظام التحديث الذكي جاهز بالكامل. لتفعيله فعلياً اربط مستودع GitHub الرسمي داخل UpdateConfig."
        )
      }
      if (context != null && !isNetworkAvailable(context)) {
        return@withContext UpdateCenterState.Offline("لا يوجد اتصال بالإنترنت حالياً. تحقق من الشبكة ثم حاول مجدداً.")
      }
      runCatching {
        val conn = (URL(UpdateConfig.latestJsonUrl).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = CONNECT_TIMEOUT_MS
          readTimeout = READ_TIMEOUT_MS
          setRequestProperty("Accept", "application/json")
        }
        try {
          val code = conn.responseCode
          if (code == 404) {
            return@runCatching UpdateCenterState.DownloadFailed(null, "لم يتم نشر ملف latest.json على GitHub بعد.")
          }
          if (code == 403 || code == 429) {
            return@runCatching UpdateCenterState.DownloadFailed(null, "تم الوصول للحد المؤقت لطلبات GitHub، حاول لاحقاً.")
          }
          if (code !in 200..299) {
            return@runCatching UpdateCenterState.DownloadFailed(null, "تعذر الاتصال بخادم التحديث (رمز $code).")
          }
          val body =
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
              val chars = CharArray(MAX_JSON_BYTES)
              val len = reader.read(chars)
              if (len <= 0) "" else String(chars, 0, len)
            }
          val info = parseLatestJson(body)
          if (UpdateVersionComparator.isNewer(currentVersionCode, info.versionCode)) {
            val forced = UpdateVersionComparator.isForceRequired(currentVersionCode, info)
            UpdateCenterState.Available(info, isForced = forced)
          } else {
            UpdateCenterState.UpToDate
          }
        } finally {
          conn.disconnect()
        }
      }.getOrElse { err ->
        if (err is CancellationException) throw err
        UpdateCenterState.DownloadFailed(null, err.localizedMessage ?: "تعذر التحقق من التحديثات الآن.")
      }
    }

  /**
   * Resumable HTTP Range downloader with free-space check, skip-if-already-verified,
   * speed/ETA telemetry, and full security verification (SHA-256 + archive + package + version + signing cert).
   */
  suspend fun downloadAndVerifyApkResumable(
    context: Context,
    info: UpdateInfo,
    isCancelledCheck: () -> Boolean = { false },
    onTelemetry: (DownloadTelemetry) -> Unit = {},
    onVerifying: () -> Unit = {},
  ): File =
    withContext(Dispatchers.IO) {
      require(UpdateVersionComparator.isAllowedApkUrl(info.apkUrl)) {
        VerificationErrorReason.INSECURE_URL.messageAr
      }

      val target = targetApkFile(context, info.versionCode)
      if (target.exists()) {
        onVerifying()
        val existingCheck = verifyDownloadedApk(context, target, info.sha256)
        if (existingCheck.isValid) {
          val sz = target.length()
          onTelemetry(DownloadTelemetry(sz, sz, 0L, 0L, 100))
          return@withContext target
        } else {
          target.delete()
        }
      }

      if (!hasEnoughFreeSpace(context, info.sizeBytes)) {
        error(VerificationErrorReason.INSUFFICIENT_SPACE.messageAr)
      }

      val temp = partialApkFile(context, info.versionCode)
      val existingBytes = if (temp.exists()) temp.length() else 0L

      val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        instanceFollowRedirects = true
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = 45_000
        if (existingBytes > 0L) {
          setRequestProperty("Range", "bytes=$existingBytes-")
        }
      }

      try {
        val code = conn.responseCode
        val isResuming = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
        if (!isResuming && code !in 200..299) {
          if (code == 416) {
            temp.delete()
          }
          error("فشل تنزيل التحديث (رمز $code)")
        }

        val startOffset = if (isResuming) existingBytes else 0L
        if (!isResuming && temp.exists()) temp.delete()

        val responseLength = conn.contentLengthLong.takeIf { it > 0 } ?: 0L
        val expectedTotal =
          when {
            isResuming && responseLength > 0L -> startOffset + responseLength
            responseLength > 0L -> responseLength
            else -> info.sizeBytes
          }

        var downloaded = startOffset
        var lastReportTime = System.currentTimeMillis()
        var windowBytes = 0L
        var currentSpeed = 0L

        conn.inputStream.use { input ->
          FileOutputStream(temp, isResuming).use { fos ->
            val buf = ByteArray(16 * 1024)
            var read = input.read(buf)
            while (read > 0) {
              if (isCancelledCheck()) {
                throw CancellationException("Download paused by user")
              }
              downloaded += read
              windowBytes += read
              require(downloaded <= MAX_APK_BYTES) { "حجم ملف التحديث يتجاوز الحد المسموح" }
              fos.write(buf, 0, read)

              val now = System.currentTimeMillis()
              val elapsed = now - lastReportTime
              if (elapsed >= 350L) {
                currentSpeed = if (elapsed > 0L) (windowBytes * 1000L) / elapsed else 0L
                val pct = UpdateVersionComparator.computePercent(downloaded, expectedTotal).coerceAtMost(99)
                val eta = UpdateVersionComparator.estimateEtaSeconds(downloaded, expectedTotal, currentSpeed)
                onTelemetry(DownloadTelemetry(downloaded, expectedTotal, currentSpeed, eta, pct))
                lastReportTime = now
                windowBytes = 0L
              }
              read = input.read(buf)
            }
          }
        }
      } finally {
        conn.disconnect()
      }

      onVerifying()
      val verification = verifyDownloadedApk(context, temp, info.sha256)
      if (!verification.isValid) {
        temp.delete()
        error(verification.errorReason?.messageAr ?: VerificationErrorReason.INVALID_ARCHIVE.messageAr)
      }

      if (target.exists()) target.delete()
      if (!temp.renameTo(target)) {
        temp.copyTo(target, overwrite = true)
        temp.delete()
      }
      cleanupOldUpdateFiles(context, info.versionCode)
      val finalSize = target.length()
      onTelemetry(DownloadTelemetry(finalSize, finalSize, 0L, 0L, 100))
      target
    }

  suspend fun downloadAndVerifyApk(
    context: Context,
    info: UpdateInfo,
    onProgress: (Int) -> Unit,
  ): File = downloadAndVerifyApkResumable(
    context = context,
    info = info,
    onTelemetry = { onProgress(it.percent) },
  )

  fun canInstallUnknownPackages(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun openInstallPermissionSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
          data = Uri.parse("package:${context.packageName}")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(intent) }
    }
  }

  fun launchApkInstaller(context: Context, apkFile: File): Boolean {
    if (!apkFile.exists()) return false
    return runCatching {
      val uri =
        FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          apkFile,
        )
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/vnd.android.package-archive")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }
}
