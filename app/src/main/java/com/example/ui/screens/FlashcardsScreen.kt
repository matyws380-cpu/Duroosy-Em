package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlashcardEntity
import com.example.data.SpacedReviewRating
import com.example.data.SubjectWithLessons
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.FlashcardFormDialog
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.BacklogAmber
import com.example.ui.theme.BacklogAmberBg
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.LocalDuroosyUiConfig
import com.example.ui.theme.UrgentCoral

private enum class FlashcardFilter(val labelAr: String) {
  DUE_NOW("مستحقة الآن"),
  NEEDS_PRACTICE("تحتاج مراجعة"),
  ALL("الكل"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
  subjectGroup: SubjectWithLessons?,
  allSubjects: List<SubjectWithLessons> = emptyList(),
  allFlashcards: List<FlashcardEntity> = emptyList(),
  onBack: () -> Unit,
  onAddFlashcard: (subjectId: Long, question: String, answer: String) -> Unit,
  onUpdateFlashcard: (FlashcardEntity) -> Unit,
  onReviewSm2: (FlashcardEntity, SpacedReviewRating) -> Unit,
  onDeleteFlashcard: (FlashcardEntity) -> Unit,
) {
  BackHandler(onBack = onBack)

  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  val subjectColor =
    subjectGroup?.let { subjectColorForIndex(it.subject.colorIndex) } ?: CosmicVioletPrimary
  var selectedSubjectFilter by remember(subjectGroup) { mutableStateOf(subjectGroup?.subject?.id) }
  var activeFilter by remember { mutableStateOf(FlashcardFilter.DUE_NOW) }
  var isFlipped by remember { mutableStateOf(false) }
  var showAddDialog by remember { mutableStateOf(false) }
  var editingCard by remember { mutableStateOf<FlashcardEntity?>(null) }
  var cardToDelete by remember { mutableStateOf<FlashcardEntity?>(null) }
  var chosenAddSubjectId by remember(subjectGroup, allSubjects) {
    mutableStateOf(subjectGroup?.subject?.id ?: allSubjects.firstOrNull()?.subject?.id ?: 0L)
  }

  val baseCards =
    remember(subjectGroup, allFlashcards, selectedSubjectFilter) {
      when {
        subjectGroup != null -> subjectGroup.flashcards
        selectedSubjectFilter != null -> allFlashcards.filter { it.subjectId == selectedSubjectFilter }
        else -> allFlashcards
      }
    }

  val cards =
    remember(baseCards, activeFilter) {
      when (activeFilter) {
        FlashcardFilter.DUE_NOW -> baseCards.filter { it.isDueNow() }.ifEmpty { baseCards }
        FlashcardFilter.NEEDS_PRACTICE -> baseCards.filter { it.needsPractice }
        FlashcardFilter.ALL -> baseCards
      }
    }

  // Stable session queue prevents live filter mutation from skipping adjacent cards after rating
  var sessionQueueIds by remember(activeFilter, selectedSubjectFilter, subjectGroup?.subject?.id) {
    mutableStateOf(cards.map { it.id })
  }
  var sessionIndex by remember(activeFilter, selectedSubjectFilter, subjectGroup?.subject?.id) {
    mutableIntStateOf(0)
  }

  LaunchedEffect(cards.map { it.id }) {
    val availableIds = cards.map { it.id }.toSet()
    val retained = sessionQueueIds.filter { it in availableIds }
    val appended = cards.map { it.id }.filter { it !in retained }
    sessionQueueIds =
      if (sessionQueueIds.isEmpty()) cards.map { it.id } else retained + appended
    if (sessionIndex > sessionQueueIds.size) {
      sessionIndex = sessionQueueIds.size
    }
  }

  val cardById = remember(baseCards) { baseCards.associateBy { it.id } }
  val isSessionCompleted = sessionQueueIds.isNotEmpty() && sessionIndex >= sessionQueueIds.size
  val activeCard =
    if (!isSessionCompleted) {
      sessionQueueIds.getOrNull(sessionIndex)?.let { cardById[it] } ?: cards.firstOrNull()
    } else null

  val masteredCount = baseCards.count { it.repetitions >= 3 && !it.needsPractice }
  val reviewCount = baseCards.count { it.needsPractice || (it.repetitions in 1..2) }
  val newCount = baseCards.count { it.repetitions == 0 }

  if (showAddDialog || editingCard != null) {
    FlashcardFormDialog(
      initialCard = editingCard,
      subjects = if (subjectGroup == null && editingCard == null) allSubjects.map { it.subject } else emptyList(),
      selectedSubjectId = chosenAddSubjectId,
      onSelectSubject = { chosenAddSubjectId = it },
      onDismiss = {
        showAddDialog = false
        editingCard = null
      },
      onConfirm = { q, a ->
        val current = editingCard
        if (current == null) {
          val sid = subjectGroup?.subject?.id ?: chosenAddSubjectId
          if (sid > 0L) onAddFlashcard(sid, q, a)
        } else {
          onUpdateFlashcard(current.copy(question = q, answer = a))
        }
        showAddDialog = false
        editingCard = null
      },
    )
  }

  val pendingDelete = cardToDelete
  if (pendingDelete != null) {
    DuroosyConfirmDialog(
      title = "حذف البطاقة؟",
      message = "هل تريد حذف بطاقة \"${pendingDelete.question}\"؟",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      confirmTestTag = "confirm_delete_flashcard_button",
      onConfirm = {
        onDeleteFlashcard(pendingDelete)
        cardToDelete = null
      },
      onDismiss = { cardToDelete = null },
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
                if (subjectGroup != null) "المراجعة المتباعدة • ${subjectGroup.subject.name}"
                else "نظام المراجعة المتباعدة الذكي",
              fontWeight = FontWeight.ExtraBold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("flashcards_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      floatingActionButton = {
        if (subjectGroup != null || allSubjects.isNotEmpty()) {
          FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = subjectColor,
            contentColor = Color.White,
            modifier = Modifier.testTag("add_flashcard_fab"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة بطاقة مراجعة")
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Sm2StatMiniCard("متقن", "$masteredCount", DoneEmerald, Modifier.weight(1f))
              Sm2StatMiniCard("قيد المراجعة", "$reviewCount", CosmicGold, Modifier.weight(1f))
              Sm2StatMiniCard("جديد", "$newCount", CosmicCyan, Modifier.weight(1f))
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
                  onClick = {
                    selectedSubjectFilter = null
                    sessionIndex = 0
                    isFlipped = false
                  },
                  label = { Text("كل المواد") },
                )
                allSubjects.forEach { group ->
                  FilterChip(
                    selected = selectedSubjectFilter == group.subject.id,
                    onClick = {
                      selectedSubjectFilter = group.subject.id
                      chosenAddSubjectId = group.subject.id
                      sessionIndex = 0
                      isFlipped = false
                    },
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
              FlashcardFilter.entries.forEach { filter ->
                val count =
                  when (filter) {
                    FlashcardFilter.DUE_NOW -> baseCards.count { it.isDueNow() }
                    FlashcardFilter.NEEDS_PRACTICE -> baseCards.count { it.needsPractice }
                    FlashcardFilter.ALL -> baseCards.size
                  }
                FilterChip(
                  selected = activeFilter == filter,
                  onClick = {
                    activeFilter = filter
                    sessionIndex = 0
                    isFlipped = false
                  },
                  label = { Text("${filter.labelAr} ($count)") },
                )
              }
            }
          }

          if (cards.isEmpty()) {
            item {
              DuroosyEmptyState(
                icon = Icons.Filled.Psychology,
                title = "أضف أول بطاقة للمراجعة المتباعدة",
                subtitle = "تستخدم خوارزمية SM-2 ذكية لجدولة القوانين والتعريفات حسب مدى تذكرك لها.",
                actionLabel = if (subjectGroup != null || allSubjects.isNotEmpty()) "إضافة بطاقة" else null,
                onAction =
                  if (subjectGroup != null || allSubjects.isNotEmpty()) {
                    { showAddDialog = true }
                  } else null,
              )
            }
          } else {
            if (isSessionCompleted) {
              item {
                GlowingGlassCard(accentColor = DoneEmerald, contentPadding = PaddingValues(22.dp)) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(Icons.Filled.Celebration, contentDescription = null, tint = DoneEmerald, modifier = Modifier.size(44.dp))
                    Text("أحسنت! أنهيت مراجعة هذه الدورة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                      text = "تمت جدولة جميع بطاقات الدورة تلقائياً وفق أدائك.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center,
                    )
                    Button(
                      onClick = {
                        sessionQueueIds = cards.map { it.id }
                        sessionIndex = 0
                        isFlipped = false
                      },
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier.testTag("flashcard_restart_session"),
                    ) {
                      Text("بدء دورة جديدة")
                    }
                  }
                }
              }
            } else if (activeCard != null) {
              item {
                val rotation by
                  animateFloatAsState(
                    targetValue = if (isFlipped) 180f else 0f,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 340),
                    label = "flashcard_flip",
                  )
                val showBack = rotation > 90f

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    val totalSession = sessionQueueIds.size.coerceAtLeast(1)
                    Text(
                      text = "البطاقة ${(sessionIndex + 1).coerceAtMost(totalSession)} من $totalSession • تكرارات: ${activeCard.repetitions}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                      color = if (activeCard.needsPractice) BacklogAmberBg else DoneEmeraldBg,
                      shape = RoundedCornerShape(50),
                    ) {
                      Text(
                        text = if (activeCard.isDueNow()) "مستحقة للمراجعة" else "فترة ${activeCard.intervalDays} يوم",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeCard.needsPractice) BacklogAmber else DoneEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }

                  GlowingGlassCard(
                    accentColor = subjectColor,
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(216.dp)
                        .graphicsLayer {
                          rotationY = rotation
                          cameraDistance = 12f * density
                        }
                        .clickable { isFlipped = !isFlipped }
                        .testTag("flashcard_flip_area"),
                    contentPadding = PaddingValues(20.dp),
                  ) {
                    Box(
                      modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = if (showBack) 180f else 0f },
                      contentAlignment = Alignment.Center,
                    ) {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Text(
                          text = if (showBack) "الإجابة" else "السؤال / القانون",
                          style = MaterialTheme.typography.labelMedium,
                          color = subjectColor,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = if (showBack) activeCard.answer else activeCard.question,
                          style = MaterialTheme.typography.headlineSmall,
                          textAlign = TextAlign.Center,
                        )
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(Icons.Filled.Flip, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                          Text("اضغط لقلب البطاقة وتقييم التذكر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                      }
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Sm2RatingButton("صعب", UrgentCoral, Modifier.weight(1f).testTag("flashcard_retry_button")) {
                      onReviewSm2(activeCard, SpacedReviewRating.HARD)
                      isFlipped = false
                      sessionIndex++
                    }
                    Sm2RatingButton("تثبيت", CosmicGold, Modifier.weight(1f).testTag("flashcard_again_button")) {
                      onReviewSm2(activeCard, SpacedReviewRating.AGAIN)
                      isFlipped = false
                      sessionIndex++
                    }
                    Sm2RatingButton("جيد", CosmicCyan, Modifier.weight(1f).testTag("flashcard_good_button")) {
                      onReviewSm2(activeCard, SpacedReviewRating.GOOD)
                      isFlipped = false
                      sessionIndex++
                    }
                    Sm2RatingButton("متقن", DoneEmerald, Modifier.weight(1f).testTag("flashcard_got_it_button")) {
                      onReviewSm2(activeCard, SpacedReviewRating.EASY)
                      isFlipped = false
                      sessionIndex++
                    }
                  }
                }
              }
            }

            item {
              Text(
                text = "كل البطاقات (${cards.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp),
              )
            }

            items(cards, key = { it.id }) { card ->
              GlowingGlassCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = card.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      text = card.answer,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row {
                    IconButton(onClick = { editingCard = card }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                      onClick = { cardToDelete = card },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_flashcard_${card.id}"),
                    ) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }

          item { Spacer(Modifier.height(76.dp)) }
        }
      }
    }
  }
}

@Composable
private fun Sm2StatMiniCard(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  GlowingGlassCard(accentColor = color, modifier = modifier, contentPadding = PaddingValues(10.dp)) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun Sm2RatingButton(
  label: String,
  color: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Button(
    onClick = onClick,
    colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.2f), contentColor = color),
    border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
    shape = RoundedCornerShape(14.dp),
    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
    modifier = modifier.height(48.dp),
  ) {
    Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, maxLines = 1)
  }
}
