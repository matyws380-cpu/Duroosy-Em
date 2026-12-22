package com.example.curriculum

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.YouTubePlaylistHelper
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.UrgentCoral

@Composable
internal fun LessonVideoCard(
  subject: CurriculumSubject,
  lesson: CurriculumLesson,
  currentVideo: CurriculumVideo?,
  selectedVideoIndex: Int,
  videoWatched: Boolean,
  savedVideoSec: Int,
  onSelectVideoIndex: (Int) -> Unit,
  onToggleWatched: () -> Unit,
  onOpenFullscreen: () -> Unit,
  onOpenInAppVideoSearch: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  GlowingGlassCard(accentColor = UrgentCoral, modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.OndemandVideo, contentDescription = null, tint = UrgentCoral)
          Text("شرح الفيديو داخل التطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        if (currentVideo != null) {
          IconButton(
            onClick = onOpenFullscreen,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Fullscreen, contentDescription = "ملء الشاشة")
          }
        }
      }

      if (lesson.videos.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "لم يُربط فيديو موثق بهذا الدرس بعد",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              "حفاظاً على الدقة لا نضع روابط فيديو تخمينية. يمكنك البحث مباشرة داخل قسم فيديوهات المواد.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val query = lesson.suggestedVideoSearchQuery.ifBlank { "${subject.titleAr} ${lesson.title} بكالوريا" }
            OutlinedButton(
              onClick = { onOpenInAppVideoSearch(query) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_search_videos_btn"),
            ) {
              Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("ابحث في القنوات التعليمية", fontWeight = FontWeight.Bold)
            }
          }
        }
      } else if (currentVideo != null) {
        val ytId = currentVideo.youtubeId ?: YouTubePlaylistHelper.extractYouTubeVideoId(currentVideo.url)
        val safeVideoUrl =
          currentVideo.url.trim().ifBlank {
            ytId?.let { "https://www.youtube.com/watch?v=$it" }.orEmpty()
          }
        if (ytId != null) {
          EmbeddedYouTubeFrame(
            youtubeId = ytId,
            startSeconds = savedVideoSec,
            videoUrl = safeVideoUrl,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)),
          )
        }
        val metaParts = buildList {
          if (currentVideo.channelName.isNotBlank()) add(currentVideo.channelName)
          currentVideo.teacherName.takeIf { it.isNotBlank() && it != currentVideo.channelName }?.let { add(it) }
          currentVideo.durationText?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        Text(
          currentVideo.title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
        )
        if (metaParts.isNotEmpty()) {
          Text(
            metaParts.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          "${currentVideo.role.labelAr} • ${currentVideo.matchLevel.labelAr}",
          style = MaterialTheme.typography.labelSmall,
          color = CosmicCyan,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onToggleWatched,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (videoWatched) "تمت المشاهدة" else "تسجيل مشاهدة")
          }
          if (safeVideoUrl.isNotBlank()) {
            OutlinedButton(
              onClick = { openSafeExternalUrl(context, safeVideoUrl) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.OpenInNew, contentDescription = "فتح في يوتيوب", modifier = Modifier.size(18.dp))
            }
          }
        }
        if (lesson.videos.size > 1) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(
              onClick = { onSelectVideoIndex((selectedVideoIndex - 1).coerceAtLeast(0)) },
              enabled = selectedVideoIndex > 0,
            ) { Text("الفيديو السابق") }
            Text(
              "${selectedVideoIndex + 1} / ${lesson.videos.size}",
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.align(Alignment.CenterVertically),
            )
            TextButton(
              onClick = { onSelectVideoIndex((selectedVideoIndex + 1).coerceAtMost(lesson.videos.lastIndex)) },
              enabled = selectedVideoIndex < lesson.videos.lastIndex,
            ) { Text("الفيديو التالي") }
          }
        }
        val query = lesson.suggestedVideoSearchQuery.ifBlank { "${subject.titleAr} ${lesson.title} بكالوريا" }
        TextButton(
          onClick = { onOpenInAppVideoSearch(query) },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_search_more_videos_btn"),
        ) {
          Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("تبحث عن شرح آخر؟ تصفّح القنوات التعليمية", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
internal fun FullscreenLessonVideoDialog(
  video: CurriculumVideo,
  startSeconds: Int,
  onDismiss: () -> Unit,
) {
  val ytId = video.youtubeId ?: YouTubePlaylistHelper.extractYouTubeVideoId(video.url)
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            video.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDismiss) {
            Text("إغلاق", color = CosmicCyan, fontWeight = FontWeight.Bold)
          }
        }
        if (ytId != null) {
          EmbeddedYouTubeFrame(
            youtubeId = ytId,
            startSeconds = startSeconds,
            videoUrl = video.url,
            modifier = Modifier.fillMaxWidth().weight(1f),
          )
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun EmbeddedYouTubeFrame(
  youtubeId: String,
  startSeconds: Int,
  videoUrl: String = "https://www.youtube.com/watch?v=$youtubeId",
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var loadError by remember(youtubeId) { mutableStateOf(false) }
  var retryKey by remember(youtubeId) { mutableIntStateOf(0) }
  var webViewRef by remember(youtubeId, retryKey) { mutableStateOf<WebView?>(null) }

  DisposableEffect(youtubeId, retryKey) {
    onDispose {
      webViewRef?.apply {
        stopLoading()
        loadUrl("about:blank")
        destroy()
      }
      webViewRef = null
    }
  }

  if (loadError) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
      modifier = modifier,
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.WifiOff, contentDescription = null, tint = UrgentCoral, modifier = Modifier.size(32.dp))
          Text(
            "تعذر تحميل مشغّل الفيديو — تأكد من الاتصال بالإنترنت.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                loadError = false
                retryKey++
              },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("إعادة المحاولة")
            }
            OutlinedButton(
              onClick = { openSafeExternalUrl(context, videoUrl) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("فتح في يوتيوب")
            }
          }
        }
      }
    }
    return
  }

  val safeStart = startSeconds.coerceAtLeast(0)
  val embedUrl = "https://www.youtube-nocookie.com/embed/$youtubeId?rel=0&playsinline=1&start=$safeStart"
  androidx.compose.runtime.key(youtubeId, retryKey) {
    AndroidView(
      factory = { ctx ->
        WebView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.mediaPlaybackRequiresUserGesture = false
          settings.cacheMode = WebSettings.LOAD_DEFAULT
          webChromeClient = WebChromeClient()
          webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val host = request?.url?.host.orEmpty().lowercase()
                return !(host.contains("youtube-nocookie.com") || host.contains("youtube.com") || host.contains("youtu.be"))
              }

              override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
              ) {
                if (request?.isForMainFrame == true) {
                  loadError = true
                }
              }
            }
          loadUrl(embedUrl)
          webViewRef = this
        }
      },
      modifier = modifier,
    )
  }
}
