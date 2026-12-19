package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Safely imports and downscales a user-picked background image from Android Photo Picker
 * into private internal storage (`filesDir/custom_bg/`) with zero storage permissions.
 */
object CustomBackgroundStorage {
  private const val MAX_DIMENSION = 1440
  private const val FOLDER_NAME = "custom_bg"

  private fun folder(context: Context): File = File(context.filesDir, FOLDER_NAME).apply { mkdirs() }

  suspend fun importFromUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        var sample = 1
        while (rawW / sample > MAX_DIMENSION || rawH / sample > MAX_DIMENSION) {
          sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap =
          context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          } ?: return@runCatching null

        // Remove older background files so Coil immediately refreshes cache key with a unique timestamp
        folder(context).listFiles()?.forEach { it.delete() }
        val outFile = File(folder(context), "duroosy_bg_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
          bitmap.compress(Bitmap.CompressFormat.JPEG, 84, fos)
        }
        bitmap.recycle()
        outFile.absolutePath
      }.getOrNull()
    }

  suspend fun clear(context: Context) {
    withContext(Dispatchers.IO) {
      runCatching {
        folder(context).listFiles()?.forEach { it.delete() }
      }
    }
  }
}
