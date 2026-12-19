package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.PageAiExplanationState
import com.example.ui.components.AiPrivacyNoticeBanner
import com.example.ui.components.AnimatedAiStudioLoader
import com.example.ui.components.DuroosyErrorState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicVioletPrimary

@Composable
fun PdfReaderAiPanel(
  pageNumber1Based: Int,
  pageAiState: PageAiExplanationState,
  onAskPage: (customQuestion: String?) -> Unit,
  onClosePanel: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var followUpInput by remember(pageNumber1Based) { mutableStateOf("") }

  Column(
    modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CosmicVioletPrimary)
        Text(
          text = "مساعد الصفحة ($pageNumber1Based)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      if (onClosePanel != null) {
        IconButton(onClick = onClosePanel, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Close, contentDescription = "إغلاق")
        }
      }
    }

    AiPrivacyNoticeBanner(
      text = "تُرسل صورة هذه الصفحة وسؤالك فقط للمعلم الذكي لتقديم الشرح الفوري."
    )

    when (pageAiState) {
      PageAiExplanationState.Idle -> {
        GlowingGlassCard(accentColor = CosmicVioletPrimary) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "اسأل عن صفحة $pageNumber1Based مباشرة",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "اضغط شرح الصفحة أو اكتب سؤالاً محدداً حول مسألة أو فقرة فيها.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = { onAskPage(null) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("pdf_panel_explain_btn"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("اشرح هذه الصفحة بالكامل")
            }
          }
        }
      }

      is PageAiExplanationState.Loading -> {
        GlowingGlassCard(accentColor = CosmicCyan) {
          AnimatedAiStudioLoader(
            statusText = "جاري قراءة صفحة ${pageAiState.pageNumber} وإعداد الشرح...",
            accentColor = CosmicCyan,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      is PageAiExplanationState.Streaming -> {
        GlowingGlassCard(accentColor = CosmicCyan) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CosmicCyan)
            Text(
              text = "شرح صفحة ${pageAiState.pageNumber}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = CosmicCyan,
            )
            Text(text = pageAiState.text, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      is PageAiExplanationState.Success -> {
        GlowingGlassCard(accentColor = CosmicVioletPrimary) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(8.dp), color = CosmicVioletPrimary.copy(alpha = 0.16f)) {
              Text(
                text = "شرح صفحة ${pageAiState.pageNumber} ✓",
                style = MaterialTheme.typography.labelMedium,
                color = CosmicVioletPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Text(text = pageAiState.text, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      is PageAiExplanationState.Error -> {
        DuroosyErrorState(
          title = "تعذر شرح الصفحة ${pageAiState.pageNumber}",
          message = pageAiState.message,
          onRetry = { onAskPage(null) },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = followUpInput,
        onValueChange = { followUpInput = it },
        placeholder = { Text("اسأل عن سطر أو معادلة في صفحة $pageNumber1Based...") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("pdf_page_question_input"),
      )
      IconButton(
        onClick = {
          val q = followUpInput.trim()
          if (q.isNotEmpty()) {
            followUpInput = ""
            onAskPage(q)
          }
        },
        enabled = followUpInput.isNotBlank() && pageAiState !is PageAiExplanationState.Loading,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_page_question_send"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = CosmicCyan)
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
fun PdfJumpToPageDialog(
  totalPages: Int,
  currentPage1Based: Int,
  onJump: (page1Based: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var input by remember(currentPage1Based) { mutableStateOf(currentPage1Based.toString()) }
  val parsed = input.trim().toIntOrNull()
  val isValid = parsed != null && parsed in 1..totalPages

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("الانتقال السريع إلى صفحة", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("أدخل رقم الصفحة (من 1 إلى $totalPages):", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
          value = input,
          onValueChange = { raw -> input = raw.filter { it.isDigit() } },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          isError = input.isNotBlank() && !isValid,
          modifier = Modifier.fillMaxWidth().testTag("pdf_jump_page_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { parsed?.let(onJump) },
        enabled = isValid,
        modifier = Modifier.testTag("pdf_jump_confirm"),
      ) {
        Text("انتقال")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
fun PdfPageNoteDialog(
  page1Based: Int,
  initialNote: String,
  onSaveNote: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var noteText by remember(page1Based, initialNote) { mutableStateOf(initialNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ملحوظة صفحة $page1Based", fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it },
        label = { Text("اكتب ملخصاً أو تذكيراً لهذه الصفحة") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("pdf_page_note_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onSaveNote(noteText.trim()) },
        modifier = Modifier.testTag("pdf_page_note_save"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
