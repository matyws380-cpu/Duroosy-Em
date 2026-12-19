package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.ChromeReaderMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ExtractedStudyPack
import com.example.ai.GeneratedQuizQuestion
import com.example.data.PdfToolsHelper
import com.example.data.SubjectFileEntity
import com.example.ui.AiAssistantUiState
import com.example.ui.components.AnimatedAiStudioLoader
import com.example.ui.components.DuroosyErrorState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.DoneEmerald

@Composable
fun AiStatePanelCard(
  state: AiAssistantUiState,
  allFiles: List<SubjectFileEntity>,
  activeSubjectId: Long?,
  activeSubjectName: String,
  accentColor: Color,
  onExplainFile: (subjectName: String, file: SubjectFileEntity, customQuestion: String?) -> Unit,
  onSaveExtractedPack: (subjectId: Long, fileTitle: String, pack: ExtractedStudyPack) -> Unit,
  onSaveQuizMistakes: (subjectId: Long, sourceTitle: String, mistakes: List<Triple<GeneratedQuizQuestion, String, String>>) -> Unit,
  onResetAiState: () -> Unit,
) {
  var customQuestionInput by remember(state) { mutableStateOf("") }

  when (state) {
    is AiAssistantUiState.Loading -> {
      GlowingGlassCard {
        AnimatedAiStudioLoader(
          statusText = state.statusText,
          accentColor = accentColor,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    is AiAssistantUiState.StreamingSummary,
    is AiAssistantUiState.SummaryReady -> {
      val fileId =
        if (state is AiAssistantUiState.StreamingSummary) state.fileId
        else (state as AiAssistantUiState.SummaryReady).fileId
      val fileTitle =
        if (state is AiAssistantUiState.StreamingSummary) state.fileTitle
        else (state as AiAssistantUiState.SummaryReady).fileTitle
      val text =
        if (state is AiAssistantUiState.StreamingSummary) state.text
        else (state as AiAssistantUiState.SummaryReady).text
      val isStreaming = state is AiAssistantUiState.StreamingSummary
      val targetFile = allFiles.firstOrNull { it.id == fileId }

      GlowingGlassCard(accentColor = accentColor) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accentColor)
              Text(
                text = if (isStreaming) "جاري الشرح: $fileTitle" else "شرح وملخص: $fileTitle",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            TextButton(onClick = onResetAiState) { Text("إغلاق") }
          }

          if (isStreaming) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = accentColor)
          }

          Text(text = text, style = MaterialTheme.typography.bodyMedium)

          if (!isStreaming && targetFile != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = customQuestionInput,
                onValueChange = { customQuestionInput = it },
                placeholder = { Text("اسأل سؤالاً عن هذه الملزمة...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  val q = customQuestionInput.trim()
                  if (q.isNotEmpty()) {
                    customQuestionInput = ""
                    onExplainFile(activeSubjectName, targetFile, q)
                  }
                },
                enabled = customQuestionInput.isNotBlank(),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال السؤال", tint = accentColor)
              }
            }
          }
        }
      }
    }

    is AiAssistantUiState.QuizReady -> {
      val fileOwnerSubjectId =
        allFiles.firstOrNull { it.id == state.fileId }?.subjectId ?: activeSubjectId ?: 0L
      InteractiveQuizCard(
        fileTitle = state.fileTitle,
        difficulty = state.difficulty,
        questions = state.questions,
        accentColor = accentColor,
        onSaveMistakes = { mistakes ->
          if (fileOwnerSubjectId > 0L) onSaveQuizMistakes(fileOwnerSubjectId, state.fileTitle, mistakes)
        },
        onCloseQuiz = onResetAiState,
      )
    }

    is AiAssistantUiState.ExtractReady -> {
      var savedPack by remember(state) { mutableStateOf(false) }
      val fileOwnerSubjectId =
        allFiles.firstOrNull { it.id == state.fileId }?.subjectId ?: activeSubjectId ?: 0L
      GlowingGlassCard(accentColor = accentColor) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "المستخرج من ${state.fileTitle}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onResetAiState) { Text("إغلاق") }
          }

          Text(
            text = "الدروس المقترحة (${state.pack.lessons.size}):",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
          state.pack.lessons.forEach { lesson ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (lesson.notes.isNotBlank()) {
                  Text(
                    lesson.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Text(
            text = "بطاقات المراجعة (${state.pack.flashcards.size}):",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor,
          )
          state.pack.flashcards.take(4).forEach { card ->
            Text("• س: ${card.question}\n  ج: ${card.answer}", style = MaterialTheme.typography.bodySmall)
          }

          Button(
            onClick = {
              if (fileOwnerSubjectId > 0L) {
                onSaveExtractedPack(fileOwnerSubjectId, state.fileTitle, state.pack)
                savedPack = true
              }
            },
            enabled = !savedPack && fileOwnerSubjectId > 0L,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_extracted_pack_button"),
          ) {
            Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (savedPack) "تمت الإضافة لجدول المادة ✓" else "أضف الدروس والبطاقات للمادة")
          }
        }
      }
    }

    is AiAssistantUiState.Error -> {
      DuroosyErrorState(
        title = "تعذر إتمام الطلب",
        message = state.message,
        dismissLabel = "حسناً",
        onDismiss = onResetAiState,
      )
    }

    AiAssistantUiState.Idle -> Unit
  }
}

