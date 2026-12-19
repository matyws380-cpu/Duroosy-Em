package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object SoundManager {
  fun playUiTap(context: Context, soundEnabled: Boolean, uiSoundsEnabled: Boolean) {
    if (!soundEnabled || !uiSoundsEnabled) return
    playToneAsync(context, frequencyHz = 580.0, durationMs = 28, amplitude = 0.14f)
  }

  fun playLessonComplete(context: Context, soundEnabled: Boolean, uiSoundsEnabled: Boolean) {
    if (!soundEnabled || !uiSoundsEnabled) return
    playSequenceAsync(context, listOf(523.25 to 90, 659.25 to 110, 783.99 to 150), amplitude = 0.24f)
  }

  fun playTimerComplete(context: Context, soundEnabled: Boolean) {
    if (!soundEnabled) return
    playSequenceAsync(context, listOf(587.33 to 130, 783.99 to 130, 1046.5 to 260), amplitude = 0.30f)
  }

  fun playBadgeUnlock(context: Context, soundEnabled: Boolean) {
    if (!soundEnabled) return
    playSequenceAsync(context, listOf(659.25 to 95, 880.0 to 110, 1174.66 to 220), amplitude = 0.26f)
  }

  private fun isSystemSilent(context: Context): Boolean {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
    return am.ringerMode == AudioManager.RINGER_MODE_SILENT
  }

  private fun playToneAsync(context: Context, frequencyHz: Double, durationMs: Int, amplitude: Float) {
    if (isSystemSilent(context)) return
    CoroutineScope(Dispatchers.IO).launch {
      playPcmTone(frequencyHz, durationMs, amplitude)
    }
  }

  private fun playSequenceAsync(
    context: Context,
    notes: List<Pair<Double, Int>>,
    amplitude: Float,
  ) {
    if (isSystemSilent(context)) return
    CoroutineScope(Dispatchers.IO).launch {
      notes.forEach { (freq, dur) ->
        playPcmTone(freq, dur, amplitude)
      }
    }
  }

  private fun playPcmTone(frequencyHz: Double, durationMs: Int, amplitude: Float) {
    val sampleRate = 22050
    val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(128)
    val buffer = ShortArray(count)
    val fadeSamples = (count / 5).coerceAtLeast(24)
    for (i in 0 until count) {
      val env =
        when {
          i < fadeSamples -> i.toFloat() / fadeSamples
          i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
          else -> 1f
        }
      val sample = sin(2.0 * PI * frequencyHz * i / sampleRate) * amplitude * env
      buffer[i] = (sample.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
    }
    val minBytes = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    )
    val byteSize = maxOf(minBytes, buffer.size * 2)
    val track =
      runCatching {
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(byteSize)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
      }.getOrNull() ?: return
    runCatching {
      track.write(buffer, 0, buffer.size)
      track.play()
      Thread.sleep(durationMs.toLong() + 18L)
    }
    runCatching {
      track.stop()
      track.release()
    }
  }
}

object HapticManager {
  fun triggerLightTap(view: View?, hapticsEnabled: Boolean) {
    if (!hapticsEnabled || view == null) return
    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
  }

  fun triggerSuccess(context: Context, hapticsEnabled: Boolean) {
    if (!hapticsEnabled) return
    vibratePattern(context, longArrayOf(0, 30, 45, 55))
  }

  fun triggerTimerComplete(context: Context, hapticsEnabled: Boolean) {
    if (!hapticsEnabled) return
    vibratePattern(context, longArrayOf(0, 140, 80, 180, 80, 220))
  }

  private fun vibratePattern(context: Context, pattern: LongArray) {
    runCatching {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(pattern, -1)
      }
    }
  }
}
