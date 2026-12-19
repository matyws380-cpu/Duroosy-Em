package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-WebView Markdown renderer tuned for Arabic/English AI tutor replies.
 * Renders headings, bullet/numbered lists, bold emphasis, inline code, and code/formula blocks.
 */
@Composable
fun MarkdownText(
  text: String,
  modifier: Modifier = Modifier,
) {
  val blocks = remember(text) { parseMarkdownBlocks(text) }
  val codeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
  val primaryColor = MaterialTheme.colorScheme.primary
  val textColor = MaterialTheme.colorScheme.onSurface

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
    blocks.forEach { block ->
      when (block) {
        is MdBlock.Heading -> {
          Text(
            text = buildInlineStyled(block.content, primaryColor),
            style =
              when (block.level) {
                1 -> MaterialTheme.typography.titleMedium
                2 -> MaterialTheme.typography.titleSmall
                else -> MaterialTheme.typography.labelLarge
              },
            fontWeight = FontWeight.ExtraBold,
            color = primaryColor,
          )
        }
        is MdBlock.Bullet -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = block.marker,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Bold,
              color = primaryColor,
            )
            Text(
              text = buildInlineStyled(block.content, primaryColor),
              style = MaterialTheme.typography.bodySmall,
              color = textColor,
              modifier = Modifier.weight(1f),
            )
          }
        }
        is MdBlock.CodeBlock -> {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(codeBg, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
          ) {
            Text(
              text = block.code,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
              color = textColor,
            )
          }
        }
        is MdBlock.Paragraph -> {
          Text(
            text = buildInlineStyled(block.content, primaryColor),
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
          )
        }
      }
    }
  }
}

private sealed interface MdBlock {
  data class Heading(val level: Int, val content: String) : MdBlock

  data class Bullet(val marker: String, val content: String) : MdBlock

  data class CodeBlock(val code: String) : MdBlock

  data class Paragraph(val content: String) : MdBlock
}

private val NUMBERED_LIST_REGEX = Regex("^(\\d+[.)])\\s+(.*)$")

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
  val lines = raw.replace("\r\n", "\n").split('\n')
  val out = mutableListOf<MdBlock>()
  var inCode = false
  val codeBuf = StringBuilder()

  for (line in lines) {
    val trimmed = line.trim()
    if (trimmed.startsWith("```")) {
      if (inCode) {
        out.add(MdBlock.CodeBlock(codeBuf.toString().trimEnd()))
        codeBuf.clear()
        inCode = false
      } else {
        inCode = true
      }
      continue
    }
    if (inCode) {
      if (codeBuf.isNotEmpty()) codeBuf.append('\n')
      codeBuf.append(line)
      continue
    }
    if (trimmed.isEmpty()) continue

    when {
      trimmed.startsWith("### ") -> out.add(MdBlock.Heading(3, trimmed.removePrefix("### ").trim()))
      trimmed.startsWith("## ") -> out.add(MdBlock.Heading(2, trimmed.removePrefix("## ").trim()))
      trimmed.startsWith("# ") -> out.add(MdBlock.Heading(1, trimmed.removePrefix("# ").trim()))
      trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") ->
        out.add(MdBlock.Bullet("•", trimmed.drop(2).trim()))
      else -> {
        val m = NUMBERED_LIST_REGEX.matchEntire(trimmed)
        if (m != null) {
          out.add(MdBlock.Bullet(m.groupValues[1], m.groupValues[2].trim()))
        } else {
          out.add(MdBlock.Paragraph(trimmed))
        }
      }
    }
  }
  if (inCode && codeBuf.isNotEmpty()) {
    out.add(MdBlock.CodeBlock(codeBuf.toString().trimEnd()))
  }
  return out
}

private fun buildInlineStyled(text: String, accentColor: androidx.compose.ui.graphics.Color): AnnotatedString {
  return buildAnnotatedString {
    var i = 0
    while (i < text.length) {
      if (i + 1 < text.length && text[i] == '*' && text[i + 1] == '*') {
        val end = text.indexOf("**", i + 2)
        if (end > i + 2) {
          pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
          append(text.substring(i + 2, end))
          pop()
          i = end + 2
          continue
        }
      }
      if (text[i] == '`') {
        val end = text.indexOf('`', i + 1)
        if (end > i + 1) {
          pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, color = accentColor))
          append(text.substring(i + 1, end))
          pop()
          i = end + 1
          continue
        }
      }
      append(text[i])
      i++
    }
  }
}
