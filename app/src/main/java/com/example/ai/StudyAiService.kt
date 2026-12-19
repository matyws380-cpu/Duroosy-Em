package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiTutorLevel
import com.example.data.SubjectFileEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_PDF_BYTES = 19L * 1024L * 1024L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

data class GeneratedQuizQuestion(
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val explanation: String,
)

data class ExtractedLessonDraft(
  val title: String,
  val notes: String,
  val estimatedMinutes: Int,
  val difficulty: String,
)

data class ExtractedFlashcardDraft(
  val question: String,
  val answer: String,
)

data class ExtractedStudyPack(
  val lessons: List<ExtractedLessonDraft>,
  val flashcards: List<ExtractedFlashcardDraft>,
)

enum class QuizDifficultyAr(val labelAr: String, val promptHint: String) {
  EASY("سهل (أساسيات)", "أسئلة مباشرة تقيس الفهم الأساسي والمفاهيم الرئيسية"),
  MEDIUM("متوسط (شامل)", "أسئلة متوازنة بين الفهم والتطبيق وحل المسائل"),
  HARD("صعب (امتحانات)", "أسئلة تفكير عميق وتطبيقات غير مباشرة على غرار الامتحانات النهائية"),
}

class StudyAiService {

  private fun baseSystemInstruction() = content {
    text(
      "أنت «دُرّي AI»، المدرس الشخصي الذكي وصديق المذاكرة داخل تطبيق «دروسي». " +
        "تحدث بشكل طبيعي وودود ومحترم، وافهم اللهجة المصرية والعربية الفصحى والإنجليزية بسهولة. " +
        "لو الطالب كتب رسالة قصيرة زي (ليه؟ / إزاي؟ / اديني مثال / لخصها)، اربطها مباشرة بآخر نقطة في المحادثة. " +
        "التزم بالدقة العلمية والأمانة، ولو المعلومة غير مؤكدة وضّح ذلك، ونظّم شرحك بعناوين ونقاط وخطوات واضحة."
    )
  }

