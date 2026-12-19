package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class FocusAmbientMode(val labelAr: String) {
  OFF("صامت"),
  BROWN_NOISE("ضوضاء بنية للتركيز"),
  PINK_NOISE("ضوضاء وردية متوازنة"),
  WHITE_NOISE("ضوضاء بيضاء ناعمة"),
  SOFT_RAIN("صوت مطر هادئ"),
  OCEAN_WAVES("أمواج بحر هادئة"),
  FIREPLACE("دفء موقد هادئ"),
  SOFT_FAN("هواء مروحة منتظم"),
}

class AmbientSoundPlayer(private val appContext: Context? = null) {
  private var job: Job? = null
  @Volatile private var currentVolume: Float = 0.7f
  private var audioFocusRequest: AudioFocusRequest? = null

  fun setVolume(volume: Float) {
    currentVolume = volume.coerceIn(0.05f, 1.0f)
  }

  fun start(
    scope: CoroutineScope,
    mode: FocusAmbientMode,
    volume: Float = currentVolume,
  ) {
    stop()
    currentVolume = volume.coerceIn(0.05f, 1.0f)
    if (mode == FocusAmbientMode.OFF) return

    requestFocus()
    job =
      scope.launch(Dispatchers.IO) {
        val sampleRate = 22050
        val minBuf =
          AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
        val bufferSamples = maxOf(minBuf / 2, 2048)
        val track =
          runCatching {
              AudioTrack.Builder()
                .setAudioAttributes(
                  AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                )
                .setAudioFormat(
                  AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                )
                .setBufferSizeInBytes(bufferSamples * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            }
            .getOrNull() ?: return@launch

        val samples = ShortArray(bufferSamples)
        var brown = 0.0
        var rain = 0.0
        var pinkB0 = 0.0
        var pinkB1 = 0.0
        var pinkB2 = 0.0
        var phase = 0L
        var fadeGain = 0.0

        try {
          track.play()
          while (isActive) {
            val targetVol = currentVolume.toDouble()
            for (i in samples.indices) {
              if (fadeGain < 1.0) fadeGain = (fadeGain + 0.0005).coerceAtMost(1.0)
              val white = Random.nextDouble(-1.0, 1.0)
              val raw =
                when (mode) {
                  FocusAmbientMode.BROWN_NOISE -> {
                    brown = (brown + 0.025 * white) / 1.025
                    brown * 2.1
                  }
                  FocusAmbientMode.PINK_NOISE -> {
                    pinkB0 = 0.997 * pinkB0 + white * 0.029
                    pinkB1 = 0.985 * pinkB1 + white * 0.032
                    pinkB2 = 0.950 * pinkB2 + white * 0.048
                    (pinkB0 + pinkB1 + pinkB2 + white * 0.05) * 0.55
                  }
                  FocusAmbientMode.WHITE_NOISE -> {
                    rain = 0.55 * rain + 0.45 * white
                    rain * 0.25
                  }
                  FocusAmbientMode.SOFT_RAIN -> {
                    rain = 0.78 * rain + 0.22 * white
                    rain * 0.45
                  }
                  FocusAmbientMode.OCEAN_WAVES -> {
                    val lfo = 0.45 + 0.55 * ((sin(2.0 * PI * phase / (sampleRate * 7.5)) + 1.0) * 0.5)
                    brown = (brown + 0.03 * white) / 1.03
                    brown * 2.0 * lfo
                  }
                  FocusAmbientMode.FIREPLACE -> {
                    brown = (brown + 0.02 * white) / 1.02
                    val crackle = if (Random.nextDouble() > 0.9982) white * 0.35 else 0.0
                    brown * 1.4 + crackle
                  }
                  FocusAmbientMode.SOFT_FAN -> {
                    val hum = sin(2.0 * PI * 92.0 * phase / sampleRate) * 0.06
                    rain = 0.84 * rain + 0.16 * white
                    rain * 0.42 + hum
                  }
                  FocusAmbientMode.OFF -> 0.0
                }
              phase++
              val scaled = (raw * targetVol * fadeGain).coerceIn(-0.45, 0.45)
              samples[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
            }
            track.write(samples, 0, samples.size)
          }
        } catch (_: Throwable) {
        } finally {
          runCatching {
            track.stop()
            track.release()
          }
          abandonFocus()
        }
      }
  }

  fun stop() {
    job?.cancel()
    job = null
    abandonFocus()
  }

  private fun requestFocus() {
    val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .build()
      audioFocusRequest = req
      runCatching { am.requestAudioFocus(req) }
    } else {
      @Suppress("DEPRECATION")
      runCatching {
        am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
      }
    }
  }

  private fun abandonFocus() {
    val am = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioFocusRequest?.let { req -> runCatching { am.abandonAudioFocusRequest(req) } }
      audioFocusRequest = null
    } else {
      @Suppress("DEPRECATION")
      runCatching { am.abandonAudioFocus(null) }
    }
  }
}
