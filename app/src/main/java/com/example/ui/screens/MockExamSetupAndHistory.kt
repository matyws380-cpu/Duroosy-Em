package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.ExamQuestionMode
import com.example.ai.QuizDifficultyAr
import com.example.data.ExamAttemptEntity
import com.example.data.MockExamDraftEntity
import com.example.data.SubjectEntity
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MockExamSetupContent(
  subjectGroup: SubjectWithLessons?,
  allSubjects: List<SubjectWithLessons>,
  selectedSubjectId: Long,
  onSelectSubjectId: (Long) -> Unit,
  activeSubjectGroup: SubjectWithLessons?,
  activeSubject: SubjectEntity?,
  accentColor: Color,
  selectedFileIds: MutableList<Long>,
  selectedMode: ExamQuestionMode,
  onSelectMode: (ExamQuestionMode) -> Unit,
  questionCount: Int,
  onSelectQuestionCount: (Int) -> Unit,
  durationMinutes: Int,
  onSelectDurationMinutes: (Int) -> Unit,
  selectedDifficulty: QuizDifficultyAr,
  onSelectDifficulty: (QuizDifficultyAr) -> Unit,
  subjectAttempts: List<ExamAttemptEntity>,
  mockExamDraft: MockExamDraftEntity?,
  onResumeDraft: (MockExamDraftEntity) -> Unit,
  onRequestDiscardDraft: () -> Unit,
  onOpenAssistant: (Long) -> Unit,
  onStartExam: (
    subjectId: Long,
    subjectName: String,
    files: List<SubjectFileEntity>,
    questionCount: Int,
    durationMinutes: Int,
    mode: ExamQuestionMode,
    difficulty: QuizDifficultyAr,
  ) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (mockExamDraft != null) {
      val remMins = ((mockExamDraft.deadlineWallMillis - System.currentTimeMillis()).coerceAtLeast(0L) / 60000L).toInt()
      item {
        GlowingGlassCard(accentColor = CosmicGold, modifier = Modifier.testTag("mock_exam_draft_banner")) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Restore, contentDescription = null, tint = CosmicGold)
              Column(modifier = Modifier.weight(1f)) {
                Text("لديك بروفة غير مكتملة!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CosmicGold)
                Text(
                  text = "${mockExamDraft.subjectName} • ${mockExamDraft.examTitle} (${remMins} د متبقية)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onResumeDraft(mockExamDraft) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CosmicGold, contentColor = Color.Black),
                modifier = Modifier.weight(1f).testTag("resume_exam_draft_button"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("استئناف الآن", fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = onRequestDiscardDraft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("discard_exam_draft_button"),
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = UrgentCoral, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("إلغاء", color = UrgentCoral)
              }
            }
          }
        }
      }
    }

    if (subjectGroup == null && allSubjects.isNotEmpty()) {
      item {
        GlowingGlassCard(accentColor = CosmicVioletPrimary) {
          Text("اختر المادة:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            allSubjects.forEach { grp ->
              FilterChip(
                selected = selectedSubjectId == grp.subject.id,
                onClick = { onSelectSubjectId(grp.subject.id) },
                label = { Text("${grp.subject.name} (${grp.filesCount})") },
              )
            }
          }
        }
      }
    }

    if (activeSubjectGroup == null || activeSubjectGroup.files.isEmpty()) {
      item {
        DuroosyEmptyState(
          icon = Icons.Filled.Description,
          title = "ارفع ملزمة أولاً لتشغيل البروفة",
          subtitle = "تستطيع اختيار ملزمة أو عدة ملازم من قسم المساعد الذكي لعمل امتحان شامل بمؤقت.",
          actionLabel = if (activeSubject != null) "الانتقال للمساعد والملازم" else null,
          onAction = if (activeSubject != null) { { onOpenAssistant(activeSubject.id) } } else null,
        )
      }
    } else {
      item {
        GlowingGlassCard(accentColor = accentColor) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("1. اختر الملازم الداخلة في الامتحان:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              activeSubjectGroup.files.forEach { file ->
                val isSelected = selectedFileIds.contains(file.id)
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    if (isSelected) selectedFileIds.remove(file.id)
                    else selectedFileIds.add(file.id)
                  },
                  label = { Text("${file.title} (${file.pageCount} ص)") },
                )
              }
            }

            Text("2. نوع الأسئلة:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ExamQuestionMode.entries.forEach { mode ->
                FilterChip(
                  selected = selectedMode == mode,
                  onClick = { onSelectMode(mode) },
                  label = { Text(mode.labelAr) },
                )
              }
            }

            Text("3. عدد الأسئلة والوقت:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(5, 6, 8, 10).forEach { count ->
                FilterChip(selected = questionCount == count, onClick = { onSelectQuestionCount(count) }, label = { Text("$count أسئلة") })
              }
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(15, 25, 45, 60).forEach { mins ->
                FilterChip(selected = durationMinutes == mins, onClick = { onSelectDurationMinutes(mins) }, label = { Text("$mins دقيقة") })
              }
            }

            Text("4. مستوى الصعوبة:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              QuizDifficultyAr.entries.forEach { diff ->
                FilterChip(
                  selected = selectedDifficulty == diff,
                  onClick = { onSelectDifficulty(diff) },
                  label = { Text(diff.labelAr) },
                )
              }
            }

            val chosenFiles = activeSubjectGroup.files.filter { selectedFileIds.contains(it.id) }
            CosmicGradientButton(
              text = "ابدأ بروفة الامتحان الآن",
              icon = Icons.Filled.PlayArrow,
              enabled = chosenFiles.isNotEmpty() && activeSubject != null,
              colors = listOf(CosmicVioletPrimary, CosmicMagenta),
              onClick = {
                if (activeSubject != null) {
                  onStartExam(
                    activeSubject.id,
                    activeSubject.name,
                    chosenFiles,
                    questionCount,
                    durationMinutes,
                    selectedMode,
                    selectedDifficulty,
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("start_mock_exam_button"),
            )
          }
        }
      }
    }

    if (subjectAttempts.isNotEmpty()) {
      item {
        val avg = subjectAttempts.sumOf { it.scorePercent } / subjectAttempts.size
        GlowingGlassCard(accentColor = CosmicCyan) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.History, contentDescription = null, tint = CosmicCyan)
              Text("سجل البروفات والتحليل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text("المتوسط: $avg%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = CosmicGold)
          }
        }
      }
      items(subjectAttempts.take(8), key = { it.id }) { attempt ->
        val subjLabel = allSubjects.firstOrNull { it.subject.id == attempt.subjectId }?.subject?.name
        GlowingGlassCard(contentPadding = PaddingValues(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (subjLabel != null) "$subjLabel • ${attempt.examTitle}" else attempt.examTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (attempt.weakTopicsNote.isNotBlank()) "نقاط للمراجعة: ${attempt.weakTopicsNote}"
                  else "${attempt.correctCount}/${attempt.totalQuestions} صحيح",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = if (attempt.scorePercent >= 70) DoneEmeraldBg else UrgentCoralBg,
            ) {
              Text(
                text = "${attempt.scorePercent}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (attempt.scorePercent >= 70) DoneEmerald else UrgentCoral,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(40.dp)) }
  }
}
