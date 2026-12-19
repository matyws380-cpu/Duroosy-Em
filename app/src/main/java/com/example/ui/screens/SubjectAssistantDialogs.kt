package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.GeneratedQuizQuestion
import com.example.ai.QuizDifficultyAr
import com.example.data.PdfToolsHelper
import com.example.data.SubjectFileEntity
import com.example.ui.components.CompletionRing
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.DoneEmeraldBg
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg
import kotlin.math.min

@Composable
fun PdfRangeTrimmerDialog(
  uri: Uri,
  inspection: PdfToolsHelper.PdfInspection,
  onDismiss: () -> Unit,
  onConfirmTrim: (title: String, startPage1Based: Int, endPage1Based: Int) -> Unit,
) {
  val context = LocalContext.current
  val maxPages = inspection.pageCount.coerceAtLeast(1)
  var title by remember(inspection) { mutableStateOf(inspection.displayName) }
  var startPage by remember(inspection) { mutableIntStateOf(1) }
  var endPage by remember(inspection) {
    mutableIntStateOf(min(maxPages, PdfToolsHelper.MAX_PDF_PAGES_PER_PART))
  }

  var startThumb by remember { mutableStateOf<Bitmap?>(null) }
  var endThumb by remember { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(uri, startPage) {
    startThumb = PdfToolsHelper.renderPdfPageThumbnail(context, uri, startPage - 1, 260)
  }
  LaunchedEffect(uri, endPage) {
    endThumb = PdfToolsHelper.renderPdfPageThumbnail(context, uri, endPage - 1, 260)
  }

  val selectedCount = (endPage - startPage + 1).coerceAtLeast(1)
  val tooMany = selectedCount > PdfToolsHelper.MAX_PDF_PAGES_PER_PART

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("قص / استيراد ملزمة PDF") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "إجمالي صفحات الملف: $maxPages صفحة",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "الحد الأقصى للجزء الواحد: ${PdfToolsHelper.MAX_PDF_PAGES_PER_PART} صفحة (لتشغيل التحليل بدقة وسرعة).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("اسم الجزء / الباب") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pdf_trim_title_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PageStepperBox(
            label = "من صفحة",
            value = startPage,
            preview = startThumb,
            onDecrement = { if (startPage > 1) startPage-- },
            onIncrement = {
              if (startPage < endPage) {
                startPage++
              } else if (startPage < maxPages) {
                startPage++
                endPage = min(maxPages, startPage + PdfToolsHelper.MAX_PDF_PAGES_PER_PART - 1).coerceAtLeast(startPage)
              }
            },
            modifier = Modifier.weight(1f),
          )
          PageStepperBox(
            label = "إلى صفحة",
            value = endPage,
            preview = endThumb,
            onDecrement = { if (endPage > startPage) endPage-- },
            onIncrement = {
              if (endPage < maxPages && (endPage - startPage + 1) < PdfToolsHelper.MAX_PDF_PAGES_PER_PART) {
                endPage++
              }
            },
            modifier = Modifier.weight(1f),
          )
        }

        if (maxPages > PdfToolsHelper.MAX_PDF_PAGES_PER_PART) {
          Text(
            text = "اختيار سريع (50 صفحة):",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            var partStart = 1
            var partIndex = 1
            while (partStart <= maxPages && partIndex <= 8) {
              val partEnd = min(maxPages, partStart + PdfToolsHelper.MAX_PDF_PAGES_PER_PART - 1)
              val s = partStart
              val e = partEnd
              FilterChip(
                selected = startPage == s && endPage == e,
                onClick = {
                  startPage = s
                  endPage = e
                },
                label = { Text("جزء $partIndex ($s-$e)") },
              )
              partStart += PdfToolsHelper.MAX_PDF_PAGES_PER_PART
              partIndex++
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (tooMany) UrgentCoralBg else DoneEmeraldBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              if (tooMany) "اخترت $selectedCount صفحة — الحد الأقصى 50 صفحة في الجزء."
              else "سيتم حفظ $selectedCount صفحة (من ص $startPage إلى ص $endPage).",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (tooMany) UrgentCoral else DoneEmerald,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmTrim(title, startPage, endPage) },
        enabled = !tooMany && selectedCount in 1..PdfToolsHelper.MAX_PDF_PAGES_PER_PART,
        modifier = Modifier.testTag("confirm_pdf_trim_button"),
      ) {
        Text("حفظ الجزء")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun PageStepperBox(
  label: String,
  value: Int,
  preview: Bitmap?,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center,
      ) {
        if (preview != null) {
          Image(
            bitmap = preview.asImageBitmap(),
            contentDescription = "$label $value",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().padding(4.dp),
          )
        } else {
          Text("ص $value", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(onClick = onDecrement, modifier = Modifier.size(34.dp)) {
          Icon(Icons.Filled.Remove, contentDescription = "أقل", modifier = Modifier.size(18.dp))
        }
        Text(
          text = "$value",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = onIncrement, modifier = Modifier.size(34.dp)) {
          Icon(Icons.Filled.Add, contentDescription = "أكثر", modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
fun ImagesToPdfBuilderDialog(
  initialUris: List<Uri>,
  onDismiss: () -> Unit,
  onConfirmBuild: (uris: List<Uri>, title: String) -> Unit,
) {
  val selectedUris = remember(initialUris) { mutableStateListOf<Uri>().apply { addAll(initialUris.take(PdfToolsHelper.MAX_IMAGES_PER_PDF)) } }
  var title by remember { mutableStateOf("ملخص صور (${initialUris.size} صفحات)") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تحويل الصور إلى PDF") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "تم اختيار ${selectedUris.size} من ${PdfToolsHelper.MAX_IMAGES_PER_PDF} صور بحد أقصى. يمكنك إزالة أي صورة قبل التحويل.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("اسم ملف PDF الناتج") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("images_pdf_title_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          selectedUris.forEachIndexed { idx, uri ->
            Box(
              modifier =
                Modifier.size(width = 88.dp, height = 114.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
            ) {
              AsyncImage(
                model = uri,
                contentDescription = "صورة ${idx + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
              )
              Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
              ) {
                Text(
                  text = "${idx + 1}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error,
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clickable { selectedUris.removeAt(idx) },
              ) {
                Icon(
                  Icons.Filled.Close,
                  contentDescription = "إزالة الصورة",
                  tint = Color.White,
                  modifier = Modifier.padding(4.dp),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmBuild(selectedUris.toList(), title) },
        enabled = selectedUris.isNotEmpty(),
        modifier = Modifier.testTag("confirm_images_to_pdf_button"),
      ) {
        Text("تحويل وحفظ (${selectedUris.size})")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
fun QuizSetupDialog(
  file: SubjectFileEntity,
  onDismiss: () -> Unit,
  onStartQuiz: (questionCount: Int, difficulty: QuizDifficultyAr) -> Unit,
) {
  var count by remember { mutableIntStateOf(5) }
  var difficulty by remember { mutableStateOf(QuizDifficultyAr.MEDIUM) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إعداد امتحان تفاعلي") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "الملزمة: ${file.title}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text("عدد الأسئلة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(5, 8, 10).forEach { opt ->
            FilterChip(
              selected = count == opt,
              onClick = { count = opt },
              label = { Text("$opt أسئلة") },
            )
          }
        }
        Text("مستوى الصعوبة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          QuizDifficultyAr.entries.forEach { diff ->
            FilterChip(
              selected = difficulty == diff,
              onClick = { difficulty = diff },
              label = { Text(diff.labelAr) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onStartQuiz(count, difficulty) },
        modifier = Modifier.testTag("start_ai_quiz_button"),
      ) {
        Text("ابدأ الامتحان")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
fun InteractiveQuizCard(
  fileTitle: String,
  difficulty: QuizDifficultyAr,
  questions: List<GeneratedQuizQuestion>,
  accentColor: Color,
  onSaveMistakes: (List<Triple<GeneratedQuizQuestion, String, String>>) -> Unit,
  onCloseQuiz: () -> Unit,
) {
  var currentIndex by remember(questions) { mutableIntStateOf(0) }
  val selectedAnswers = remember(questions) { mutableStateListOf<Int?>().apply { repeat(questions.size) { add(null) } } }
  var finished by remember(questions) { mutableStateOf(false) }
  var mistakesSaved by remember(questions) { mutableStateOf(false) }

  if (finished) {
    val correctCount =
      questions.indices.count { i -> selectedAnswers.getOrNull(i) == questions[i].correctIndex }
    val mistakes =
      questions.indices.mapNotNull { i ->
        val chosen = selectedAnswers.getOrNull(i)
        val q = questions[i]
        if (chosen != q.correctIndex) {
          val wrongText = chosen?.let { q.options.getOrNull(it) }.orEmpty().ifBlank { "لم يتم الاختيار" }
          val rightText = q.options.getOrNull(q.correctIndex).orEmpty()
          Triple(q, wrongText, rightText)
        } else null
      }
    val fraction = if (questions.isEmpty()) 0f else correctCount.toFloat() / questions.size.toFloat()

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        CompletionRing(
          progress = fraction,
          ringSize = 96.dp,
          strokeWidth = 9.dp,
          activeColor = if (fraction >= 0.6f) DoneEmerald else UrgentCoral,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = "$correctCount/${questions.size}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        Text(
          text =
            when {
              fraction >= 0.85f -> "ممتاز جداً! مستوى هايل في $fileTitle"
              fraction >= 0.6f -> "جيد جداً! راجع الأخطاء البسيطة لتقفل الدرجة"
              else -> "محتاج تراجع الملزمة دي تاني وتحفظ أخطاءك"
            },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )

        if (mistakes.isNotEmpty()) {
          Button(
            onClick = {
              onSaveMistakes(mistakes)
              mistakesSaved = true
            },
            enabled = !mistakesSaved,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_mistakes_button"),
          ) {
            Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              if (mistakesSaved) "تم حفظ ${mistakes.size} أخطاء في دفتر أخطائك ✓"
              else "احفظ الأخطاء (${mistakes.size}) في دفتر أخطائي",
            )
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            mistakes.forEach { (q, wrong, right) ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = UrgentCoralBg.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(q.question, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text("إجابتك: $wrong", style = MaterialTheme.typography.bodySmall, color = UrgentCoral)
                  Text("الصحيح: $right", style = MaterialTheme.typography.bodySmall, color = DoneEmerald, fontWeight = FontWeight.Bold)
                  if (q.explanation.isNotBlank()) {
                    Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }
          }
        }

        OutlinedButton(
          onClick = onCloseQuiz,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("العودة للملازم")
        }
      }
    }
    return
  }

  val q = questions[currentIndex]
  val chosenIdx = selectedAnswers.getOrNull(currentIndex)
  val isAnswered = chosenIdx != null

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "سؤال ${currentIndex + 1} من ${questions.size}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = accentColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = difficulty.labelAr,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
        color = accentColor,
      )

      AnimatedContent(
        targetState = currentIndex,
        transitionSpec = {
          (fadeIn(tween(240)) + slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 })
            .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(180)) { -it / 8 })
        },
        label = "quiz_question_anim",
      ) { idx ->
        val currentQ = questions[idx]
        val ans = selectedAnswers.getOrNull(idx)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = currentQ.question,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          currentQ.options.forEachIndexed { optIdx, optText ->
            val isSelected = ans == optIdx
            val isCorrectOpt = optIdx == currentQ.correctIndex
            val bgColor by
              animateColorAsState(
                targetValue =
                  when {
                    ans == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    isCorrectOpt -> DoneEmeraldBg
                    isSelected -> UrgentCoralBg
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                  },
                label = "opt_bg",
              )
            val borderColor =
              when {
                ans == null -> Color.Transparent
                isCorrectOpt -> DoneEmerald
                isSelected -> UrgentCoral
                else -> Color.Transparent
              }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = bgColor,
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                  .clickable(enabled = ans == null) { selectedAnswers[idx] = optIdx },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = optText,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (isSelected || (ans != null && isCorrectOpt)) FontWeight.Bold else FontWeight.Normal,
                  modifier = Modifier.weight(1f),
                )
                if (ans != null && isCorrectOpt) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = "صحيح", tint = DoneEmerald, modifier = Modifier.size(20.dp))
                }
              }
            }
          }

          if (ans != null && currentQ.explanation.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "التوضيح: ${currentQ.explanation}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(onClick = onCloseQuiz) { Text("إنهاء") }
        Button(
          onClick = {
            if (currentIndex < questions.lastIndex) currentIndex++ else finished = true
          },
          enabled = isAnswered,
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(if (currentIndex < questions.lastIndex) "السؤال التالي" else "عرض النتيجة")
        }
      }
    }
  }
}
