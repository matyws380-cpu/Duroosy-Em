package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CuratedChannelKind
import com.example.data.CuratedTeacherChannel
import com.example.data.EducationalCatalog
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.StudioTileItem
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.UrgentCoral

@Composable
internal fun SubjectVideosTabContent(
  subjectName: String,
  videoLessons: List<LessonEntity>,
  curatedChannels: List<CuratedTeacherChannel>,
  context: Context,
  onOpenSubjectVideos: () -> Unit,
  onOpenYouTubeImport: () -> Unit,
  onPlayVideo: (FetchedYouTubeVideo) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GlowingGlassCard(accentColor = CosmicCyan) {
        Text("مكتبة الشروحات والمنصات المجانية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
          text = "شاهد فيديوهات $subjectName مباشرة داخل التطبيق بدون الخروج، أو استورد قوائم التشغيل.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CosmicGradientButton(
            text = "فتح مكتبة الفيديوهات",
            icon = Icons.Filled.OndemandVideo,
            onClick = onOpenSubjectVideos,
            colors = listOf(CosmicVioletPrimary, CosmicCyan),
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = onOpenYouTubeImport,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(48.dp).testTag("subject_youtube_import_btn"),
          ) {
            Text("رابط مخصص")
          }
        }
      }
    }

    if (videoLessons.isNotEmpty()) {
      item {
        Text("فيديوهات مضافة لدروسك (${videoLessons.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      items(videoLessons, key = { it.id }) { lesson ->
        GlowingGlassCard(contentPadding = PaddingValues(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(lesson.resourceUrl, style = MaterialTheme.typography.labelSmall, color = CosmicCyan, maxLines = 1)
            }
            IconButton(
              onClick = {
                onPlayVideo(FetchedYouTubeVideo(title = lesson.title, url = lesson.resourceUrl, author = subjectName))
              }
            ) {
              Icon(Icons.Filled.PlayCircleFilled, contentDescription = "تشغيل داخل التطبيق", tint = CosmicMagenta, modifier = Modifier.size(30.dp))
            }
          }
        }
      }
    }

    item { Text("قنوات مقترحة لـ $subjectName", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
    items(curatedChannels, key = { it.title + it.channelIdOrPlaylistUrl }) { ch ->
      val isSearch = ch.kind == CuratedChannelKind.SEARCH_QUERY
      GlowingGlassCard(
        onClick = {
          if (isSearch) openSafeExternalUrl(context, ch.channelIdOrPlaylistUrl)
          else onOpenSubjectVideos()
        },
        contentPadding = PaddingValues(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(ch.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(ch.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Icon(
            imageVector = if (isSearch) Icons.Filled.Search else Icons.Filled.OndemandVideo,
            contentDescription = null,
            tint = if (isSearch) CosmicCyan else UrgentCoral,
          )
        }
      }
    }

    item { Text("منصات الوزارة الرسمية المجانية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
    items(EducationalCatalog.officialPlatforms, key = { it.url }) { platform ->
      GlowingGlassCard(
        onClick = { openSafeExternalUrl(context, platform.url) },
        contentPadding = PaddingValues(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(platform.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(platform.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Icon(Icons.Filled.Public, contentDescription = null, tint = CosmicCyan)
        }
      }
    }
    item { Spacer(Modifier.height(76.dp)) }
  }
}

@Composable
internal fun SubjectToolsAndFilesTabContent(
  subjectGroup: SubjectWithLessons,
  onOpenAssistant: () -> Unit,
  onOpenFlashcards: () -> Unit,
  onOpenMockExam: () -> Unit,
  onOpenErrorLog: () -> Unit,
  onOpenPhotoSolver: () -> Unit,
  onOpenExamRescue: () -> Unit,
  onOpenPdfReader: (SubjectFileEntity) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StudioTileItem(
            title = "المساعد الذكي",
            subtitle = "ملفات: ${subjectGroup.filesCount}",
            icon = Icons.Filled.AutoAwesome,
            gradientColors = listOf(CosmicVioletPrimary, CosmicMagenta),
            onClick = onOpenAssistant,
            testTag = "open_assistant_button",
            modifier = Modifier.weight(1f),
          )
          StudioTileItem(
            title = "بطاقات المراجعة",
            subtitle = "بطاقات: ${subjectGroup.flashcardCount}",
            icon = Icons.Filled.Psychology,
            gradientColors = listOf(CosmicCyan, CosmicVioletPrimary),
            onClick = onOpenFlashcards,
            testTag = "open_flashcards_button",
            modifier = Modifier.weight(1f),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StudioTileItem(
            title = "بروفة بمؤقت",
            subtitle = "امتحان وتقييم ذكي",
            icon = Icons.Filled.Timer,
            gradientColors = listOf(CosmicEmerald, CosmicCyan),
            onClick = onOpenMockExam,
            testTag = "subject_mock_exam_btn",
            modifier = Modifier.weight(1f),
          )
          StudioTileItem(
            title = "دفتر الأخطاء",
            subtitle = "مفتوح: ${subjectGroup.unresolvedErrorsCount}",
            icon = Icons.Filled.ErrorOutline,
            gradientColors = listOf(UrgentCoral, CosmicMagenta),
            onClick = onOpenErrorLog,
            testTag = "open_error_log_button",
            modifier = Modifier.weight(1f),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StudioTileItem(
            title = "مصحح بالصورة",
            subtitle = "شرح وتصحيح خطوات",
            icon = Icons.Filled.CameraAlt,
            gradientColors = listOf(CosmicGold, UrgentCoral),
            onClick = onOpenPhotoSolver,
            testTag = "subject_photo_solver_btn",
            modifier = Modifier.weight(1f),
          )
          StudioTileItem(
            title = "منقذ الامتحان",
            subtitle = "خطة طوارئ للمادة",
            icon = Icons.Filled.Bolt,
            gradientColors = listOf(CosmicVioletPrimary, CosmicGold),
            onClick = onOpenExamRescue,
            testTag = "subject_exam_rescue_btn",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (subjectGroup.files.isNotEmpty()) {
      item {
        Text("ملازم PDF المحفوظة (${subjectGroup.files.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      items(subjectGroup.files, key = { it.id }) { file ->
        GlowingGlassCard(onClick = { onOpenPdfReader(file) }, contentPadding = PaddingValues(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CosmicMagenta)
            Column {
              Text(file.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("${file.pageCount} صفحة • اضغط للقراءة", style = MaterialTheme.typography.labelSmall, color = CosmicCyan)
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(76.dp)) }
  }
}
