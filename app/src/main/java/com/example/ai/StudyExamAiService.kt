package com.example.ai

import android.graphics.Bitmap
import android.util.Log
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyExamAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_COMBINED_PDF_BYTES = 18L * 1024L * 1024L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES =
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

enum class ExamQuestionMode(val labelAr: String) {
  MCQ_ONLY("اختيار من متعدد"),
  ESSAY_ONLY("مقالي ومسائل"),
  MIXED("مختلط (امتحان كامل)"),
}

enum class MockExamQuestionType {
  MCQ,
  ESSAY,
}

data class MockExamQuestion(
  val type: MockExamQuestionType,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val modelAnswer: String,
  val explanation: String,
)

data class EssayGradeFeedback(
  val index: Int,
  val scoreOutOf10: Int,
  val feedback: String,
  val isWeak: Boolean,
)

class StudyExamAiService {

  private fun tutorInstruction() = content {
    text(
      "أنت معلم خبير لطلاب المرحلة الثانوية والبكالوريا تشرح باللغة العربية الواضحة والمنظمة. " +
        "ركز على الدقة العلمية وخطوات الحل النموذجية ونقاط الامتحانات."
    )
  }

  private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = tutorInstruction(),
      generationConfig =
        generationConfig {
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryTextModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackTextModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val mockExamSchema =
    Schema.obj(
      properties =
        mapOf(
          "questions" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "type" to
                        Schema.enumeration(
                          values = listOf("MCQ", "ESSAY"),
                          description = "نوع السؤال: MCQ للاختياري أو ESSAY للمقالي/المسائل",
                        ),
                      "question" to Schema.string(description = "نص السؤال الواضح"),
                      "options" to
                        Schema.array(
                          items = Schema.string(),
                          description = "4 اختيارات في حالة MCQ، أو مصفوفة فارغة في حالة ESSAY",
                        ),
                      "correctIndex" to
                        Schema.integer(description = "رقم الاختيار الصحيح 0..3 في حالة MCQ أو 0"),
                      "modelAnswer" to
                        Schema.string(description = "الإجابة النموذجية المختصرة والخطوات"),
                      "explanation" to
                        Schema.string(description = "تعليق وتوضيح تعليمي سريع"),
                    )
                )
            )
        )
    )

  private fun mockExamModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = tutorInstruction(),
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = mockExamSchema
          maxOutputTokens = 8192
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryExamModel by lazy { mockExamModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackExamModel by lazy { mockExamModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private val essayGradeSchema =
    Schema.obj(
      properties =
        mapOf(
          "grades" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "questionIndex" to Schema.integer(description = "رقم السؤال كما ورد في المدخلات"),
                      "scoreOutOf10" to Schema.integer(description = "الدرجة من 0 إلى 10"),
                      "feedback" to Schema.string(description = "تصحيح واضح وما ينقص إجابة الطالب"),
                      "isWeak" to Schema.boolean(description = "true إذا كانت الدرجة أقل من 6"),
                    )
                )
            )
        )
    )

  private fun gradeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = tutorInstruction(),
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = essayGradeSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryGradeModel by lazy { gradeModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackGradeModel by lazy { gradeModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private fun isTransientFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
        TRANSIENT_PHRASES.any { it in msg }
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
      Log.w(TAG, "Primary timed out; failing over", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary transient failure; failing over", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun solveOrGradePhotoProblemStream(
    subjectName: String,
    bitmap: Bitmap,
    checkMySolution: Boolean,
    studentNote: String,
    onPartialText: (String) -> Unit,
  ): String {
    val promptText =
      if (checkMySolution) {
        "المادة: $subjectName.\n" +
          "انظر إلى صورة المسألة وحل الطالب المكتوب فيها.\n" +
          (if (studentNote.isNotBlank()) "ملاحظة الطالب: $studentNote\n" else "") +
          "قم بـ:\n" +
          "1. تقييم صحة حل الطالب بوضوح (صحيح أم به خطأ)\n" +
          "2. تحديد الخطوة التي وقع فيها الخطأ بدقة إن وجد\n" +
          "3. كتابة الحل الصحيح الكامل خطوة بخطوة\n" +
          "4. نصيحة سريعة لتجنب هذا الخطأ في الامتحان."
      } else {
        "المادة: $subjectName.\n" +
          "اقرأ السؤال أو المسألة الموجودة في الصورة بوضوح، ثم:\n" +
          (if (studentNote.isNotBlank()) "تركيز الطالب: $studentNote\n" else "") +
          "1. لخّص المعطيات والمطلوب\n" +
          "2. اذكر القانون أو القاعدة المستخدمة\n" +
          "3. اشرح الحل خطوة بخطوة بأسلوب مبسط\n" +
          "4. أعطِ الناتج النهائي واضحاً."
      }

    val prompt = content {
      image(bitmap)
      text(promptText)
    }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val sb = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          sb.append(delta)
          onPartialText(sb.toString())
        }
      }
      sb.toString().also {
        if (it.isBlank()) throw IllegalStateException("تعذر استخراج نص واضح من الصورة.")
      }
    }
  }

  suspend fun extractFormulaSheetStream(
    subjectName: String,
    fileTitle: String,
    filePath: String,
    onPartialText: (String) -> Unit,
  ): String {
    val bytes =
      withContext(Dispatchers.IO) {
        val f = File(filePath)
        require(f.exists()) { "الملف غير موجود" }
        require(f.length() <= MAX_COMBINED_PDF_BYTES) { "حجم الملف أكبر من المسموح" }
        f.readBytes()
      }

    val prompt = content {
      inlineData(bytes, "application/pdf")
      text(
        "المادة: $subjectName — الملزمة: $fileTitle (مستوى تانية بكالوريا).\n" +
          "استخرج «ورقة القوانين والتعريفات الذهبية» للمراجعة ليلة الامتحان:\n" +
          "• كل القوانين والمعادلات مع رموزها ووحدات القياس\n" +
          "• أهم التعريفات والمصطلحات المختصرة\n" +
          "• أشهر الملاحظات والتحويلات أو الفخاخ الامتحانية في هذا الجزء."
      )
    }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val sb = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          sb.append(delta)
          onPartialText(sb.toString())
        }
      }
      sb.toString().also {
        if (it.isBlank()) throw IllegalStateException("لم يرجع المساعد ورقة القوانين.")
      }
    }
  }

  suspend fun generateMockExam(
    subjectName: String,
    files: List<SubjectFileEntity>,
    questionCount: Int,
    mode: ExamQuestionMode,
    difficulty: QuizDifficultyAr,
  ): List<MockExamQuestion> {
    require(files.isNotEmpty()) { "اختر ملزمة واحدة على الأقل لبروفة الامتحان" }
    val pdfPayloads =
      withContext(Dispatchers.IO) {
        var totalSize = 0L
        files.map { file ->
          val f = File(file.filePath)
          require(f.exists()) { "الملف ${file.title} غير موجود" }
          totalSize += f.length()
          require(totalSize <= MAX_COMBINED_PDF_BYTES) {
            "إجمالي حجم الملازم المختارة يتجاوز 18 م.ب — اختر عدد ملازم أقل."
          }
          file.title to f.readBytes()
        }
      }

    val count = questionCount.coerceIn(4, 15)
    val styleInstruction =
      when (mode) {
        ExamQuestionMode.MCQ_ONLY -> "اجعل جميع الأسئلة من نوع MCQ (اختيار من متعدد بـ 4 اختيارات)."
        ExamQuestionMode.ESSAY_ONLY ->
          "اجعل جميع الأسئلة من نوع ESSAY (أسئلة مقالية أو علّل أو مسائل تحتاج كتابة إجابة)، وضع options كمصفوفة فارغة."
        ExamQuestionMode.MIXED ->
          "نوّع الأسئلة بين نوع MCQ (حوالي 60%) ونوع ESSAY (حوالي 40% أسئلة مقالية/مسائل)."
      }

    val prompt = content {
      pdfPayloads.forEach { (_, bytes) -> inlineData(bytes, "application/pdf") }
      text(
        "المادة: $subjectName (بروفة امتحان شاملة تانية بكالوريا).\n" +
          "الملازم المشمولة: ${pdfPayloads.joinToString("، ") { it.first }}.\n" +
          "أنشئ بروفة امتحان من $count أسئلة غطّي فيها الملازم المرفقة.\n" +
          "$styleInstruction\n" +
          "المستوى: ${difficulty.labelAr} (${difficulty.promptHint})."
      )
    }

    val jsonStr =
      runWithFallback(primaryExamModel, fallbackExamModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
        sb.toString()
      }

    if (jsonStr.isBlank()) throw IllegalStateException("تعذر إنشاء بروفة الامتحان.")
    val root = JSONObject(jsonStr)
    val arr = root.getJSONArray("questions")
    val result = ArrayList<MockExamQuestion>(arr.length())
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      val typeStr = obj.optString("type", "MCQ")
      val type = if (typeStr == "ESSAY") MockExamQuestionType.ESSAY else MockExamQuestionType.MCQ
      val optsArr = obj.optJSONArray("options")
      val opts =
        if (optsArr != null) (0 until optsArr.length()).map { optsArr.getString(it) } else emptyList()
      val effectiveType =
        if (type == MockExamQuestionType.MCQ && opts.size < 2) MockExamQuestionType.ESSAY else type
      result.add(
        MockExamQuestion(
          type = effectiveType,
          question = obj.getString("question"),
          options = opts,
          correctIndex =
            if (opts.isNotEmpty()) obj.optInt("correctIndex", 0).coerceIn(0, opts.size - 1) else 0,
          modelAnswer = obj.optString("modelAnswer", ""),
          explanation = obj.optString("explanation", ""),
        )
      )
    }
    if (result.isEmpty()) throw IllegalStateException("لم يتم إنشاء أسئلة صالحة.")
    return result
  }

  suspend fun gradeWrittenExamAnswers(
    subjectName: String,
    essayItems: List<Triple<Int, MockExamQuestion, String>>,
  ): List<EssayGradeFeedback> {
    if (essayItems.isEmpty()) return emptyList()
    val summaryPrompt = buildString {
      appendLine("المادة: $subjectName — صحح إجابات الطالب المقالية التالية بدقة من 10:")
      essayItems.forEach { (idx, q, studentAnswer) ->
        appendLine("---")
        appendLine("questionIndex: $idx")
        appendLine("السؤال: ${q.question}")
        appendLine("الإجابة النموذجية: ${q.modelAnswer}")
        appendLine("إجابة الطالب: ${studentAnswer.ifBlank { "لم يكتب إجابة" }}")
      }
    }

    val jsonStr =
      runWithFallback(primaryGradeModel, fallbackGradeModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(summaryPrompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
        sb.toString()
      }

    if (jsonStr.isBlank()) throw IllegalStateException("تعذر تصحيح الأسئلة المقالية.")
    val root = JSONObject(jsonStr)
    val arr = root.getJSONArray("grades")
    return (0 until arr.length()).map { i ->
      val obj = arr.getJSONObject(i)
      val score = obj.optInt("scoreOutOf10", 0).coerceIn(0, 10)
      EssayGradeFeedback(
        index = obj.getInt("questionIndex"),
        scoreOutOf10 = score,
        feedback = obj.optString("feedback", ""),
        isWeak = obj.optBoolean("isWeak", score < 6),
      )
    }
  }
}
