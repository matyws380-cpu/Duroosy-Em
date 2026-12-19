package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ExamQuestionMode
import com.example.ai.MockExamQuestionType
import com.example.ai.QuizDifficultyAr
import com.example.data.ExamAttemptEntity
import com.example.data.MockExamDraftEntity
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.ui.MockExamUiState
import com.example.ui.components.AnimatedAiStudioLoader
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.DuroosyErrorState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockExamScreen(
  subjectGroup: SubjectWithLessons?,
  allSubjects: List<SubjectWithLessons> = emptyList(),
  allExamAttempts: List<ExamAttemptEntity> = emptyList(),
  mockExamState: MockExamUiState,
  mockExamDraft: MockExamDraftEntity? = null,
  onBack: () -> Unit,
  onOpenAssistant: (Long) -> Unit,
  onResumeDraft: (MockExamDraftEntity) -> Unit = {},
  onDiscardDraft: () -> Unit = {},
  onStartExam: (
    subjectId: Long,
    subjectName: String,
    files: List<SubjectFileEntity>,
    questionCount: Int,
    durationMinutes: Int,
    mode: ExamQuestionMode,
    difficulty: QuizDifficultyAr,
  ) -> Unit,
  onSelectMcqOption: (questionIndex: Int, optionIndex: Int) -> Unit,
  onUpdateEssayAnswer: (questionIndex: Int, text: String) -> Unit,
  onSubmitExam: (subjectName: String, mcqSelections: List<Int?>, essayTexts: List<String>) -> Unit,
  onSaveMistakes: (subjectId: Long) -> Unit,
  onResetExam: () -> Unit,
  onExportResultPdf: (title: String, lines: List<String>) -> Unit,
) {
  var showExitConfirm by remember { mutableStateOf(false) }
  var showDiscardDraftConfirm by remember { mutableStateOf(false) }

  val handleNavigateBack: () -> Unit = {
    if (mockExamState is MockExamUiState.Active || mockExamState is MockExamUiState.Grading) {
      showExitConfirm = true
    } else {
      onBack()
    }
  }

  BackHandler(onBack = handleNavigateBack)

  var selectedSubjectId by remember(subjectGroup, allSubjects) {
    mutableStateOf(
      subjectGroup?.subject?.id
        ?: allSubjects.firstOrNull { it.filesCount > 0 }?.subject?.id
        ?: allSubjects.firstOrNull()?.subject?.id
        ?: 0L
    )
  }

  val activeSubjectGroup =
    subjectGroup ?: allSubjects.firstOrNull { it.subject.id == selectedSubjectId }
  val activeSubject = activeSubjectGroup?.subject
  val accentColor =
    activeSubject?.let { subjectColorForIndex(it.colorIndex) } ?: CosmicVioletPrimary

  val selectedFileIds =
    remember(activeSubjectGroup?.files) {
      mutableStateListOf<Long>().apply {
        activeSubjectGroup?.files?.firstOrNull()?.let { add(it.id) }
      }
    }
  var selectedMode by remember { mutableStateOf(ExamQuestionMode.MIXED) }
  var selectedDifficulty by remember { mutableStateOf(QuizDifficultyAr.HARD) }
  var questionCount by remember { mutableIntStateOf(6) }
  var durationMinutes by remember { mutableIntStateOf(25) }

  val subjectAttempts =
    remember(allExamAttempts, activeSubject?.id, subjectGroup) {
      if (subjectGroup != null) allExamAttempts.filter { it.subjectId == subjectGroup.subject.id }
      else allExamAttempts
    }

  if (showExitConfirm) {
    DuroosyConfirmDialog(
      title = "مغادرة الامتحان؟",
      message = "مسودة إجاباتك والمؤقت محفوظان بأمان ويمكنك استئنافهما في أي وقت. هل تريد الخروج الآن؟",
      confirmLabel = "خروج مؤقت",
      confirmTestTag = "confirm_exit_mock_exam",
      onConfirm = {
        showExitConfirm = false
        onBack()
      },
      onDismiss = { showExitConfirm = false },
    )
  }

  if (showDiscardDraftConfirm) {
    DuroosyConfirmDialog(
      title = "حذف المسودة غير المكتملة؟",
      message = "سيتم مسح الأسئلة والإجابات غير المسلمة نهائياً.",
      confirmLabel = "حذف المسودة",
      isDestructive = true,
      confirmTestTag = "confirm_discard_exam_draft",
      onConfirm = {
        showDiscardDraftConfirm = false
        onDiscardDraft()
      },
      onDismiss = { showDiscardDraftConfirm = false },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text =
                if (activeSubject != null) "بروفة الامتحانات • ${activeSubject.name}"
                else "الامتحانات التجريبية والتقييم",
              fontWeight = FontWeight.ExtraBold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = handleNavigateBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("mock_exam_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        AnimatedContent(
          targetState = mockExamState,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "mock_exam_state_anim",
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        ) { state ->
          when (state) {
            MockExamUiState.Setup -> {
              MockExamSetupContent(
                subjectGroup = subjectGroup,
                allSubjects = allSubjects,
                selectedSubjectId = selectedSubjectId,
                onSelectSubjectId = { selectedSubjectId = it },
                activeSubjectGroup = activeSubjectGroup,
                activeSubject = activeSubject,
                accentColor = accentColor,
                selectedFileIds = selectedFileIds,
                selectedMode = selectedMode,
                onSelectMode = { selectedMode = it },
                questionCount = questionCount,
                onSelectQuestionCount = { questionCount = it },
                durationMinutes = durationMinutes,
                onSelectDurationMinutes = { durationMinutes = it },
                selectedDifficulty = selectedDifficulty,
                onSelectDifficulty = { selectedDifficulty = it },
                subjectAttempts = subjectAttempts,
                mockExamDraft = mockExamDraft,
                onResumeDraft = onResumeDraft,
                onRequestDiscardDraft = { showDiscardDraftConfirm = true },
                onOpenAssistant = onOpenAssistant,
                onStartExam = onStartExam,
              )
            }

            is MockExamUiState.Loading,
            is MockExamUiState.Grading -> {
              val statusText =
                if (state is MockExamUiState.Loading) state.statusText
                else (state as MockExamUiState.Grading).statusText
              Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                GlowingGlassCard(accentColor = accentColor) {
                  AnimatedAiStudioLoader(
                    statusText = statusText,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }

            is MockExamUiState.Active -> {
              val mins = state.remainingSeconds / 60
              val secs = state.remainingSeconds % 60
              val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
              val isUrgentTime = state.remainingSeconds < 120
              val timerColor = if (isUrgentTime) UrgentCoral else CosmicCyan

              Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                  color = if (isUrgentTime) UrgentCoralBg else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(text = state.examTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(18.dp))
                        Text(text = timeFormatted, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = timerColor)
                      }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                      progress = { if (state.totalSeconds == 0) 0f else state.remainingSeconds.toFloat() / state.totalSeconds.toFloat() },
                      color = timerColor,
                      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                  }
                }

                LazyColumn(
                  modifier = Modifier.weight(1f).fillMaxWidth(),
                  contentPadding = PaddingValues(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  itemsIndexed(state.questions) { idx, q ->
                    GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
                      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = accentColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                          Text(
                            text = if (q.type == MockExamQuestionType.MCQ) "سؤال ${idx + 1} • اختيار من متعدد" else "سؤال ${idx + 1} • مقالي / مسألة",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          )
                        }
                        Text(text = q.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        if (q.type == MockExamQuestionType.MCQ) {
                          q.options.forEachIndexed { optIdx, optText ->
                            val chosen = state.mcqSelections.getOrNull(idx) == optIdx
                            Surface(
                              shape = RoundedCornerShape(12.dp),
                              color = if (chosen) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                              border = BorderStroke(1.dp, if (chosen) accentColor else Color.Transparent),
                              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectMcqOption(idx, optIdx) },
                            ) {
                              Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = chosen, onClick = { onSelectMcqOption(idx, optIdx) })
                                Text(text = optText, style = MaterialTheme.typography.bodyMedium)
                              }
                            }
                          }
                        } else {
                          OutlinedTextField(
                            value = state.essayTexts.getOrNull(idx).orEmpty(),
                            onValueChange = { onUpdateEssayAnswer(idx, it) },
                            label = { Text("اكتب إجابتك أو خطوات الحل هنا...") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("essay_input_$idx"),
                          )
                        }
                      }
                    }
                  }

                  item {
                    Button(
                      onClick = {
                        onSubmitExam(activeSubject?.name ?: state.examTitle, state.mcqSelections, state.essayTexts)
                      },
                      shape = RoundedCornerShape(16.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = DoneEmerald),
                      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_mock_exam_button"),
                    ) {
                      Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = null)
                      Spacer(Modifier.width(8.dp))
                      Text("تسليم البروفة وتصحيحها", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(24.dp))
                  }
                }
              }
            }

            is MockExamUiState.Finished -> {
              var mistakesSaved by remember(state) { mutableStateOf(false) }

              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                item {
                  GlowingGlassCard(accentColor = if (state.scorePercent >= 70) DoneEmerald else UrgentCoral) {
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      CompletionRing(
                        progress = state.scorePercent / 100f,
                        ringSize = 96.dp,
                        strokeWidth = 10.dp,
                        activeColor = if (state.scorePercent >= 70) DoneEmerald else UrgentCoral,
                      ) {
                        Text(
                          text = "${state.scorePercent}%",
                          style = MaterialTheme.typography.titleLarge,
                          fontWeight = FontWeight.ExtraBold,
                          color = if (state.scorePercent >= 70) DoneEmerald else UrgentCoral,
                        )
                      }

                      Text(
                        text =
                          when {
                            state.scorePercent >= 85 -> "ممتاز يا بطل! مستوى جاهز للامتحان النهائي"
                            state.scorePercent >= 65 -> "أداء جيد جداً! راجع النقاط الناقصة لترفع درجتك"
                            else -> "بداية مهمة — احفظ الأخطاء في دفترك وراجعها فوراً"
                          },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                      )

                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                          onClick = {
                            val targetSid = if (state.subjectId != 0L) state.subjectId else selectedSubjectId
                            onSaveMistakes(targetSid)
                            mistakesSaved = true
                          },
                          enabled = !mistakesSaved,
                          shape = RoundedCornerShape(12.dp),
                          modifier = Modifier.weight(1f).testTag("save_mock_mistakes_button"),
                        ) {
                          Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text(if (mistakesSaved) "تم الحفظ ✓" else "احفظ الأخطاء", maxLines = 1)
                        }
                        OutlinedButton(
                          onClick = {
                            val report =
                              buildList {
                                add("النتيجة: ${state.scorePercent}%")
                                state.questions.forEachIndexed { i, q ->
                                  add("س${i + 1}: ${q.question}")
                                  if (q.type == MockExamQuestionType.MCQ) {
                                    add("   الصحيح: ${q.options.getOrNull(q.correctIndex).orEmpty()}")
                                  } else {
                                    add("   الإجابة النموذجية: ${q.modelAnswer}")
                                  }
                                }
                              }
                            onExportResultPdf("نتيجة ${state.examTitle}", report)
                          },
                          shape = RoundedCornerShape(12.dp),
                        ) {
                          Icon(Icons.Filled.PictureAsPdf, contentDescription = "تصدير PDF", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(onClick = onResetExam, shape = RoundedCornerShape(12.dp)) {
                          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                      }
                    }
                  }
                }

                itemsIndexed(state.questions) { idx, q ->
                  GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("س${idx + 1}: ${q.question}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      if (q.type == MockExamQuestionType.MCQ) {
                        val chosen = state.mcqSelections.getOrNull(idx)
                        val isRight = chosen == q.correctIndex
                        Surface(color = if (isRight) DoneEmeraldBg else UrgentCoralBg, shape = RoundedCornerShape(8.dp)) {
                          Text(
                            text =
                              if (isRight) "إجابتك صحيحة ✓"
                              else "إجابتك: ${chosen?.let { q.options.getOrNull(it) } ?: "لم تُحل"} • الصحيح: ${q.options.getOrNull(q.correctIndex).orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isRight) DoneEmerald else UrgentCoral,
                            modifier = Modifier.padding(8.dp),
                          )
                        }
                        if (q.explanation.isNotBlank()) {
                          Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                      } else {
                        val grade = state.essayGrades[idx]
                        val studentAns = state.essayTexts.getOrNull(idx).orEmpty().ifBlank { "لم تُكتب إجابة" }
                        if (grade != null) {
                          Surface(color = if (!grade.isWeak) DoneEmeraldBg else UrgentCoralBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                              text = "التقييم: ${grade.scoreOutOf10} / 10 — ${grade.feedback}",
                              style = MaterialTheme.typography.bodySmall,
                              fontWeight = FontWeight.Bold,
                              color = if (!grade.isWeak) DoneEmerald else UrgentCoral,
                              modifier = Modifier.padding(8.dp),
                            )
                          }
                        }
                        Text("إجابتك: $studentAns", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("الإجابة النموذجية: ${q.modelAnswer}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                      }
                    }
                  }
                }

                item { Spacer(Modifier.height(36.dp)) }
              }
            }

            is MockExamUiState.Error -> {
              Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                DuroosyErrorState(
                  title = "تعذر إكمال البروفة",
                  message = state.message,
                  retryLabel = "حاول مرة أخرى",
                  onRetry = onResetExam,
                )
              }
            }
          }
        }
      }
    }
  }
}
