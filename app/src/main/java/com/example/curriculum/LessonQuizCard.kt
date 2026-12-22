package com.example.curriculum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral

@Composable
internal fun LessonQuickCheckCard(
  lessonId: String,
  questions: List<String>,
  readingBodyStyle: TextStyle,
  modifier: Modifier = Modifier,
) {
  val checkedMap = remember(lessonId) { mutableStateMapOf<Int, Boolean>() }
  val doneCount = checkedMap.values.count { it }
  GlowingGlassCard(accentColor = CosmicGold, modifier = modifier.testTag("lesson_quick_check_card")) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = CosmicGold)
          Text("فحص سريع لفهمك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        Text(
          "$doneCount / ${questions.size}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = CosmicGold,
        )
      }
      Text(
        "اضغط على كل سؤال بعد التفكير في إجابته لتحديد ما استوعبته:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      questions.forEachIndexed { idx, prompt ->
        val isChecked = checkedMap[idx] == true
        Surface(
          shape = RoundedCornerShape(12.dp),
          color =
            if (isChecked) Color(0xFF10B981).copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
          border =
            BorderStroke(
              1.dp,
              if (isChecked) Color(0xFF10B981).copy(alpha = 0.45f)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { checkedMap[idx] = !isChecked },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (isChecked) Icons.Filled.CheckCircle else Icons.Filled.HelpOutline,
              contentDescription = if (isChecked) "تم فهم السؤال" else "لم يُراجع بعد",
              tint = if (isChecked) Color(0xFF10B981) else CosmicGold,
              modifier = Modifier.size(18.dp),
            )
            Text(prompt, style = readingBodyStyle, modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
internal fun LessonQuizCard(
  lesson: CurriculumLesson,
  lessonRecord: LessonProgressRecord,
  weakQuestionIds: Set<String>,
  quizOnlyWrongMode: Boolean,
  quizPracticeReveal: Boolean,
  selectedOptions: MutableMap<String, Int>,
  revealedAnswers: MutableMap<String, Boolean>,
  quizFeedbackSummary: String?,
  quizFeedbackIsWarning: Boolean,
  readingBodyStyle: TextStyle,
  onToggleOnlyWrongMode: () -> Unit,
  onSetPracticeReveal: (Boolean) -> Unit,
  onSubmitQuiz: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val displayedQuestions =
    if (quizOnlyWrongMode) lesson.questions.filter { it.questionId in weakQuestionIds }
    else lesson.questions

  GlowingGlassCard(
    accentColor = MaterialTheme.colorScheme.primary,
    modifier = modifier.testTag("lesson_quiz_card"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("اختبار الدرس وتصحيح الأخطاء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        if (lessonRecord.bestQuizScorePercent > 0) {
          Text(
            "الأفضل: ${lessonRecord.bestQuizScorePercent}%",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF10B981),
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = !quizPracticeReveal,
          onClick = { onSetPracticeReveal(false) },
          label = { Text("وضع الاختبار (إخفاء الإجابة)") },
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        FilterChip(
          selected = quizPracticeReveal,
          onClick = { onSetPracticeReveal(true) },
          label = { Text("وضع التدريب (كشف فوري)") },
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
      }

      if (quizOnlyWrongMode || lesson.questions.any { it.questionId in weakQuestionIds }) {
        TextButton(
          onClick = onToggleOnlyWrongMode,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(
            if (quizOnlyWrongMode) "عرض جميع أسئلة الدرس (${lesson.questions.size})" else "إعادة التدريب على الأخطاء فقط (${lesson.questions.count { it.questionId in weakQuestionIds }})",
            color = UrgentCoral,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Text(
        "المعروض الآن: ${displayedQuestions.size} من ${lesson.questions.size} سؤالاً",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (quizOnlyWrongMode && displayedQuestions.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF10B981).copy(alpha = 0.14f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "رائع! لا توجد أخطاء متبقية مسجّلة في هذا الدرس 🎉",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF10B981),
            )
            OutlinedButton(
              onClick = onToggleOnlyWrongMode,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("العودة إلى جميع أسئلة الدرس", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      displayedQuestions.forEachIndexed { qIdx, q ->
        val chosen = selectedOptions[q.questionId]
        val revealed = revealedAnswers[q.questionId] == true
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "${qIdx + 1}. [${q.type.labelAr} • ${q.difficulty}] ${q.prompt}",
              style = readingBodyStyle,
              fontWeight = FontWeight.Bold,
            )
            if (q.type.isObjective && q.options.isNotEmpty()) {
              q.options.forEachIndexed { optIdx, opt ->
                val isSelected = chosen == optIdx
                val isCorrect = optIdx == q.correctOptionIndex
                Surface(
                  onClick = {
                    selectedOptions[q.questionId] = optIdx
                    if (quizPracticeReveal) revealedAnswers[q.questionId] = true
                  },
                  shape = RoundedCornerShape(10.dp),
                  color =
                    when {
                      revealed && isCorrect -> Color(0xFF10B981).copy(alpha = 0.22f)
                      revealed && isSelected && !isCorrect -> UrgentCoral.copy(alpha = 0.22f)
                      isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                      else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    },
                  border =
                    BorderStroke(
                      1.dp,
                      when {
                        revealed && isCorrect -> Color(0xFF10B981)
                        revealed && isSelected && !isCorrect -> UrgentCoral
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                      },
                    ),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Text(opt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
              }
              if (revealed && chosen != null && chosen != q.correctOptionIndex) {
                q.wrongOptionReasons[chosen]?.takeIf { it.isNotBlank() }?.let { wrongReason ->
                  Text(
                    "لماذا خيارك غير دقيق؟ $wrongReason",
                    style = MaterialTheme.typography.labelSmall,
                    color = UrgentCoral,
                  )
                }
              }
            } else {
              OutlinedButton(
                onClick = { revealedAnswers[q.questionId] = !revealed },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text(if (revealed) "إخفاء الإجابة النموذجية" else "إظهار الإجابة النموذجية والتقييم الذاتي")
              }
            }

            if (revealed) {
              Text(
                "الإجابة النموذجية: ${q.modelAnswer}",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF10B981),
                fontWeight = FontWeight.Bold,
              )
              if (q.explanation.isNotBlank()) {
                Text(
                  "التفسير: ${q.explanation}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      Button(
        onClick = onSubmitQuiz,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_submit_quiz_btn"),
      ) {
        Text("تصحيح الاختبار وحفظ التقدّم", fontWeight = FontWeight.Bold)
      }

      if (quizFeedbackSummary != null) {
        Text(
          quizFeedbackSummary,
          style = MaterialTheme.typography.labelLarge,
          color = if (quizFeedbackIsWarning) CosmicGold else Color(0xFF10B981),
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
