package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CuratedChannelKind
import com.example.data.EducationalCatalog
import com.example.data.FetchedYouTubeVideo
import com.example.data.SubjectWithLessons
import com.example.data.YouTubePlaylistHelper
import com.example.ui.YouTubeImportUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyErrorState
import com.example.ui.components.DuroosySkeletonCard
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.UrgentCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectVideosScreen(
  subjects: List<SubjectWithLessons>,
  initialSubjectId: Long?,
  youtubeState: YouTubeImportUiState,
  onBack: () -> Unit,
  onFetchChannelVideos: (String) -> Unit,
  onFetchUrlVideos: (String) -> Unit,
  onImportVideoAsLesson: (subjectId: Long, video: FetchedYouTubeVideo) -> Unit,
  onPlayVideoInApp: (FetchedYouTubeVideo) -> Unit,
  initialSearchQuery: String = "",
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var activeSubjectId by remember(subjects, initialSubjectId) {
    mutableStateOf(initialSubjectId ?: subjects.firstOrNull()?.subject?.id ?: 0L)
  }
  val activeSubject = subjects.firstOrNull { it.subject.id == activeSubjectId }?.subject
  val curatedChannels =
    remember(activeSubject?.name) {
      EducationalCatalog.curatedChannelsForSubject(activeSubject?.name.orEmpty())
    }

  var searchQuery by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
  var customUrl by remember { mutableStateOf("") }
  var lastRequestedFeedUrl by remember { mutableStateOf("") }

  LaunchedEffect(activeSubjectId, curatedChannels) {
    val firstFetchable =
      curatedChannels.firstOrNull { it.kind != CuratedChannelKind.SEARCH_QUERY }
    if (firstFetchable != null) {
      lastRequestedFeedUrl = firstFetchable.channelIdOrPlaylistUrl
      onFetchChannelVideos(firstFetchable.channelIdOrPlaylistUrl)
    }
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentColor = MaterialTheme.colorScheme.onBackground,
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text("شروحات ومنصات المادة", color = MaterialTheme.colorScheme.onBackground)
              if (activeSubject != null) {
                Text(activeSubject.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("videos_screen_back"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Transparent,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
              navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
              actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (subjects.size > 1) {
            item {
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                subjects.forEach { group ->
                  FilterChip(
                    selected = group.subject.id == activeSubjectId,
                    onClick = { activeSubjectId = group.subject.id },
                    label = { Text(group.subject.name) },
                  )
                }
              }
            }
          }

          if (searchQuery.isNotBlank() || initialSearchQuery.isNotBlank()) {
            item {
              GlowingGlassCard(accentColor = CosmicCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    "بحث عن شرح الدرس",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("كلمات البحث في يوتيوب") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("videos_search_input"),
                  )
                  Button(
                    onClick = {
                      val encoded = java.net.URLEncoder.encode(searchQuery.trim(), "UTF-8")
                      openSafeExternalUrl(context, "https://www.youtube.com/results?search_query=$encoded")
                    },
                    enabled = searchQuery.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("videos_search_youtube_button"),
                  ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بحث في يوتيوب عن هذا الدرس")
                  }
                }
              }
            }
          }

          if (searchQuery.isNotBlank() || initialSearchQuery.isNotBlank()) {
            item {
              GlowingGlassCard(accentColor = CosmicCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    "بحث عن شرح الدرس",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("كلمات البحث في يوتيوب") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("videos_search_input"),
                  )
                  Button(
                    onClick = {
                      val encoded = java.net.URLEncoder.encode(searchQuery.trim(), "UTF-8")
                      openSafeExternalUrl(context, "https://www.youtube.com/results?search_query=$encoded")
                    },
                    enabled = searchQuery.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("videos_search_youtube_button"),
                  ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بحث في يوتيوب عن هذا الدرس")
                  }
                }
              }
            }
          }

          item {
            GlowingGlassCard(accentColor = CosmicMagenta) {
              Text("قنوات مقترحة لمادة ${activeSubject?.name ?: "الدراسة"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              Text("اضغط على أي قناة لعرض أحدث الشروحات وتشغيلها داخل التطبيق مباشرة:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(Modifier.height(10.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                curatedChannels.forEach { channel ->
                  val isSearchQuery = channel.kind == CuratedChannelKind.SEARCH_QUERY
                  Surface(
                    onClick = {
                      if (isSearchQuery) {
                        openSafeExternalUrl(context, channel.channelIdOrPlaylistUrl)
                      } else {
                        lastRequestedFeedUrl = channel.channelIdOrPlaylistUrl
                        onFetchChannelVideos(channel.channelIdOrPlaylistUrl)
                      }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(channel.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(channel.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      Icon(
                        imageVector = if (isSearchQuery) Icons.Filled.Search else Icons.Filled.OndemandVideo,
                        contentDescription = null,
                        tint = if (isSearchQuery) CosmicCyan else UrgentCoral,
                      )
                    }
                  }
                }
              }
            }
          }

          item {
            GlowingGlassCard(accentColor = CosmicCyan) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Public, contentDescription = null, tint = CosmicCyan)
                Text("المنصات الرسمية والمجانية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
              Spacer(Modifier.height(10.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EducationalCatalog.officialPlatforms.forEach { platform ->
                  Surface(
                    onClick = { openSafeExternalUrl(context, platform.url) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.35f)),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(platform.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(platform.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }

          when (youtubeState) {
            YouTubeImportUiState.Idle -> {}
            YouTubeImportUiState.Loading -> {
              item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  DuroosySkeletonCard(heightDp = 86)
                  DuroosySkeletonCard(heightDp = 86)
                }
              }
            }
            is YouTubeImportUiState.Error -> {
              item {
                DuroosyErrorState(
                  title = "تعذر تحميل فيديوهات القناة",
                  message = youtubeState.message,
                  onRetry =
                    if (lastRequestedFeedUrl.isNotBlank()) {
                      { onFetchChannelVideos(lastRequestedFeedUrl) }
                    } else null,
                  dismissLabel = "بحث في يوتيوب",
                  onDismiss = {
                    YouTubePlaylistHelper.openYouTubeLessonSearch(
                      context,
                      searchQuery.ifBlank { "شرح كامل" },
                      activeSubject?.name.orEmpty(),
                    )
                  },
                )
              }
            }
            is YouTubeImportUiState.Ready -> {
              item {
                Text("فيديوهات جاهزة للتشغيل (${youtubeState.videos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              items(youtubeState.videos, key = { it.url }) { vid ->
                val accent = activeSubject?.let { subjectColorForIndex(it.colorIndex) } ?: MaterialTheme.colorScheme.primary
                GlowingGlassCard(accentColor = accent, contentPadding = PaddingValues(12.dp)) {
                  Column {
                    Text(vid.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (vid.author.isNotBlank()) {
                      Text(vid.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  Spacer(Modifier.height(10.dp))
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { onPlayVideoInApp(vid) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).testTag("play_video_in_app"),
                    ) {
                      Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("تشغيل الآن")
                    }
                    if (activeSubjectId > 0L) {
                      OutlinedButton(
                        onClick = { onImportVideoAsLesson(activeSubjectId, vid) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("أضف كدرس")
                      }
                    }
                  }
                }
              }
            }
          }

          item {
            GlowingGlassCard {
              Text("بحث أو رابط قائمة تشغيل مخصصة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(8.dp))
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("ابحث عن اسم درس محدد") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(8.dp))
              OutlinedButton(
                onClick = {
                  YouTubePlaylistHelper.openYouTubeLessonSearch(
                    context,
                    searchQuery.ifBlank { "مراجعة" },
                    activeSubject?.name.orEmpty(),
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("بحث في يوتيوب عن هذا الدرس")
              }
              Spacer(Modifier.height(10.dp))
              OutlinedTextField(
                value = customUrl,
                onValueChange = { customUrl = it },
                label = { Text("أو الصق رابط فيديو/قائمة تشغيل لعرضها هنا") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(8.dp))
              Button(
                onClick = { onFetchUrlVideos(customUrl) },
                enabled = customUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("جلب وتشغيل من الرابط")
              }
            }
          }
        }
      }
    }
  }
}