@Composable
fun SubjectFileCard(
  file: SubjectFileEntity,
  accentColor: Color,
  showCachedSummary: Boolean,
  onOpenPdfReader: () -> Unit,
  onToggleCachedSummary: () -> Unit,
  onExplain: () -> Unit,
  onQuiz: () -> Unit,
  onExtract: () -> Unit,
  onFormulaSheet: () -> Unit,
  onDelete: () -> Unit,
) {
  var thumb by remember(file.filePath) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(file.filePath) {
    thumb = PdfToolsHelper.renderLocalPdfPageThumbnail(file.filePath, 0, 200)
  }

  GlowingGlassCard(
    accentColor = accentColor,
    onClick = onOpenPdfReader,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(width = 58.dp, height = 74.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          val bmp = thumb
          if (bmp != null) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = file.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = accentColor)
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = file.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${file.pageCount} صفحة • ${PdfToolsHelper.formatSizeMb(file.sizeBytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (file.lastSummary.isNotBlank()) {
            Text(
              text = "يوجد ملخص محفوظ ✓",
              style = MaterialTheme.typography.labelSmall,
              color = DoneEmerald,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        IconButton(onClick = onOpenPdfReader, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.ChromeReaderMode, contentDescription = "فتح القارئ", tint = CosmicCyan)
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_file_${file.id}"),
        ) {
          Icon(
            Icons.Filled.DeleteOutline,
            contentDescription = stringResource(R.string.action_delete),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onExplain,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = accentColor),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("ai_explain_file_${file.id}"),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("اشرح", maxLines = 1)
        }
        OutlinedButton(
          onClick = onQuiz,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("ai_quiz_file_${file.id}"),
        ) {
          Icon(Icons.Filled.Quiz, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("اختبرني", color = accentColor, maxLines = 1)
        }
        OutlinedButton(
          onClick = onExtract,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("ai_extract_file_${file.id}"),
        ) {
          Text("استخرج", color = accentColor, maxLines = 1)
        }
      }

      OutlinedButton(
        onClick = onFormulaSheet,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxWidth().testTag("ai_formulas_file_${file.id}"),
      ) {
        Icon(Icons.Filled.Functions, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("استخراج ورقة القوانين والتعريفات الذهبية", color = accentColor, fontWeight = FontWeight.Bold)
      }

      if (file.lastSummary.isNotBlank()) {
        TextButton(onClick = onToggleCachedSummary) {
          Text(if (showCachedSummary) "إخفاء الملخص المحفوظ" else "عرض آخر ملخص محفوظ")
        }
        if (showCachedSummary) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = file.lastSummary,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
    }
  }
}
