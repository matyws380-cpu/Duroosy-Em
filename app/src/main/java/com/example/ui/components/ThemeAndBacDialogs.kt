package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.AppThemeStyle
import com.example.data.BacTrack
import com.example.data.DarkModePreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAndBacDialog(
  currentTheme: AppThemeStyle,
  currentDarkMode: DarkModePreference,
  currentTrack: BacTrack,
  onSelectTheme: (AppThemeStyle) -> Unit,
  onSelectDarkMode: (DarkModePreference) -> Unit,
  onApplyTrack: (track: BacTrack, alsoAddSubjects: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var chosenTrack by remember(currentTrack) { mutableStateOf(currentTrack) }
  var addTrackSubjects by remember(currentTrack) { mutableStateOf(currentTrack == BacTrack.NONE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("الثيمات وشعبة البكالوريا")
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "1. اختر لوحة الألوان:",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AppThemeStyle.entries.forEach { style ->
            val selected = currentTheme == style
            val previewColor = Color(style.accentPreviewHex)
            val secondaryColor = Color(style.secondaryPreviewHex)
            val darkPreview = Color(style.darkBgPreviewHex)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color =
                if (selected) previewColor.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              border =
                BorderStroke(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) previewColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
              modifier =
                Modifier.clip(RoundedCornerShape(14.dp))
                  .clickable { onSelectTheme(style) }
                  .testTag("theme_option_${style.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(24.dp)
                      .clip(CircleShape)
                      .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                          listOf(darkPreview, previewColor, secondaryColor)
                        )
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                  }
                }
                Text(
                  text = style.labelAr,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        Text(
          text = "2. وضع الإضاءة:",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DarkModePreference.entries.forEach { mode ->
            FilterChip(
              selected = currentDarkMode == mode,
              onClick = { onSelectDarkMode(mode) },
              label = { Text(mode.labelAr) },
              modifier = Modifier.weight(1f),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
          Text(
            text = "3. شعبة تانية بكالوريا:",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          BacTrack.entries.forEach { track ->
            val selected = chosenTrack == track
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              border =
                BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { chosenTrack = track },
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                  text = track.labelAr,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                if (track.subjects.isNotEmpty()) {
                  Text(
                    text = track.subjects.joinToString(" • ") { it.first },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        if (chosenTrack.subjects.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { addTrackSubjects = !addTrackSubjects },
          ) {
            Checkbox(checked = addTrackSubjects, onCheckedChange = { addTrackSubjects = it })
            Text(
              text = "أضف مواد الشعبة تلقائياً لتطبيق دروسي",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onApplyTrack(chosenTrack, addTrackSubjects && chosenTrack.subjects.isNotEmpty())
          onDismiss()
        },
        modifier = Modifier.testTag("apply_theme_bac_button"),
      ) {
        Text("حفظ وتطبيق")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
