package com.example.update

/**
 * Single centralized configuration for GitHub Releases auto-updates.
 * Replace GITHUB_OWNER and GITHUB_REPO with your real repository coordinates
 * before publishing releases (see GITHUB_RELEASE_GUIDE.md).
 */
object UpdateConfig {
  const val GITHUB_OWNER: String = "matyws380-cpu"
  const val GITHUB_REPO: String = "Duroosy-Em"
  const val LATEST_JSON_BRANCH: String = "main"

  val isConfigured: Boolean
    get() =
      GITHUB_OWNER.isNotBlank() &&
        !GITHUB_OWNER.startsWith("YOUR_") &&
        GITHUB_REPO.isNotBlank()

  val latestJsonUrl: String
    get() =
      "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/$LATEST_JSON_BRANCH/latest.json"
}

data class UpdateInfo(
  val versionName: String,
  val versionCode: Int,
  val apkUrl: String,
  val sha256: String,
  val sizeBytes: Long,
  val minSupportedVersionCode: Int,
  val forceUpdate: Boolean,
  val releaseDate: String,
  val changelogAr: List<String>,
  val changelogEn: List<String>,
)

/**
 * Backwards-compatible sealed interface retained for existing dialog/callers.
 */
sealed interface UpdateState {
  data object Idle : UpdateState
  data object Checking : UpdateState
  data object UpToDate : UpdateState
  data class NotConfigured(val message: String) : UpdateState
  data class Available(val info: UpdateInfo) : UpdateState
  data class Downloading(val info: UpdateInfo, val percent: Int) : UpdateState
  data class ReadyToInstall(val info: UpdateInfo, val apkPath: String) : UpdateState
  data class Error(val message: String) : UpdateState
}

/**
 * Full 12-state model for the Premium Update Center screen + WorkManager pipeline.
 */
sealed interface UpdateCenterState {
  data object Checking : UpdateCenterState
  data object UpToDate : UpdateCenterState
  data class NotConfigured(val message: String) : UpdateCenterState
  data class Offline(val message: String) : UpdateCenterState
  data class Available(val info: UpdateInfo, val isForced: Boolean = false) : UpdateCenterState
  data class Downloading(
    val info: UpdateInfo,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long? = null,
    val percent: Int = 0,
  ) : UpdateCenterState
  data class Paused(
    val info: UpdateInfo,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val reason: String = "تم إيقاف التنزيل مؤقتاً",
  ) : UpdateCenterState
  data class Resuming(
    val info: UpdateInfo,
    val bytesDownloaded: Long,
    val totalBytes: Long,
  ) : UpdateCenterState
  data class Verifying(
    val info: UpdateInfo,
    val message: String = "جارٍ التحقق من البصمة وشهادة التوقيع وسلامة الحزمة...",
  ) : UpdateCenterState
  data class ReadyToInstall(
    val info: UpdateInfo,
    val apkPath: String,
    val shaVerified: Boolean = true,
    val signatureVerified: Boolean = true,
  ) : UpdateCenterState
  data class InstallCancelled(
    val info: UpdateInfo,
    val apkPath: String,
    val message: String = "تم إلغاء التثبيت. الملف المتحقق منه ما زال محفوظاً وجاهزاً للتثبيت الآن.",
  ) : UpdateCenterState
  data class DownloadFailed(
    val info: UpdateInfo?,
    val message: String,
    val bytesDownloaded: Long = 0L,
  ) : UpdateCenterState
  data class VerificationFailed(
    val info: UpdateInfo?,
    val message: String,
  ) : UpdateCenterState
  data class InstallFailed(
    val info: UpdateInfo?,
    val apkPath: String,
    val message: String,
  ) : UpdateCenterState
}

enum class VerificationErrorReason(val messageAr: String) {
  SHA256_MISMATCH("بصمة SHA-256 غير مطابقة — تم حذف الملف لحمايتك."),
  INVALID_ARCHIVE("ملف APK تالف أو غير صالح."),
  PACKAGE_MISMATCH("هوية الحزمة لا تطابق تطبيق دروسي."),
  VERSION_NOT_NEWER("إصدار الملف ليس أحدث من الإصدار المثبّت حالياً."),
  SIGNATURE_MISMATCH("شهادة التوقيع لا تطابق النسخة الأصلية — تم رفض التثبيت لحمايتك."),
  INSECURE_URL("رابط التحديث غير آمن أو ليس من GitHub الرسمي."),
  INSUFFICIENT_SPACE("المساحة الحرة غير كافية لتنزيل التحديث."),
}

data class ApkVerificationResult(
  val isValid: Boolean,
  val errorReason: VerificationErrorReason? = null,
  val details: String = "",
)

object UpdateVersionComparator {
  /** Returns true when remote versionCode is strictly newer than the installed app. */
  fun isNewer(currentVersionCode: Int, remoteVersionCode: Int): Boolean =
    remoteVersionCode > currentVersionCode

  /** True if the installed version is below the minimum supported version or flagged mandatory. */
  fun isForceRequired(currentVersionCode: Int, info: UpdateInfo): Boolean =
    info.forceUpdate || currentVersionCode < info.minSupportedVersionCode

  /** Validates that an update download URL uses HTTPS and points to GitHub Releases. */
  fun isAllowedApkUrl(url: String): Boolean {
    val trimmed = url.trim().lowercase()
    if (!trimmed.startsWith("https://")) return false
    return trimmed.contains("github.com/") || trimmed.contains("githubusercontent.com/")
  }

  /** Computes download percentage safely (0..100). */
  fun computePercent(downloaded: Long, total: Long): Int {
    if (total <= 0L) return 0
    return ((downloaded.coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)
  }

  /** Estimates remaining seconds from remaining bytes and throughput. */
  fun estimateEtaSeconds(downloaded: Long, total: Long, speedBytesPerSec: Long): Long? {
    if (total <= 0L || speedBytesPerSec <= 0L) return null
    val remaining = (total - downloaded).coerceAtLeast(0L)
    if (remaining == 0L) return 0L
    return (remaining / speedBytesPerSec).coerceAtLeast(1L)
  }

  fun formatBytesMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 10.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.2f MB", mb)
  }

  fun formatSpeed(speedBytesPerSec: Long): String {
    if (speedBytesPerSec <= 0L) return "—"
    val mbps = speedBytesPerSec / (1024.0 * 1024.0)
    return if (mbps >= 1.0) String.format(java.util.Locale.US, "%.1f MB/s", mbps)
    else String.format(java.util.Locale.US, "%.0f KB/s", speedBytesPerSec / 1024.0)
  }

  fun formatEtaArabic(etaSeconds: Long?): String {
    if (etaSeconds == null || etaSeconds <= 0L) return "—"
    val mins = etaSeconds / 60L
    val secs = etaSeconds % 60L
    return when {
      mins >= 60 -> "أكثر من ساعة"
      mins >= 2 -> "$mins دقائق"
      mins == 1L -> if (secs > 15) "دقيقة و$secs ث" else "دقيقة واحدة"
      else -> "$secs ثانية"
    }
  }
}
