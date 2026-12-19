package com.example.curriculum

import android.content.Context
import android.os.StatFs
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

sealed interface PdfDownloadState {
  data object NotDownloaded : PdfDownloadState
  data class Downloading(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int,
  ) : PdfDownloadState
  data class Paused(val downloadedBytes: Long, val totalBytes: Long) : PdfDownloadState
  data class Downloaded(val filePath: String, val sizeBytes: Long) : PdfDownloadState
  data class Failed(val messageAr: String) : PdfDownloadState
}

object PdfLibraryManager {
  private const val BOOKS_DIR_NAME = "official_books_pdf"
  private val PDF_MAGIC = byteArrayOf('%'.code.toByte(), 'P'.code.toByte(), 'D'.code.toByte(), 'F'.code.toByte(), '-'.code.toByte())

  private val _states = MutableStateFlow<Map<String, PdfDownloadState>>(emptyMap())
  val states: StateFlow<Map<String, PdfDownloadState>> = _states.asStateFlow()

  private val activeJobs = ConcurrentHashMap<String, Job>()

  private fun booksDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, BOOKS_DIR_NAME)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  private fun safeFileName(assetId: String): String =
    assetId.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".pdf"

  fun targetFile(context: Context, assetId: String): File =
    File(booksDir(context), safeFileName(assetId))

  fun tempPartFile(context: Context, assetId: String): File =
    File(booksDir(context), safeFileName(assetId) + ".part")

  fun isValidPdfFile(file: File): Boolean {
    if (!file.exists() || file.length() < 64L) return false
    return runCatching {
      FileInputStream(file).use { input ->
        val header = ByteArray(5)
        val read = input.read(header)
        read == 5 && header.contentEquals(PDF_MAGIC)
      }
    }.getOrDefault(false)
  }

  fun availableStorageBytes(context: Context): Long =
    runCatching {
      val stat = StatFs(booksDir(context).path)
      stat.availableBytes
    }.getOrDefault(Long.MAX_VALUE)

  fun totalDownloadedBytes(context: Context): Long =
    runCatching {
      booksDir(context)
        .listFiles()
        ?.filter { it.isFile && it.name.endsWith(".pdf") }
        ?.sumOf { it.length() }
        ?: 0L
    }.getOrDefault(0L)

  fun refreshAssetStates(context: Context, assets: List<CurriculumPdfAsset>) {
    val snapshot = mutableMapOf<String, PdfDownloadState>()
    assets.forEach { asset ->
      val existing = _states.value[asset.assetId]
      if (existing is PdfDownloadState.Downloading) {
        snapshot[asset.assetId] = existing
      } else {
        val file = targetFile(context, asset.assetId)
        val part = tempPartFile(context, asset.assetId)
        when {
          isValidPdfFile(file) -> snapshot[asset.assetId] = PdfDownloadState.Downloaded(file.absolutePath, file.length())
          part.exists() && part.length() > 0L -> snapshot[asset.assetId] = PdfDownloadState.Paused(part.length(), asset.fileSizeBytes ?: 0L)
          else -> snapshot[asset.assetId] = PdfDownloadState.NotDownloaded
        }
      }
    }
    _states.value = snapshot
  }

  suspend fun downloadPdf(
    context: Context,
    asset: CurriculumPdfAsset,
    job: Job? = null,
  ): Result<File> = withContext(Dispatchers.IO) {
    if (!asset.isDirectPdf) {
      val msg = "هذا المصدر صفحة بوابة رسمية وليس رابط PDF مباشر — افتح الصفحة الرسمية لاختيار الكتاب."
      setState(asset.assetId, PdfDownloadState.Failed(msg))
      return@withContext Result.failure(IllegalArgumentException(msg))
    }
    if (!asset.sourceUrl.startsWith("https://")) {
      val msg = "تم رفض الرابط لأنه غير مشفّر (يجب أن يبدأ بـ https://)."
      setState(asset.assetId, PdfDownloadState.Failed(msg))
      return@withContext Result.failure(IllegalArgumentException(msg))
    }

    val existingTarget = targetFile(context, asset.assetId)
    if (isValidPdfFile(existingTarget)) {
      setState(asset.assetId, PdfDownloadState.Downloaded(existingTarget.absolutePath, existingTarget.length()))
      return@withContext Result.success(existingTarget)
    }

    // Prevent duplicate concurrent downloads of the same file
    if (activeJobs.containsKey(asset.assetId)) {
      return@withContext Result.failure(IllegalStateException("جاري تحميل هذا الملف بالفعل."))
    }
    if (job != null) activeJobs[asset.assetId] = job

    val minRequiredSpace = (asset.fileSizeBytes ?: (15L * 1024L * 1024L)) + (5L * 1024L * 1024L)
    if (availableStorageBytes(context) < minRequiredSpace) {
      activeJobs.remove(asset.assetId)
      val msg = "المساحة المتاحة على الجهاز غير كافية لتحميل الكتاب."
      setState(asset.assetId, PdfDownloadState.Failed(msg))
      return@withContext Result.failure(IllegalStateException(msg))
    }

    val partFile = tempPartFile(context, asset.assetId)
    val backupOldFile = File(booksDir(context), safeFileName(asset.assetId) + ".bak")
    var conn: HttpURLConnection? = null
    try {
      val resumeOffset = if (partFile.exists()) partFile.length() else 0L
      var currentUrl = asset.sourceUrl
      var code = -1
      var hops = 0
      val maxHops = 5
      while (hops <= maxHops) {
        if (!currentUrl.startsWith("https://")) {
          val msg = "تم رفض إعادة التوجيه إلى رابط غير مشفّر."
          setState(asset.assetId, PdfDownloadState.Failed(msg))
          return@withContext Result.failure(IllegalArgumentException(msg))
        }
        conn?.disconnect()
        val nextConn =
          (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            requestMethod = "GET"
            setRequestProperty("User-Agent", "DuroosyApp/5.0 (Android)")
            if (resumeOffset > 0L) {
              setRequestProperty("Range", "bytes=$resumeOffset-")
            }
          }
        conn = nextConn
        code = nextConn.responseCode
        if (code in listOf(301, 302, 303, 307, 308)) {
          val location = nextConn.getHeaderField("Location")?.trim()
          if (location.isNullOrEmpty()) {
            val msg = "تعذر متابعة رابط التحميل ($code)."
            setState(asset.assetId, PdfDownloadState.Failed(msg))
            return@withContext Result.failure(IllegalStateException(msg))
          }
          currentUrl = URL(URL(currentUrl), location).toString()
          hops++
          continue
        }
        break
      }
      if (conn == null || code !in listOf(200, 206)) {
        val msg = "تعذر تحميل الملف من المصدر ($code)."
        setState(asset.assetId, PdfDownloadState.Failed(msg))
        return@withContext Result.failure(IllegalStateException(msg))
      }

      val append = code == 206 && resumeOffset > 0L
      val contentLen = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
      val totalBytes = if (append && contentLen > 0L) resumeOffset + contentLen else (contentLen.takeIf { it > 0L } ?: asset.fileSizeBytes ?: 0L)
      var downloaded = if (append) resumeOffset else 0L

      setState(
        asset.assetId,
        PdfDownloadState.Downloading(
          downloadedBytes = downloaded,
          totalBytes = totalBytes,
          percent = computePercent(downloaded, totalBytes),
        ),
      )

      conn.inputStream.use { input ->
        FileOutputStream(partFile, append).use { output ->
          val buffer = ByteArray(16 * 1024)
          var lastEmit = 0L
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            downloaded += read
            val now = System.currentTimeMillis()
            if (now - lastEmit >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
              lastEmit = now
              setState(
                asset.assetId,
                PdfDownloadState.Downloading(
                  downloadedBytes = downloaded,
                  totalBytes = totalBytes,
                  percent = computePercent(downloaded, totalBytes),
                ),
              )
            }
          }
          output.flush()
        }
      }

      if (!isValidPdfFile(partFile)) {
        partFile.delete()
        val msg = "الملف المحمّل ليس PDF صالحاً — تم إلغاؤه لحماية المساحة."
        setState(asset.assetId, PdfDownloadState.Failed(msg))
        return@withContext Result.failure(IllegalStateException(msg))
      }

      // Safely keep old version until verified replacement succeeds
      if (existingTarget.exists()) {
        existingTarget.renameTo(backupOldFile)
      }
      val moved = partFile.renameTo(existingTarget)
      if (!moved) {
        if (backupOldFile.exists()) backupOldFile.renameTo(existingTarget)
        val msg = "تعذر حفظ الكتاب بعد اكتمال التحميل."
        setState(asset.assetId, PdfDownloadState.Failed(msg))
        return@withContext Result.failure(IllegalStateException(msg))
      }
      if (backupOldFile.exists()) backupOldFile.delete()

      setState(asset.assetId, PdfDownloadState.Downloaded(existingTarget.absolutePath, existingTarget.length()))
      Result.success(existingTarget)
    } catch (ce: CancellationException) {
      if (partFile.exists() && partFile.length() > 0L) {
        setState(asset.assetId, PdfDownloadState.Paused(partFile.length(), asset.fileSizeBytes ?: 0L))
      } else {
        setState(asset.assetId, PdfDownloadState.NotDownloaded)
      }
      throw ce
    } catch (e: Exception) {
      val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "فشل التحميل — تحقق من اتصال الإنترنت وأعد المحاولة."
      setState(asset.assetId, PdfDownloadState.Failed(msg))
      Result.failure(e)
    } finally {
      conn?.disconnect()
      activeJobs.remove(asset.assetId)
    }
  }

  fun pauseDownload(assetId: String) {
    activeJobs.remove(assetId)?.cancel()
  }

  fun deleteDownloadedPdf(context: Context, assetId: String): Boolean {
    pauseDownload(assetId)
    val f = targetFile(context, assetId)
    val p = tempPartFile(context, assetId)
    val deletedF = !f.exists() || f.delete()
    val deletedP = !p.exists() || p.delete()
    setState(assetId, PdfDownloadState.NotDownloaded)
    return deletedF && deletedP
  }

  private fun setState(assetId: String, state: PdfDownloadState) {
    _states.update { it + (assetId to state) }
  }

  private fun computePercent(downloaded: Long, total: Long): Int {
    if (total <= 0L) return 0
    return ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
  }

  fun formatSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb < 1.0) "${(bytes / 1024L).coerceAtLeast(1L)} KB" else String.format(java.util.Locale.US, "%.1f MB", mb)
  }
}
