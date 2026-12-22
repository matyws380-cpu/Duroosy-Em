package com.example.ai

import com.example.data.AiTutorLevel

/**
 * Extended explanation styles supported by Dorry AI (دُرّي AI) without breaking
 * the persisted AiTutorLevel enum used in older backups.
 */
enum class DorryExplanationStyle(
  val labelAr: String,
  val labelEn: String,
  val promptHint: String,
) {
  SIMPLIFIED("مبسط جداً", "Simple", "اشرح ببساطة تامة بدون مصطلحات معقدة، كأنك صديق يشرح الفكرة لأول مرة."),
  BALANCED("متوازن", "Balanced", "اشرح بأسلوب واضح ومنهجي يجمع بين الفهم والتطبيق."),
  DETAILED("تفصيلي", "Detailed", "اشرح بتفصيل شامل خطوة بخطوة مع تغطية الحالات الخاصة والاستثناءات."),
  ACADEMIC("أكاديمي", "Academic", "استخدم صياغة علمية دقيقة ومصطلحات المنهج الرسمية مع تعليل واضح."),
  EXAMPLES("بأمثلة", "Examples", "ركّز على أمثلة عملية يومية وتمارين محلولة توضح الفكرة."),
  STEP_BY_STEP("خطوة بخطوة", "Step-by-step", "قسّم الحل أو الفكرة إلى خطوات مرقمة قصيرة وواضحة."),
  QUICK_REVIEW("مراجعة سريعة", "Quick review", "لخّص أهم النقاط والقوانين فقط في نقاط مركّزة للحفظ السريع."),
  PRE_EXAM("قبل الامتحان", "Exam prep", "ركّز على أهم أسئلة الامتحان والأفكار المتكررة والفخاخ الشائعة."),
  ANSWER_EVAL("تقييم إجابتي", "Evaluate answer", "قيّم إجابة الطالب بدقة: حدّد نقاط الصواب، النقاط الناقصة، الأخطاء المفاهيمية، وقدّم الإجابة النموذجية وكيفية التحسين (مع توضيح أن هذا تقييم تدريبي وليس درجة رسمية)."),
  CONCEPT_COMPARISON("مقارنة المفاهيم", "Compare concepts", "اعرض مقارنة منظّمة في جدول أو نقاط واضحة بين المفهومين من حيث التعريف والوظيفة والقانون والأمثلة ومتى يُستخدم كل منهما."),
  FROM_ZERO("علّمني من الصفر", "Teach from zero", "افترض أن الطالب لا يعرف أي خلفية مسبقة: ابدأ بالمفهوم التمهيدي البسيط ثم تدرّج خطوة بخطوة حتى مستوى أسئلة الامتحان.");

  companion object {
    fun fromKey(key: String?, fallback: AiTutorLevel = AiTutorLevel.BALANCED): DorryExplanationStyle =
      entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
        ?: when (fallback) {
          AiTutorLevel.SIMPLIFIED -> SIMPLIFIED
          AiTutorLevel.BALANCED -> BALANCED
          AiTutorLevel.ADVANCED -> PRE_EXAM
        }
  }
}

data class TutorHistoryTurn(
  val isFromStudent: Boolean,
  val text: String,
)

data class DorryContextWindow(
  val compressedMemorySummary: String,
  val recentTurns: List<TutorHistoryTurn>,
)

object DorryAiContext {

  /**
   * Builds a token-efficient sliding context window:
   * - Keeps the latest [maxRecentTurns] messages verbatim for multi-turn chat.
   * - Compresses older messages into a short memory digest so long conversations stay relevant
   *   without overflowing context or wasting tokens.
   */
  fun buildWindow(
    history: List<TutorHistoryTurn>,
    maxRecentTurns: Int = 10,
    maxSummaryChars: Int = 900,
    maxTurnChars: Int = 700,
  ): DorryContextWindow {
    if (history.isEmpty()) return DorryContextWindow("", emptyList())
    val safeRecent = maxRecentTurns.coerceIn(2, 20)
    val recent =
      history.takeLast(safeRecent).map { turn ->
        val cleaned = turn.text.trim()
        val clipped =
          if (cleaned.length > maxTurnChars) cleaned.take(maxTurnChars) + "..." else cleaned
        turn.copy(text = clipped)
      }
    val older = if (history.size > safeRecent) history.dropLast(safeRecent) else emptyList()
    if (older.isEmpty()) return DorryContextWindow("", recent)

    val sb = StringBuilder()
    for (turn in older.takeLast(12)) {
      val snippet = turn.text.replace('\n', ' ').trim().take(90)
      if (snippet.isBlank()) continue
      val role = if (turn.isFromStudent) "طالب" else "دُرّي"
      val line = "- $role: $snippet\n"
      if (sb.length + line.length > maxSummaryChars) break
      sb.append(line)
    }
    return DorryContextWindow(sb.toString().trim(), recent)
  }

  /** Computes bounded exponential backoff delay for transient retry attempts. */
  fun retryDelayMillis(attempt: Int, baseMillis: Long = 450L, maxMillis: Long = 2200L): Long {
    val safeAttempt = attempt.coerceIn(0, 4)
    val computed = baseMillis * (1L shl safeAttempt)
    return computed.coerceAtMost(maxMillis)
  }
}
