package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PdfExportHelper {

  suspend fun exportTextAndShare(
    context: Context,
    title: String,
    bodyLines: List<String>,
  ) =
    withContext(Dispatchers.IO) {
      val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
      val file = File(dir, "duroosy_export_${System.currentTimeMillis()}.pdf")

      val pageWidth = 595
      val pageHeight = 842
      val margin = 42f
      val contentWidth = (pageWidth - margin * 2).toInt()

      val titlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#4C1D95")
          textSize = 18f
          isFakeBoldText = true
        }
      val bodyPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#1E1B4B")
          textSize = 12.5f
        }
      val footerPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.GRAY
          textSize = 9.5f
        }

      val document = PdfDocument()
      var pageNum = 1
      var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
      var canvas = page.canvas
      canvas.drawColor(Color.WHITE)

      var y = margin
      val titleLayout =
        StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, contentWidth)
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .build()
      canvas.save()
      canvas.translate(margin, y)
      titleLayout.draw(canvas)
      canvas.restore()
      y += titleLayout.height + 16f

      bodyLines.forEach { rawLine ->
        val paragraph = rawLine.ifBlank { " " }
        val layout =
          StaticLayout.Builder.obtain(paragraph, 0, paragraph.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()

        if (y + layout.height > pageHeight - margin - 24f) {
          canvas.drawText("دروسي • صفحة $pageNum", margin, pageHeight - 20f, footerPaint)
          document.finishPage(page)
          pageNum++
          page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
          canvas = page.canvas
          canvas.drawColor(Color.WHITE)
          y = margin
        }

        canvas.save()
        canvas.translate(margin, y)
        layout.draw(canvas)
        canvas.restore()
        y += layout.height + 8f
      }

      canvas.drawText("تم الإنشاء بواسطة تطبيق دروسي • صفحة $pageNum", margin, pageHeight - 20f, footerPaint)
      document.finishPage(page)

      FileOutputStream(file).use { document.writeTo(it) }
      document.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/pdf"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, title)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser =
        Intent.createChooser(shareIntent, "مشاركة ملف PDF").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(chooser)
    }
}
