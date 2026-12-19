package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PdfToolsHelper {
  const val MAX_IMAGES_PER_PDF = 10
  const val MAX_PDF_PAGES_PER_PART = 50
  const val MAX_AI_INLINE_BYTES = 18L * 1024L * 1024L

  data class PdfInspection(
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
  )

  data class CreatedHandoutFile(
    val filePath: String,
    val pageCount: Int,
    val sizeBytes: Long,
  )

  private fun handoutsDir(context: Context): File {
    val dir = File(context.filesDir, "handouts")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun inspectPdf(context: Context, uri: Uri): PdfInspection =
    withContext(Dispatchers.IO) {
      var displayName = "ملزمة جديدة"
      var sizeBytes = 0L
      context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) {
              val raw = cursor.getString(nameIdx)
              if (!raw.isNullOrBlank()) {
                displayName = raw.removeSuffix(".pdf").removeSuffix(".PDF")
              }
            }
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
              sizeBytes = cursor.getLong(sizeIdx)
            }
          }
        }

      val pfd =
        context.contentResolver.openFileDescriptor(uri, "r")
          ?: error("تعذر قراءة ملف PDF المحدد")
      val pageCount =
        pfd.use { descriptor ->
          PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
        }
      PdfInspection(displayName = displayName, pageCount = pageCount, sizeBytes = sizeBytes)
    }

  suspend fun renderPdfPageThumbnail(
    context: Context,
    uri: Uri,
    pageIndex0Based: Int,
    maxWidthPx: Int = 340,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
          renderPageFromDescriptor(pfd, pageIndex0Based, maxWidthPx)
        }
      }.getOrNull()
    }

  suspend fun renderLocalPdfPageThumbnail(
    filePath: String,
    pageIndex0Based: Int,
    maxWidthPx: Int = 340,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
        val file = File(filePath)
        if (!file.exists()) return@runCatching null
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          renderPageFromDescriptor(pfd, pageIndex0Based, maxWidthPx)
        }
      }.getOrNull()
    }

  private fun renderPageFromDescriptor(
    pfd: ParcelFileDescriptor,
    pageIndex0Based: Int,
    maxWidthPx: Int,
  ): Bitmap? {
    PdfRenderer(pfd).use { renderer ->
      if (renderer.pageCount == 0) return null
      val safeIndex = pageIndex0Based.coerceIn(0, renderer.pageCount - 1)
      renderer.openPage(safeIndex).use { page ->
        val ratio = page.height.toFloat() / max(1, page.width).toFloat()
        val width = maxWidthPx.coerceAtLeast(120)
        val height = (width * ratio).roundToInt().coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
      }
    }
  }

  suspend fun trimPdfToInternalFile(
    context: Context,
    uri: Uri,
    startPage1Based: Int,
    endPage1Based: Int,
  ): CreatedHandoutFile =
    withContext(Dispatchers.IO) {
      val outFile = File(handoutsDir(context), "pdf_${System.currentTimeMillis()}.pdf")
      try {
        val pfd =
          context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("تعذر فتح ملف PDF لقص الصفحات")

        pfd.use { descriptor ->
          val statBytes = descriptor.statSize
          PdfRenderer(descriptor).use { renderer ->
            val totalPages = renderer.pageCount
            require(totalPages > 0) { "ملف PDF لا يحتوي على صفحات" }

            val safeStart = startPage1Based.coerceIn(1, totalPages)
            val safeEnd =
              endPage1Based.coerceIn(
                safeStart,
                min(totalPages, safeStart + MAX_PDF_PAGES_PER_PART - 1),
              )
            val selectedCount = safeEnd - safeStart + 1

            // Copy original vector PDF directly if all pages (<= 50) fit within inline size cap
            if (
              safeStart == 1 &&
                safeEnd == totalPages &&
                (statBytes <= 0L || statBytes <= MAX_AI_INLINE_BYTES)
            ) {
              context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
              }
              if (outFile.exists() && outFile.length() in 1L..MAX_AI_INLINE_BYTES) {
                return@withContext CreatedHandoutFile(
                  filePath = outFile.absolutePath,
                  pageCount = selectedCount,
                  sizeBytes = outFile.length(),
                )
              }
              outFile.delete()
            }

            // Render trimmed page range with adaptive scale so output stays crisp and under 18 MB
            val targetWidths = listOf(1100, 880, 720)
            for (targetWidth in targetWidths) {
              writeRenderedRangePdf(renderer, safeStart - 1, safeEnd - 1, targetWidth, outFile)
              if (outFile.length() <= MAX_AI_INLINE_BYTES) {
                break
              }
            }

            CreatedHandoutFile(
              filePath = outFile.absolutePath,
              pageCount = selectedCount,
              sizeBytes = outFile.length(),
            )
          }
        }
      } catch (t: Throwable) {
        outFile.delete()
        throw t
      }
    }

  private fun writeRenderedRangePdf(
    renderer: PdfRenderer,
    startZeroBased: Int,
    endZeroBased: Int,
    targetMaxWidthPx: Int,
    outFile: File,
  ) {
    val document = PdfDocument()
    try {
      for (index in startZeroBased..endZeroBased) {
        renderer.openPage(index).use { page ->
          val scale = targetMaxWidthPx.toFloat() / max(1, page.width).toFloat()
          val w = max(200, (page.width * scale).roundToInt())
          val h = max(200, (page.height * scale).roundToInt())
          val pageBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
          pageBitmap.eraseColor(Color.WHITE)
          page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

          val pageInfo = PdfDocument.PageInfo.Builder(w, h, index - startZeroBased + 1).create()
          val pdfPage = document.startPage(pageInfo)
          pdfPage.canvas.drawBitmap(pageBitmap, 0f, 0f, null)
          document.finishPage(pdfPage)
          pageBitmap.recycle()
        }
      }
      FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
    } finally {
      document.close()
    }
  }

  suspend fun imagesToInternalPdf(
    context: Context,
    uris: List<Uri>,
  ): CreatedHandoutFile =
    withContext(Dispatchers.IO) {
      val limited = uris.take(MAX_IMAGES_PER_PDF)
      require(limited.isNotEmpty()) { "اختر صورة واحدة على الأقل" }

      val outFile = File(handoutsDir(context), "imgpdf_${System.currentTimeMillis()}.pdf")
      val document = PdfDocument()
      val targetPageWidth = 1120

      try {
        limited.forEachIndexed { idx, uri ->
          val bitmap = decodeOrientedBitmap(context, uri, targetPageWidth)
            ?: error("تعذر قراءة إحدى الصور المحددة")
          val aspect = bitmap.height.toFloat() / max(1, bitmap.width).toFloat()
          val pageHeight = (targetPageWidth * aspect).roundToInt().coerceIn(400, 2200)
          val pageInfo = PdfDocument.PageInfo.Builder(targetPageWidth, pageHeight, idx + 1).create()
          val page = document.startPage(pageInfo)
          val canvas: Canvas = page.canvas
          canvas.drawColor(Color.WHITE)
          canvas.drawBitmap(
            bitmap,
            null,
            Rect(0, 0, targetPageWidth, pageHeight),
            null,
          )
          document.finishPage(page)
          bitmap.recycle()
        }
        FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
      } catch (t: Throwable) {
        outFile.delete()
        throw t
      } finally {
        document.close()
      }

      CreatedHandoutFile(
        filePath = outFile.absolutePath,
        pageCount = limited.size,
        sizeBytes = outFile.length(),
      )
    }

  suspend fun loadBitmapForAi(context: Context, uri: Uri, maxDimPx: Int = 1440): Bitmap? =
    withContext(Dispatchers.IO) {
      decodeOrientedBitmap(context, uri, maxDimPx)
    }

  private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      return runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          val w = info.size.width
          val h = info.size.height
          val maxSide = max(w, h)
          if (maxSide > maxDimPx) {
            val scale = maxDimPx.toFloat() / maxSide.toFloat()
            decoder.setTargetSize((w * scale).roundToInt(), (h * scale).roundToInt())
          }
        }
      }.getOrNull()
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimPx * 2) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw =
      context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, opts)
      } ?: return null

    val orientation =
      context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      } ?: ExifInterface.ORIENTATION_NORMAL

    val rotation =
      when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    if (rotation == 0f) return raw
    val matrix = Matrix().apply { postRotate(rotation) }
    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (rotated != raw) raw.recycle()
    return rotated
  }

  fun formatSizeMb(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb < 1024) {
      "${kb.roundToInt().coerceAtLeast(1)} ك.ب"
    } else {
      val mb = kb / 1024.0
      String.format(java.util.Locale.US, "%.1f م.ب", mb)
    }
  }
}
