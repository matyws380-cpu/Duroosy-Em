package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FetchedYouTubeVideo
import com.example.data.SubjectEntity
import com.example.ui.YouTubeImportUiState
import com.example.ui.theme.UrgentCoral
import com.example.ui.theme.UrgentCoralBg

@Composable
fun YouTubeImportDialog(
  subjects: List<SubjectEntity>,
  defaultSubjectId: Long?,
  youtubeState: YouTubeImportUiState,
  onFetchUrl: (String) -> Unit,
  onImportSelected: (subjectId: Long, videos: List<FetchedYouTubeVideo>) -> Unit,
  onDismiss: () -> Unit,
) {
  var targetSubjectId by remember(subjects, defaultSubjectId) {
    mutableStateOf(defaultSubjectId ?: subjects.firstOrNull()?.id ?: 0L)
  }
  var urlInput by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.OndemandVideo, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("استيراد شروحات يوتيوب المجانية")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (subjects.isEmpty()) {
          Text("أضف مادة دراسية أولاً لاستيراد الفيديوهات إليها.")
        } else {
          if (subjects.size > 1) {
            Text(
              text = "إضافة الفيديوهات إلى مادة:",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              subjects.forEach { subj ->
                FilterChip(
                  selected = targetSubjectId == subj.id,
                  onClick = { targetSubjectId = subj.id },
                  label = { Text(subj.name) },
                )
              }
            }
          }

          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("رابط قائمة تشغيل أو فيديو أو قناة") },
            placeholder = { Text("https://www.youtube.com/playlist?list=...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("youtube_url_input"),
          )

          Button(
            onClick = { onFetchUrl(urlInput) },
            enabled = urlInput.isNotBlank() && youtubeState !is YouTubeImportUiState.Loading,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("fetch_youtube_button"),
          ) {
            Text("جلب قائمة الشروحات")
          }

          when (youtubeState) {
            YouTubeImportUiState.Idle -> {
              Text(
                text = "الصق رابط أي قائمة تشغيل أو فيديو مجاني على يوتيوب لتحويله تلقائياً لدروس مرتبة داخل مادتك.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            YouTubeImportUiState.Loading -> {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
              Text("جاري قراءة الفيديوهات من يوتيوب...", style = MaterialTheme.typography.bodySmall)
            }

            is YouTubeImportUiState.Error -> {
              Surface(color = UrgentCoralBg, shape = RoundedCornerShape(10.dp)) {
                Text(
                  text = youtubeState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = UrgentCoral,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            is YouTubeImportUiState.Ready -> {
              val checkedStates =
                remember(youtubeState.videos) {
                  mutableStateListOf<Boolean>().apply { repeat(youtubeState.videos.size) { add(true) } }
                }
              val selectedCount = checkedStates.count { it }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "تم العثور على ${youtubeState.videos.size} فيديو:",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                TextButton(
                  onClick = {
                    val target = selectedCount < youtubeState.videos.size
                    for (i in checkedStates.indices) checkedStates[i] = target
                  }
                ) {
                  Text(if (selectedCount == youtubeState.videos.size) "إلغاء الكل" else "تحديد الكل")
                }
              }

              LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                itemsIndexed(youtubeState.videos) { index, vid ->
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier =
                      Modifier.fillMaxWidth().clickable {
                        checkedStates[index] = !checkedStates[index]
                      },
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Checkbox(
                        checked = checkedStates.getOrElse(index) { true },
                        onCheckedChange = { checkedStates[index] = it },
                      )
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = vid.title,
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (vid.author.isNotBlank()) {
                          Text(
                            text = vid.author,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = {
                  val selected =
                    youtubeState.videos.filterIndexed { i, _ -> checkedStates.getOrElse(i) { false } }
                  onImportSelected(targetSubjectId, selected)
                },
                enabled = selectedCount > 0 && targetSubjectId > 0L,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("confirm_youtube_import_button"),
              ) {
                Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("استيراد ($selectedCount) كدروس في المادة")
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