  private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = baseSystemInstruction(),
      generationConfig =
        generationConfig {
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryTextModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackTextModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val quizSchema =
    Schema.obj(
      properties =
        mapOf(
          "questions" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "question" to Schema.string(description = "نص السؤال باللغة العربية"),
                      "options" to
                        Schema.array(
                          items = Schema.string(),
                          description = "أربع اختيارات دقيقة ومميزة",
                        ),
                      "correctIndex" to
                        Schema.integer(description = "رقم الإجابة الصحيحة من 0 إلى 3"),
                      "explanation" to
                        Schema.string(description = "شرح مختصر لسبب صحة هذه الإجابة"),
                    )
                ),
              description = "قائمة أسئلة الاختبار التفاعلي",
            )
        )
    )

  private fun quizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = baseSystemInstruction(),
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = quizSchema
          maxOutputTokens = 8192
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryQuizModel by lazy { quizModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackQuizModel by lazy { quizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val extractSchema =
    Schema.obj(
      properties =
        mapOf(
          "lessons" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "title" to Schema.string(description = "عنوان الدرس أو الموضوع"),
                      "notes" to Schema.string(description = "ملخص أو نقاط أساسية للدرس"),
                      "estimatedMinutes" to
                        Schema.integer(description = "المدة المتوقعة لمذاكرة الدرس بالدقائق بين 15 و90"),
                      "difficulty" to
                        Schema.enumeration(
                          values = listOf("EASY", "MODERATE", "HARD"),
                          description = "مستوى صعوبة الدرس",
                        ),
                    )
                ),
              description = "قائمة الدروس المستخرجة من الملزمة",
            ),
          "flashcards" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "question" to Schema.string(description = "سؤال مراجعة أو مصطلح أو قانون"),
                      "answer" to Schema.string(description = "الإجابة النموذجية المختصرة"),
                    )
                ),
              description = "بطاقات المراجعة السريعة المستخرجة من الملزمة",
            ),
        )
    )

  private fun extractModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = baseSystemInstruction(),
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = extractSchema
          maxOutputTokens = 8192
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryExtractModel by lazy { extractModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackExtractModel by lazy { extractModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; retrying briefly before fallback", e)
      delay(DorryAiContext.retryDelayMillis(0))
      try {
        return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
      } catch (retryErr: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Primary retry timed out; falling back", retryErr)
      } catch (retryErr: CancellationException) {
        throw retryErr
      } catch (retryErr: Exception) {
        if (!isTransientAiFailure(retryErr)) throw retryErr
        Log.w(TAG, "Primary retry failed; falling back to $FALLBACK_MODEL", retryErr)
      }
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  private suspend fun readPdfBytesChecked(filePath: String): ByteArray =
    withContext(Dispatchers.IO) {
      val file = File(filePath)
      require(file.exists()) { "الملف غير موجود على الجهاز" }
      require(file.length() <= MAX_PDF_BYTES) {
        "حجم الملف يتجاوز 19 م.ب، يرجى قص عدد صفحات أقل (حتى 50 صفحة)."
      }
      file.readBytes()
    }

  suspend fun explainAndSummarizeStream(
    subjectName: String,
    fileTitle: String,
    filePath: String,
    customQuestion: String?,
    tutorLevel: AiTutorLevel = AiTutorLevel.BALANCED,
    onPartialText: (String) -> Unit,
  ): String {
    val pdfBytes = readPdfBytesChecked(filePath)
    val promptText =
      if (customQuestion.isNullOrBlank()) {
        "المادة: $subjectName — الملزمة: $fileTitle.\n" +
          "المستوى المطلوب: ${tutorLevel.labelAr}. ${tutorLevel.promptInstruction}\n" +
          "اشرح محتوى هذه الملزمة شرحاً وافياً للطالب بالعربية، وقسّمه إلى:\n" +
          "1. الفكرة العامة للموضوع\n" +
          "2. أهم النقاط والتعريفات والقوانين\n" +
          "3. أمثلة أو خطوات حل مبسطة\n" +
          "4. نقاط مهمة للامتحان وتنبيهات من أخطاء شائعة."
      } else {
        "المادة: $subjectName — الملزمة: $fileTitle.\n" +
          "المستوى المطلوب: ${tutorLevel.labelAr}. ${tutorLevel.promptInstruction}\n" +
          "أجب عن سؤال الطالب التالي بالاعتماد على هذه الملزمة:\n$customQuestion"
      }

    val prompt = content {
      inlineData(pdfBytes, "application/pdf")
      text(promptText)
    }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onPartialText(buffer.toString())
        }
      }
      buffer.toString().also {
        if (it.isBlank()) throw IllegalStateException("لم يُرجع المساعد نصاً من الملزمة.")
      }
    }
  }

  suspend fun explainPdfPageBitmapStream(
    subjectName: String,
    fileTitle: String,
    pageNumber: Int,
    pageBitmap: Bitmap,
    customQuestion: String?,
    tutorLevel: AiTutorLevel = AiTutorLevel.BALANCED,
    onPartialText: (String) -> Unit,
  ): String {
    val promptText =
      buildString {
        appendLine("المادة: $subjectName — الملزمة: $fileTitle — صفحة رقم $pageNumber.")
        appendLine("المستوى المطلوب: ${tutorLevel.labelAr}. ${tutorLevel.promptInstruction}")
        if (customQuestion.isNullOrBlank()) {
          appendLine("اشرح محتوى هذه الصفحة المعروضة في الصورة شرحاً مبسطاً وواضحاً:")
          appendLine("1. الفكرة الأساسية في الصفحة")
          appendLine("2. شرح القوانين أو المفاهيم أو الأمثلة الظاهرة")
          appendLine("3. سؤال سريع للتأكد من فهم الطالب لهذه الصفحة.")
        } else {
          appendLine("أجب عن سؤال الطالب حول هذه الصفحة:")
          appendLine(customQuestion)
        }
      }

    val prompt = content {
      image(pageBitmap)
      text(promptText)
    }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onPartialText(buffer.toString())
        }
      }
      buffer.toString().also {
        if (it.isBlank()) throw IllegalStateException("لم يُرجع المساعد شرحاً لهذه الصفحة.")
      }
    }
  }

  suspend fun answerTutorChatStream(
    subjectName: String,
    tutorLevel: AiTutorLevel,
    question: String,
    file: SubjectFileEntity? = null,
    history: List<TutorHistoryTurn> = emptyList(),
    styleHint: DorryExplanationStyle = DorryExplanationStyle.fromKey(null, tutorLevel),
    onPartialText: (String) -> Unit,
  ): String {
    val pdfBytes = if (file != null) readPdfBytesChecked(file.filePath) else null
    val window = DorryAiContext.buildWindow(history)

    val promptText =
      buildString {
        appendLine("المادة: $subjectName.")
        appendLine("المستوى: ${tutorLevel.labelAr}. أسلوب الشرح: ${styleHint.labelAr} (${styleHint.promptHint})")
        if (window.compressedMemorySummary.isNotBlank()) {
          appendLine("ملخص سريع لما دار قبل ذلك في المحادثة:")
          appendLine(window.compressedMemorySummary)
        }
        if (file != null && pdfBytes != null) {
          appendLine("مرفق ملزمة: ${file.title} — استند إليها عند الإجابة.")
        }
        appendLine("رسالة الطالب الحالية:")
        appendLine(question)
      }

    val currentContent = content(role = "user") {
      if (pdfBytes != null) {
        inlineData(pdfBytes, "application/pdf")
      }
      text(promptText)
    }

    val sdkHistory =
      window.recentTurns.map { turn ->
        content(role = if (turn.isFromStudent) "user" else "model") { text(turn.text) }
      }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val buffer = StringBuilder()
      val stream =
        if (sdkHistory.isNotEmpty()) {
          model.startChat(history = sdkHistory).sendMessageStream(currentContent)
        } else {
          model.generateContentStream(currentContent)
        }
      stream.collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onPartialText(buffer.toString())
        }
      }
      buffer.toString().also {
        if (it.isBlank()) throw IllegalStateException("لم يرجع دُرّي AI رداً.")
      }
    }
  }

  suspend fun generateQuiz(
    subjectName: String,
    fileTitle: String,
    filePath: String,
    questionCount: Int,
    difficulty: QuizDifficultyAr,
  ): List<GeneratedQuizQuestion> {
    val pdfBytes = readPdfBytesChecked(filePath)
    val count = questionCount.coerceIn(3, 15)
    val prompt = content {
      inlineData(pdfBytes, "application/pdf")
      text(
        "المادة: $subjectName — الملزمة: $fileTitle.\n" +
          "أنشئ امتحاناً من $count أسئلة اختيار من متعدد من محتوى هذه الملزمة.\n" +
          "مستوى الصعوبة المطلوب: ${difficulty.labelAr} (${difficulty.promptHint}).\n" +
          "لكل سؤال 4 اختيارات واضحة وإجابة واحدة صحيحة مع شرح مختصر."
      )
    }

    val jsonString =
      runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
      }

    if (jsonString.isBlank()) throw IllegalStateException("فشل إنشاء الأسئلة، حاول مرة أخرى.")
    val root = JSONObject(jsonString)
    val arr = root.getJSONArray("questions")
    val list = ArrayList<GeneratedQuizQuestion>(arr.length())
    for (i in 0 until arr.length()) {
      val qObj = arr.getJSONObject(i)
      val optsArr = qObj.getJSONArray("options")
      val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
      if (opts.size >= 2) {
        list.add(
          GeneratedQuizQuestion(
            question = qObj.getString("question"),
            options = opts,
            correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, opts.size - 1),
            explanation = qObj.optString("explanation", ""),
          )
        )
      }
    }
    if (list.isEmpty()) throw IllegalStateException("لم يتم استخراج أسئلة صالحة من الملزمة.")
    return list
  }

  suspend fun extractStudyPack(
    subjectName: String,
    fileTitle: String,
    filePath: String,
  ): ExtractedStudyPack {
    val pdfBytes = readPdfBytesChecked(filePath)
    val prompt = content {
      inlineData(pdfBytes, "application/pdf")
      text(
        "المادة: $subjectName — الملزمة: $fileTitle.\n" +
          "حلل هذه الملزمة واستخرج:\n" +
          "1. قائمة الدروس أو الموضوعات الرئيسية (من 3 إلى 10 دروس) مع ملخص قصير لكل درس ووقت المذاكرة التقديري ومستوى الصعوبة.\n" +
          "2. قائمة بطاقات مراجعة سريعة سؤال وجواب (من 5 إلى 12 بطاقة) لأهم التعريفات والقوانين."
      )
    }

    val jsonString =
      runWithFallback(primaryExtractModel, fallbackExtractModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
      }

    if (jsonString.isBlank()) throw IllegalStateException("لم يُرجع التحليل نتائج.")
    val root = JSONObject(jsonString)

    val lessonsArr = root.optJSONArray("lessons")
    val lessons =
      if (lessonsArr != null) {
        (0 until lessonsArr.length()).map { idx ->
          val obj = lessonsArr.getJSONObject(idx)
          ExtractedLessonDraft(
            title = obj.getString("title"),
            notes = obj.optString("notes", ""),
            estimatedMinutes = obj.optInt("estimatedMinutes", 30).coerceIn(10, 120),
            difficulty = obj.optString("difficulty", "MODERATE"),
          )
        }
      } else emptyList()

    val cardsArr = root.optJSONArray("flashcards")
    val cards =
      if (cardsArr != null) {
        (0 until cardsArr.length()).map { idx ->
          val obj = cardsArr.getJSONObject(idx)
          ExtractedFlashcardDraft(
            question = obj.getString("question"),
            answer = obj.getString("answer"),
          )
        }
      } else emptyList()

    return ExtractedStudyPack(lessons = lessons, flashcards = cards)
  }
}
