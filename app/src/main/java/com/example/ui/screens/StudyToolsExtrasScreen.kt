package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.MemorizationItemEntity
import com.example.data.ReflectionNoteEntity
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryTipCard
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicVioletPrimary

/**
 * مساعد الحفظ — Segment-based memorization helper backed strictly by Room (memorization_items).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorizationHelperScreen(
  uiState: StudyUiState,
  onBack: () -> Unit,
  onAddItem: (subjectId: Long?, title: String, contentText: String, category: String, totalSegments: Int) -> Unit,
  onUpdateItem: (MemorizationItemEntity) -> Unit,
  onDeleteItem: (MemorizationItemEntity) -> Unit,
) {
  BackHandler(onBack = onBack)
  var showAddDialog by remember { mutableStateOf(false) }

  if (showAddDialog) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("نص للحفظ") }
    var segments by remember { mutableIntStateOf(3) }

    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text("إضافة نص جديد للحفظ") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("العنوان (مثال: سورة، قانون، قصيدة)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mem_title_input"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("النص المطلوب حفظه") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("mem_body_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("قرآن/نصوص", "تعريف", "قانون", "كلمات").forEach { c ->
              FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("عدد المقاطع: $segments", style = MaterialTheme.typography.labelLarge)
            Row {
              TextButton(onClick = { if (segments > 1) segments-- }) { Text("−") }
              TextButton(onClick = { if (segments < 20) segments++ }) { Text("+") }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isNotBlank() && body.isNotBlank()) {
              onAddItem(null, title, body, category, segments)
              showAddDialog = false
            }
          },
          modifier = Modifier.testTag("mem_save_button"),
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.memorization_helper_title), fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("mem_add_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "إضافة نص للحفظ")
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            DorryTipCard(
              title = "الحفظ بالتقسيم والتكرار",
              message = "قسّم أي نص أو قانون أو آيات لمقاطع صغيرة وأخفِ النص لتختبر ذاكرتك فعلياً.",
              expression = DorryExpression.STUDYING,
            )
          }

          if (uiState.memorizationItems.isEmpty()) {
            item {
              GlowingGlassCard {
                Text("لا توجد نصوص للحفظ بعد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                  "اضغط على زر (+) لإضافة نصوص، قوانين، تعريفات، أو آيات تريد تثبيتها.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            items(uiState.memorizationItems, key = { it.id }) { item ->
              var hidden by remember(item.id) { mutableStateOf(false) }
              val frac =
                if (item.totalSegments <= 0) 0f
                else (item.completedSegments.toFloat() / item.totalSegments.toFloat()).coerceIn(0f, 1f)
              GlowingGlassCard(accentColor = if (item.isMastered) CosmicEmerald else CosmicVioletPrimary) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    Text(
                      "${item.category} • مراجعات: ${item.reviewCount}",
                      style = MaterialTheme.typography.labelSmall,
                      color = CosmicCyan,
                    )
                  }
                  IconButton(
                    onClick = { hidden = !hidden },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = if (hidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                      contentDescription = if (hidden) "إظهار النص" else "إخفاء النص للاختبار",
                    )
                  }
                  IconButton(
                    onClick = { onDeleteItem(item) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف")
                  }
                }
                Spacer(Modifier.height(6.dp))
                if (hidden) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      "النص مخفي — حاول تسميعه الآن ثم اضغط على أيقونة العين للمراجعة!",
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                } else {
                  Text(item.contentText, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    "المقاطع المتقنة: ${item.completedSegments}/${item.totalSegments}",
                    style = MaterialTheme.typography.labelSmall,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = {
                        val nextSeg = (item.completedSegments + 1).coerceAtMost(item.totalSegments)
                        onUpdateItem(
                          item.copy(
                            completedSegments = nextSeg,
                            reviewCount = item.reviewCount + 1,
                            isMastered = nextSeg >= item.totalSegments,
                          )
                        )
                      },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(if (item.isMastered) "مراجعة +" else "أتقنت مقطع")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * تدبر وفهم — Deep reflection and study takeaway notes stored locally in Room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReflectionNotesScreen(
  uiState: StudyUiState,
  onBack: () -> Unit,
  onAddNote: (subjectId: Long?, title: String, body: String, keyTakeaway: String) -> Unit,
  onDeleteNote: (ReflectionNoteEntity) -> Unit,
) {
  BackHandler(onBack = onBack)
  var showAddDialog by remember { mutableStateOf(false) }

  if (showAddDialog) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text("ملاحظة تدبر وفهم جديدة") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("العنوان") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("ref_title_input"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("ما الذي فهمته أو لاحظته؟") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("ref_body_input"),
          )
          OutlinedTextField(
            value = takeaway,
            onValueChange = { takeaway = it },
            label = { Text("الخلاصة الأهم (اختياري)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isNotBlank() && body.isNotBlank()) {
              onAddNote(null, title, body, takeaway)
              showAddDialog = false
            }
          },
          modifier = Modifier.testTag("ref_save_button"),
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.reflection_notes_title), fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      floatingActionButton = {
        FloatingActionButton(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("ref_add_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "إضافة ملاحظة")
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            DorryTipCard(
              title = "الفهم العميق يبقى أطول",
              message = "اكتب الأفكار والملاحظات بكلماتك الخاصة، ويمكنك حفظ ردود دُرّي AI هنا مباشرة بضغطة واحدة.",
              expression = DorryExpression.TEACHING,
            )
          }

          if (uiState.reflectionNotes.isEmpty()) {
            item {
              GlowingGlassCard {
                Text("دفتر التدبر والفهم فارغ حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                  "سجّل أول فكرة أو خلاصة مهمة من مذاكرتك اليوم.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            items(uiState.reflectionNotes, key = { it.id }) { note ->
              GlowingGlassCard(accentColor = CosmicGold) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
                    Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                  }
                  IconButton(onClick = { onDeleteNote(note) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف")
                  }
                }
                Spacer(Modifier.height(6.dp))
                Text(note.body, style = MaterialTheme.typography.bodySmall)
                if (note.keyTakeaway.isNotBlank()) {
                  Spacer(Modifier.height(8.dp))
                  Surface(shape = RoundedCornerShape(10.dp), color = CosmicGold.copy(alpha = 0.14f)) {
                    Text(
                      "الخلاصة: ${note.keyTakeaway}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = CosmicGold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * بنك الأسئلة — Real personal question bank aggregated from the student's flashcards and mistake log.
 * Zero mock or hardcoded questions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(
  uiState: StudyUiState,
  onBack: () -> Unit,
  onOpenFlashcards: () -> Unit,
  onOpenErrorLog: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var selectedSubjectFilter by remember { mutableStateOf<Long?>(null) }
  var filterType by remember { mutableIntStateOf(0) } // 0 = all, 1 = cards, 2 = mistakes

  data class BankEntry(
    val id: String,
    val subjectId: Long,
    val question: String,
    val answer: String,
    val badge: String,
    val isMistake: Boolean,
  )

  val subjectNames = remember(uiState.subjects) { uiState.subjects.associate { it.subject.id to it.subject.name } }
  val allEntries =
    remember(uiState.allFlashcards, uiState.allErrorNotes) {
      buildList {
        uiState.allFlashcards.forEach {
          add(BankEntry("c_${it.id}", it.subjectId, it.question, it.answer, "بطاقة مراجعة", false))
        }
        uiState.allErrorNotes.forEach {
          add(BankEntry("e_${it.id}", it.subjectId, it.question, it.correctAnswer, "سؤال من الأخطاء", true))
        }
      }
    }
  val filtered =
    remember(allEntries, selectedSubjectFilter, filterType) {
      allEntries.filter { entry ->
        (selectedSubjectFilter == null || entry.subjectId == selectedSubjectFilter) &&
          when (filterType) {
            1 -> !entry.isMistake
            2 -> entry.isMistake
            else -> true
          }
      }
    }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("${stringResource(R.string.question_bank_title)} (${filtered.size})", fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            DorryTipCard(
              title = "بنك أسئلتك الحقيقي",
              message = "يجمع تلقائياً كل أسئلتك من البطاقات ودفتر الأخطاء في مكان واحد للمراجعة السريعة.",
              expression = DorryExpression.HAPPY,
            )
          }

          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(selected = filterType == 0, onClick = { filterType = 0 }, label = { Text("الكل (${allEntries.size})") })
              FilterChip(selected = filterType == 1, onClick = { filterType = 1 }, label = { Text("البطاقات") })
              FilterChip(selected = filterType == 2, onClick = { filterType = 2 }, label = { Text("الأخطاء") })
            }
          }

          if (uiState.subjects.isNotEmpty()) {
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                  selected = selectedSubjectFilter == null,
                  onClick = { selectedSubjectFilter = null },
                  label = { Text("كل المواد") },
                )
                uiState.subjects.take(4).forEach { grp ->
                  FilterChip(
                    selected = selectedSubjectFilter == grp.subject.id,
                    onClick = { selectedSubjectFilter = grp.subject.id },
                    label = { Text(grp.subject.name) },
                  )
                }
              }
            }
          }

          if (filtered.isEmpty()) {
            item {
              GlowingGlassCard {
                Text("لا توجد أسئلة مطابقة الآن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                  "أضف بطاقات مراجعة أو سجّل أخطاء الامتحانات لتكوين بنك أسئلتك الخاص.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = onOpenFlashcards) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("البطاقات")
                  }
                  OutlinedButton(onClick = onOpenErrorLog) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("دفتر الأخطاء")
                  }
                }
              }
            }
          } else {
            items(filtered, key = { it.id }) { entry ->
              var showAnswer by remember(entry.id) { mutableStateOf(false) }
              GlowingGlassCard(
                accentColor = if (entry.isMistake) CosmicGold else CosmicCyan,
                onClick = { showAnswer = !showAnswer },
              ) {
                Text(
                  "${entry.badge} • ${subjectNames[entry.subjectId] ?: "مادة"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (entry.isMistake) CosmicGold else CosmicCyan,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(entry.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (showAnswer) {
                  Text("الإجابة: ${entry.answer}", style = MaterialTheme.typography.bodySmall, color = CosmicEmerald)
                } else {
                  Text(
                    "اضغط لإظهار الإجابة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
