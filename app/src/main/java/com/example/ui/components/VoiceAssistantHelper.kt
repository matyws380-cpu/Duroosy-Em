package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/**
 * Lightweight Android SpeechRecognizer wrapper for optional voice input to Dorry AI.
 * Requires RECORD_AUDIO runtime permission granted before calling [startListening].
 */
class DorryVoiceRecognizer(
  private val context: Context,
  private val onResult: (String) -> Unit,
  private val onPartial: (String) -> Unit = {},
  private val onListeningChanged: (Boolean) -> Unit,
  private val onError: (String) -> Unit,
) {
  private var recognizer: SpeechRecognizer? = null

  fun isAvailable(): Boolean = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

  fun startListening(languageTag: String = "ar-EG") {
    if (!isAvailable()) {
      onError("خدمة التعرف على الصوت غير متاحة على هذا الجهاز.")
      return
    }
    stopAndDestroy()
    val sr =
      runCatching { SpeechRecognizer.createSpeechRecognizer(context) }
        .getOrElse {
          onError("تعذر تشغيل الميكروفون الآن، جرّب الكتابة بدلاً من ذلك.")
          return
        }
    recognizer = sr
    sr.setRecognitionListener(
      object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() = onListeningChanged(false)

        override fun onError(error: Int) {
          onListeningChanged(false)
          val msg =
            when (error) {
              SpeechRecognizer.ERROR_NO_MATCH,
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم أسمع الصوت بوضوح، حاول مرة أخرى."
              SpeechRecognizer.ERROR_NETWORK,
              SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تحقق من اتصال الإنترنت لاستخدام الصوت."
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون أولاً."
              SpeechRecognizer.ERROR_AUDIO -> "حدثت مشكلة في تسجيل الصوت."
              else -> "تعذر التعرف على الصوت، جرّب إعادة المحاولة."
            }
          onError(msg)
        }

        override fun onResults(results: Bundle?) {
          onListeningChanged(false)
          val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          val text = matches?.firstOrNull()?.trim().orEmpty()
          if (text.isNotEmpty()) onResult(text)
          else onError("لم يتم التقاط أي نص واضح.")
        }

        override fun onPartialResults(partialResults: Bundle?) {
          val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          val text = matches?.firstOrNull()?.trim().orEmpty()
          if (text.isNotEmpty()) onPartial(text)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
      }
    )

    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      }
    runCatching { sr.startListening(intent) }
      .onFailure {
        onListeningChanged(false)
        onError("تعذر بدء الاستماع الصوتي.")
      }
  }

  fun stopListening() {
    runCatching { recognizer?.stopListening() }
    onListeningChanged(false)
  }

  fun stopAndDestroy() {
    runCatching {
      recognizer?.cancel()
      recognizer?.destroy()
    }
    recognizer = null
    onListeningChanged(false)
  }
}

/**
 * Lightweight Android TextToSpeech wrapper so students can optionally listen to Dorry replies.
 * Never auto-plays; always cleans up on screen disposal.
 */
class DorryTtsPlayer(
  context: Context,
  private val onSpeakingChanged: (String?) -> Unit,
) {
  private var ready = false
  private var tts: TextToSpeech? = null
  private var currentUtteranceKey: String? = null

  init {
    tts =
      TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        tts?.setOnUtteranceProgressListener(
          object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
              onSpeakingChanged(currentUtteranceKey)
            }

            override fun onDone(utteranceId: String?) {
              currentUtteranceKey = null
              onSpeakingChanged(null)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
              currentUtteranceKey = null
              onSpeakingChanged(null)
            }
          }
        )
      }
  }

  fun speak(key: String, text: String, speechRate: Float = 1.0f, preferEnglish: Boolean = false) {
    val engine = tts ?: return
    if (!ready) return
    if (currentUtteranceKey == key && engine.isSpeaking) {
      stop()
      return
    }
    val cleaned =
      text
        .replace(Regex("[#*`]+"), "")
        .replace(Regex("\\n+"), ". ")
        .trim()
        .take(2800)
    if (cleaned.isEmpty()) return

    val targetLocale = if (preferEnglish) Locale.US else Locale.forLanguageTag("ar-EG")
    val langRes = engine.setLanguage(targetLocale)
    if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
      engine.setLanguage(if (preferEnglish) Locale.ENGLISH else Locale.forLanguageTag("ar"))
    }
    engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.8f))
    currentUtteranceKey = key
    onSpeakingChanged(key)
    engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
  }

  fun stop() {
    currentUtteranceKey = null
    runCatching { tts?.stop() }
    onSpeakingChanged(null)
  }

  fun shutdown() {
    stop()
    runCatching { tts?.shutdown() }
    tts = null
  }
}
