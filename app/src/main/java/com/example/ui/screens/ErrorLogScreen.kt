package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ErrorNoteEntity
import com.example.data.SubjectWithLessons
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.StudioTileItem
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg

private enum class ErrorLogFilter(val labelAr: String) {
  UNRESOLVED("تحتاج مراجعة"),
  RESOLVED("تم إتقانها"),
  ALL("الكل"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorLogScreen(
  subjectGroup: SubjectWithLessons?,
  allSubjects: List<SubjectWithLessons> = emptyList(),
  allErrorNotes: List<ErrorNoteEntity> = emptyList(),
  onBack: () -> Unit,
  onAddManualError: (subjectId: Long, question: String, wrongAnswer: String, correctAnswer: String, explanation: String) -> Unit,
  onToggleResolved: (ErrorNoteEntity) -> Unit,
  onMarkErrorNoteReviewed: (ErrorNoteEntity, Boolean) -> Unit,
  onDeleteNote: (ErrorNoteEntity) -> Unit,
  onExportErrorsPdf: (title: String, lines: List<String>) -> Unit,
) {
  val accentColor =
    subjectGroup?.let { subjectColorForIndex(it.subject.colorIndex) } ?: UrgentCoral
  var selectedSubjectFilter by remember(subjectGroup) { mutableStateOf(subjectGroup?.subject?.id) }
  var activeFilter by remember { mutableStateOf(ErrorLogFilter.UNRESOLVED) }
  var showAddDialog by remember { mutableStateOf(false) }
  var showStatsDialog by remember { mutableStateOf(false) }
  var noteToDelete by remember { mutableStateOf<ErrorNoteEntity?>(null) }

  var retestMode by remember { mutableStateOf(false) }
  var retestQueueIds by remember { mutableStateOf<List<Long>>(emptyList()) }
  var retestIndex by remember { mutableIntStateOf(0) }
  var revealAnswer by remember { mutableStateOf(false) }

  BackHandler {
    if (retestMode) {
      retestMode = false
    } else {
      onBack()
    }
  }

  val baseNotes =
    remember(subjectGroup, allErrorNotes, selectedSubjectFilter) {
      when {
        subjectGroup != null -> subjectGroup.errorNotes
        selectedSubjectFilter != null -> allErrorNotes.filter { it.subjectId == selectedSubjectFilter }
        else -> allErrorNotes
      }
    }

  val filteredNotes =
    remember(baseNotes, activeFilter) {
      when (activeFilter) {
        ErrorLogFilter.UNRESOLVED -> baseNotes.filter { !it.isResolved }
        ErrorLogFilter.RESOLVED -> baseNotes.filter { it.isResolved }
        ErrorLogFilter.ALL -> baseNotes
      }
    }

  val retestPool = remember(baseNotes) { baseNotes.filter { !it.isResolved }.ifEmpty { baseNotes } }
  val notesById = remember(baseNotes) { baseNotes.associateBy { it.id } }

  if (showAddDialog) {
    AddManualErrorDialog(
      defaultSubjectId = subjectGroup?.subject?.id ?: selectedSubjectFilter ?: allSubjects.firstOrNull()?.subject?.id ?: 0L,
      subjects = if (subjectGroup == null) allSubjects else emptyList(),
      onDismiss = { showAddDialog = false },
      onConfirm = { sid, q, wrong, correct, exp ->
        if (sid > 0L) onAddManualError(sid, q, wrong, correct, exp)
        showAddDialog = false
      },
    )
  }

  val pendingDelete = noteToDelete
  if (pendingDelete != null) {
    DuroosyConfirmDialog(
      title = "حذف الخطأ؟",
      message = "هل تريد حذف \"${pendingDelete.question}\" من دفتر الأخطاء؟",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      confirmTestTag = "confirm_delete_error_button",
      onConfirm = {
        onDeleteNote(pendingDelete)
        noteToDelete = null
      },
      onDismiss = { noteToDelete = null },
    )
  }

  if (showStatsDialog) {
    val total = baseNotes.size
    val resolved = baseNotes.count { it.isResolved }
    val pending = total - resolved
    val totalReviews = baseNotes.sumOf { it.reviewCount }
    AlertDialog(
      onDismissRequest = { showStatsDialog = false },
      title = { Text("تحليل الأخطاء المتكررة") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("• إجمالي الأخطاء المسجلة: $total")
          Text("• أخطاء تم إتقانها: $resolved", color = DoneEmerald, fontWeight = FontWeight.Bold)
          Text("• أخطاء ما زالت تحتاج مراجعة: $pending", color = UrgentCoral, fontWeight = FontWeight.Bold)
          Text("• عدد مرات إعادة الاختبار على الأخطاء: $totalReviews")
        }
      },
      confirmButton = {
        TextButton(onClick = { showStatsDialog = false }) { Text("إغلاق") }
      },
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
                if (subjectGroup != null) "${stringResource(R.string.error_log_title)} • ${subjectGroup.subject.name}"
                else stringResource(R.string.error_log_title),
              fontWeight = FontWeight.ExtraBold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = { if (retestMode) retestMode = false else onBack() },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("error_log_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          actions = {
            if (baseNotes.isNotEmpty()) {
              IconButton(
                onClick = {
                  val lines =
                    baseNotes.mapIndexed { idx, n ->
                      "${idx + 1}. ${n.question}\n   الإجابة الصحيحة: ${n.correctAnswer}" +
                        if (n.explanation.isNotBlank()) "\n   التوضيح: ${n.explanation}" else ""
                    }
                  onExportErrorsPdf("دفتر أخطائي • ${subjectGroup?.subject?.name ?: "كل المواد"}", lines)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "تصدير PDF", tint = CosmicCyan)
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      floatingActionButton = {
        if (!retestMode && (subjectGroup != null || allSubjects.isNotEmpty())) {
          FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = accentColor,
            contentColor = Color.White,
            modifier = Modifier.testTag("add_error_note_fab"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة خطأ جديد")
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        val activeRetestItems = remember(retestQueueIds, notesById) {
          retestQueueIds.mapNotNull { notesById[it] }
        }
        if (retestMode && activeRetestItems.isNotEmpty()) {
          val safeIdx = retestIndex.coerceIn(0, activeRetestItems.lastIndex)
          val item = activeRetestItems[safeIdx]
          Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "اختبار الأخطاء • سؤال ${safeIdx + 1} من ${activeRetestItems.size}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = CosmicCyan,
            )
            GlowingGlassCard(accentColor = UrgentCoral) {
              if (item.sourceTitle.isNotBlank()) {
                Text(item.sourceTitle, style = MaterialTheme.typography.labelSmall, color = CosmicGold)
                Spacer(Modifier.height(4.dp))
              }
              Text(item.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(14.dp))
              if (!revealAnswer) {
                CosmicGradientButton(
                  text = "اكشف الإجابة الصحيحة",
                  icon = Icons.Filled.Visibility,
                  onClick = { revealAnswer = true },
                  colors = listOf(CosmicVioletPrimary, CosmicCyan),
                  modifier = Modifier.fillMaxWidth(),
                )
              } else {
                Surface(shape = RoundedCornerShape(12.dp), color = DoneEmeraldBg, modifier = Modifier.fillMaxWidth()) {
                  Text(
                    text = "الصحيح: ${item.correctAnswer}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = DoneEmerald,
                    modifier = Modifier.padding(12.dp),
                  )
                }
                if (item.explanation.isNotBlank()) {
                  Spacer(Modifier.height(8.dp))
                  Text("التوضيح: ${item.explanation}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedButton(
                    onClick = {
                      onMarkErrorNoteReviewed(item, false)
                      revealAnswer = false
                      if (safeIdx < activeRetestItems.lastIndex) retestIndex++ else retestMode = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("ما زال صعباً")
                  }
                  Button(
                    onClick = {
                      onMarkErrorNoteReviewed(item, true)
                      revealAnswer = false
                      if (safeIdx < activeRetestItems.lastIndex) retestIndex++ else retestMode = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DoneEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("تأكدت وأتقنته ✓", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  StudioTileItem(
                    title = "+ إضافة خطأ",
                    subtitle = "سجّل فكرة أو قانون",
                    icon = Icons.Filled.Add,
                    gradientColors = listOf(CosmicVioletPrimary, CosmicMagenta),
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f),
                  )
                  StudioTileItem(
                    title = "الأخطاء المسجلة",
                    subtitle = "مفتوح: ${baseNotes.count { !it.isResolved }}",
                    icon = Icons.Filled.ErrorOutline,
                    gradientColors = listOf(UrgentCoral, CosmicMagenta),
                    onClick = { activeFilter = ErrorLogFilter.UNRESOLVED },
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  StudioTileItem(
                    title = "إعادة الاختبار في أخطائي",
                    subtitle = if (retestPool.isEmpty()) "لا توجد أخطاء" else "${retestPool.size} أسئلة جاهزة",
                    icon = Icons.Filled.Quiz,
                    gradientColors = listOf(CosmicCyan, CosmicEmerald),
                    onClick = {
                      if (retestPool.isNotEmpty()) {
                        retestQueueIds = retestPool.map { it.id }
                        retestIndex = 0
                        revealAnswer = false
                        retestMode = true
                      }
                    },
                    testTag = "retest_errors_tile",
                    modifier = Modifier.weight(1f),
                  )
                  StudioTileItem(
                    title = "التحليل والإحصائيات",
                    subtitle = "نسبة الإتقان",
                    icon = Icons.Filled.Analytics,
                    gradientColors = listOf(CosmicGold, UrgentCoral),
                    onClick = { showStatsDialog = true },
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            if (subjectGroup == null && allSubjects.isNotEmpty()) {
              item {
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = selectedSubjectFilter == null,
                    onClick = { selectedSubjectFilter = null },
                    label = { Text("كل المواد") },
                  )
                  allSubjects.forEach { group ->
                    FilterChip(
                      selected = selectedSubjectFilter == group.subject.id,
                      onClick = { selectedSubjectFilter = group.subject.id },
                      label = { Text(group.subject.name) },
                    )
                  }
                }
              }
            }

            item {
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ErrorLogFilter.entries.forEach { filter ->
                  val count =
                    when (filter) {
                      ErrorLogFilter.UNRESOLVED -> baseNotes.count { !it.isResolved }
                      ErrorLogFilter.RESOLVED -> baseNotes.count { it.isResolved }
                      ErrorLogFilter.ALL -> baseNotes.size
                    }
                  FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text("${filter.labelAr} ($count)") },
                    modifier = Modifier.testTag("error_filter_${filter.name.lowercase()}"),
                  )
                }
              }
            }

            if (filteredNotes.isEmpty()) {
              item {
                DuroosyEmptyState(
                  icon = Icons.Filled.ErrorOutline,
                  title =
                    when (activeFilter) {
                      ErrorLogFilter.UNRESOLVED -> "ممتاز! مافيش أخطاء مفتوحة للمراجعة"
                      ErrorLogFilter.RESOLVED -> "لسه ما علمتش على أي خطأ إنه تم إتقانه"
                      ErrorLogFilter.ALL -> "دفتر الأخطاء فاضي حالياً"
                    },
                  subtitle = "جرّب اختبار من المساعد الذكي أو أضف سؤال غلطت فيه يدوياً.",
                )
              }
            } else {
              itemsIndexed(filteredNotes, key = { _, item -> item.id }) { _, note ->
                ErrorNoteCard(
                  note = note,
                  onToggleResolved = { onToggleResolved(note) },
                  onDelete = { noteToDelete = note },
                )
              }
            }

            item { Spacer(Modifier.height(72.dp)) }
          }
        }
      }
    }
  }
}

@Composable
private fun ErrorNoteCard(
  note: ErrorNoteEntity,
  onToggleResolved: () -> Unit,
  onDelete: () -> Unit,
) {
  GlowingGlassCard(
    accentColor = if (note.isResolved) DoneEmerald else UrgentCoral,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (note.sourceTitle.isNotBlank()) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
              Text(
                text = "${note.sourceTitle} • مراجعات: ${note.reviewCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Text(text = note.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_error_${note.id}"),
        ) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      if (note.wrongAnswer.isNotBlank()) {
        Surface(shape = RoundedCornerShape(10.dp), color = UrgentCoralBg, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "إجابتك السابقة: ${note.wrongAnswer}",
            style = MaterialTheme.typography.bodySmall,
            color = UrgentCoral,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }

      Surface(shape = RoundedCornerShape(10.dp), color = DoneEmeraldBg, modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "الإجابة الصحيحة: ${note.correctAnswer}",
          style = MaterialTheme.typography.bodySmall,
          color = DoneEmerald,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
      }

      if (note.explanation.isNotBlank()) {
        Text(
          text = "التوضيح: ${note.explanation}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedButton(
        onClick = onToggleResolved,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("toggle_error_resolved_${note.id}"),
      ) {
        Icon(
          imageVector = if (note.isResolved) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (note.isResolved) DoneEmerald else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (note.isResolved) "تم إتقانها ✓ (اضغط للإرجاع)" else "علّم كـ تم إتقانها ✓",
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun AddManualErrorDialog(
  defaultSubjectId: Long,
  subjects: List<SubjectWithLessons>,
  onDismiss: () -> Unit,
  onConfirm: (subjectId: Long, question: String, wrongAnswer: String, correctAnswer: String, explanation: String) -> Unit,
) {
  var selectedSubjectId by remember(defaultSubjectId) { mutableStateOf(defaultSubjectId) }
  var question by remember { mutableStateOf("") }
  var wrongAnswer by remember { mutableStateOf("") }
  var correctAnswer by remember { mutableStateOf("") }
  var explanation by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة خطأ جديد") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (subjects.isNotEmpty()) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            subjects.forEach { group ->
              FilterChip(
                selected = selectedSubjectId == group.subject.id,
                onClick = { selectedSubjectId = group.subject.id },
                label = { Text(group.subject.name) },
              )
            }
          }
        }
        OutlinedTextField(
          value = question,
          onValueChange = { question = it },
          label = { Text("السؤال أو القاعدة") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 3,
        )
        OutlinedTextField(
          value = wrongAnswer,
          onValueChange = { wrongAnswer = it },
          label = { Text("الخطأ الشائع (اختياري)") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 2,
        )
        OutlinedTextField(
          value = correctAnswer,
          onValueChange = { correctAnswer = it },
          label = { Text("الإجابة الصحيحة") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 3,
        )
        OutlinedTextField(
          value = explanation,
          onValueChange = { explanation = it },
          label = { Text("ملحوظة / سبب الحل (اختياري)") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 3,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedSubjectId, question, wrongAnswer, correctAnswer, explanation) },
        enabled = question.isNotBlank() && correctAnswer.isNotBlank() && selectedSubjectId > 0L,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
