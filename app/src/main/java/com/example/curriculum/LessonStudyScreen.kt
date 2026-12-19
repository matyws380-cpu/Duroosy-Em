package com.example.curriculum

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.YouTubePlaylistHelper
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonStudyScreen(
  lessonId: String,
  onNavigateToLesson: (String) -> Unit,
  onOpenPdfLibrary: (subjectId: String?) -> Unit,
  onOpenInAppVideoSearch: (query: String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var pair by remember(lessonId) { mutableStateOf<Pair<CurriculumSubject, CurriculumLesson>?>(null) }
  var selectedVideoIndex by remember(lessonId) { mutableIntStateOf(0) }
  var showFullscreenVideo by remember { mutableStateOf(false) }
  var quizOnlyWrongMode by remember(lessonId) { mutableStateOf(false) }
  var quizPracticeReveal by remember(lessonId) { mutableStateOf(false) }
  var nightReadingMode by remember { mutableStateOf(false) }
  var codeCopied by remember(lessonId) { mutableStateOf(false) }
  val selectedOptions = remember(lessonId) { mutableStateMapOf<String, Int>() }
  val revealedAnswers = remember(lessonId) { mutableStateMapOf<String, Boolean>() }
  var quizFeedbackSummary by remember(lessonId) { mutableStateOf<String?>(null) }

  val progress by CurriculumProgressStore.progress.collectAsStateWithLifecycle()
  val listState = rememberLazyListState()
  val clipboardManager = LocalClipboardManager.current
  val fontScale = progress.readingFontScale.coerceIn(0.85f, 1.35f)
  val isBookmarked = lessonId in progress.bookmarkedLessonIds
  val readingBodyStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = (14.5f * fontScale).sp,
    lineHeight = (22f * fontScale).sp,
  )

  LaunchedEffect(lessonId) {
    CurriculumProgressStore.load(context)
    val loaded = CurriculumRepository.loadCatalog(context)
    pair = CurriculumRepository.findLesson(loaded, lessonId)
    CurriculumProgressStore.recordLastOpenedLesson(context, lessonId)
    val savedIndex = CurriculumProgressStore.progress.value.lessonScrollPositions[lessonId] ?: 0
    if (savedIndex > 0) {
      runCatching { listState.scrollToItem(savedIndex) }
    }
  }

  LaunchedEffect(listState, lessonId) {
    snapshotFlow { listState.firstVisibleItemIndex }
      .distinctUntilChanged()
      .collect { idx ->
        if (idx >= 0) {
          CurriculumProgressStore.saveLessonScrollPosition(context, lessonId, idx)
        }
      }
  }

  val subject = pair?.first
  val lesson = pair?.second
  val lessonRecord =
    remember(progress, lessonId) {
      progress.lessons[lessonId] ?: LessonProgressRecord(lessonId = lessonId)
    }

  val currentVideo =
    lesson?.videos?.getOrNull(selectedVideoIndex.coerceIn(0, (lesson.videos.size - 1).coerceAtLeast(0)))
  val savedVideoSec = currentVideo?.let { progress.videoPositionsSeconds[it.videoId] ?: 0 } ?: 0

  if (showFullscreenVideo && currentVideo != null) {
    val ytId = currentVideo.youtubeId ?: YouTubePlaylistHelper.extractYouTubeVideoId(currentVideo.url)
    Dialog(
      onDismissRequest = { showFullscreenVideo = false },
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
              currentVideo.title,
              color = Color.White,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { showFullscreenVideo = false }) {
              Text("إغلاق", color = CosmicCyan, fontWeight = FontWeight.Bold)
            }
          }
          if (ytId != null) {
            EmbeddedYouTubeFrame(
              youtubeId = ytId,
              startSeconds = savedVideoSec,
              modifier = Modifier.fillMaxWidth().weight(1f),
            )
          }
        }
      }
    }
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentColor = MaterialTheme.colorScheme.onBackground,
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                lesson?.title ?: "دراسة الدرس",
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (subject != null && lesson != null) {
                Text(
                  "${subject.titleAr} • ${lesson.unitTitle}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_study_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            IconButton(
              onClick = { scope.launch { CurriculumProgressStore.toggleBookmarkLesson(context, lessonId) } },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_bookmark_btn"),
            ) {
              Icon(
                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = if (isBookmarked) "إزالة من قائمة المراجعة" else "حفظ للمراجعة لاحقاً",
                tint = if (isBookmarked) CosmicGold else MaterialTheme.colorScheme.onBackground,
              )
            }
            if (subject != null) {
              IconButton(
                onClick = { onOpenPdfLibrary(subject.subjectId) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "كتب المادة PDF", tint = CosmicCyan)
              }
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
      bottomBar = {
        if (subject != null && lesson != null) {
          val (prevLesson, nextLesson) = CurriculumRepository.adjacentLessons(subject, lesson.lessonId)
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 6.dp,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = { prevLesson?.let { onNavigateToLesson(it.lessonId) } },
                enabled = prevLesson != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lesson_prev_btn"),
              ) {
                Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("السابق", maxLines = 1)
              }
              TextButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text("الوحدة", maxLines = 1)
              }
              Button(
                onClick = { nextLesson?.let { onNavigateToLesson(it.lessonId) } },
                enabled = nextLesson != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lesson_next_btn"),
              ) {
                Text("التالي", maxLines = 1)
                Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      },
    ) { innerPadding ->
      if (subject == null || lesson == null) {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          Text("جاري تحميل الدرس...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      } else {
        val accent = Color(subject.colorHex)
        val pageLabel =
          if (lesson.pageStart != null) {
            if (lesson.pageEnd != null && lesson.pageEnd != lesson.pageStart) "ص ${lesson.pageStart}–${lesson.pageEnd}"
            else "ص ${lesson.pageStart}"
          } else {
            "ص: قيد المطابقة مع النسخة الرسمية"
          }

        // Compute real item indices for smooth TOC jumps
        val hasCode = !lesson.codeSnippet.isNullOrBlank()
        val hasObj = lesson.objectives.isNotEmpty() || lesson.prerequisites.isNotEmpty()
        val hasTerms = lesson.keyTerms.isNotEmpty()
        val hasExamples = lesson.examples.isNotEmpty()
        val hasSummary = lesson.formulasOrRules.isNotEmpty() || lesson.commonMistakes.isNotEmpty() || lesson.summaryPoints.isNotEmpty() || lesson.memorizePoints.isNotEmpty()
        val hasPdf = subject.pdfAssets.isNotEmpty()
        val hasQuiz = lesson.questions.isNotEmpty()

        var nextIdx = 0
        val idxHeader = nextIdx++
        val idxControls = nextIdx++
        val idxVideo = nextIdx++
        val idxExplanation = nextIdx++
        val idxCode = if (hasCode) nextIdx++ else -1
        val idxObj = if (hasObj) nextIdx++ else -1
        val idxTerms = if (hasTerms) nextIdx++ else -1
        val idxExamples = if (hasExamples) nextIdx++ else -1
        val idxSummary = if (hasSummary) nextIdx++ else -1
        val idxPdf = if (hasPdf) nextIdx++ else -1
        val idxQuiz = if (hasQuiz) nextIdx++ else -1
        val tocItems = buildList {
          add("الشرح" to idxExplanation)
          if (idxCode >= 0) add("الكود" to idxCode)
          if (idxTerms >= 0) add("المصطلحات" to idxTerms)
          if (idxExamples >= 0) add("الأمثلة" to idxExamples)
          if (idxSummary >= 0) add("الملخص" to idxSummary)
          if (idxPdf >= 0) add("الكتب PDF" to idxPdf)
          if (idxQuiz >= 0) add("الاختبار" to idxQuiz)
        }

        val readingBgColor = if (nightReadingMode) Color(0xFF0F172A) else Color.Transparent

        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize().background(readingBgColor).padding(innerPadding),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // 1. Metadata & Progress header
          item {
            GlowingGlassCard(
              accentColor = accent,
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SubjectCoverBanner(
                  subjectId = subject.subjectId,
                  title = lesson.title,
                  subtitle = "${subject.titleAr} • ${lesson.unitTitle}",
                  accentColor = accent,
                  badgeText = lessonRecord.status.labelAr,
                  heightDp = 118,
                )
                Text(
                  text = "${lesson.partTitle} • ${lesson.unitTitle}",
                  style = MaterialTheme.typography.labelMedium,
                  color = accent,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "$pageLabel • ${lesson.contentStage.labelAr} • ${lessonRecord.status.labelAr}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.14f),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                      Text("${lesson.estimatedMinutes} دقيقة", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                    }
                  }
                  if (lessonRecord.attemptsCount > 0) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = Color(0xFF10B981).copy(alpha = 0.14f),
                    ) {
                      Text(
                        "محاولات الاختبار: ${lessonRecord.attemptsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF10B981),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                      )
                    }
                  }
                  if (isBookmarked) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = CosmicGold.copy(alpha = 0.16f),
                    ) {
                      Text(
                        "محفوظ للمراجعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = CosmicGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  LinearProgressIndicator(
                    progress = { (lessonRecord.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = if (lessonRecord.status == LessonStudyStatus.COMPLETED) Color(0xFF10B981) else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                  )
                  Text(
                    "${lessonRecord.progressPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                  )
                }
                Text(
                  "ملاحظة: مشاهدة الفيديو وحدها لا تُكمِل الدرس — أتمّ قراءة الشرح وحل التدريبات/الاختبار لإكمال الدرس.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // 1b. Reading comfort controls & interactive Table of Contents
          item {
            Column(
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedButton(
                    onClick = { scope.launch { CurriculumProgressStore.setReadingFontScale(context, fontScale - 0.1f) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_font_dec"),
                  ) {
                    Text("A-", fontWeight = FontWeight.ExtraBold)
                  }
                  Text(
                    "${(fontScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (nightReadingMode) Color.White else MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedButton(
                    onClick = { scope.launch { CurriculumProgressStore.setReadingFontScale(context, fontScale + 0.1f) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_font_inc"),
                  ) {
                    Text("A+", fontWeight = FontWeight.ExtraBold)
                  }
                }
                OutlinedButton(
                  onClick = { nightReadingMode = !nightReadingMode },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_night_toggle"),
                ) {
                  Icon(
                    imageVector = if (nightReadingMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(if (nightReadingMode) "إضاءة عادية" else "قراءة ليلية")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                tocItems.forEach { (label, targetIdx) ->
                  AssistChip(
                    onClick = { scope.launch { listState.animateScrollToItem(targetIdx) } },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  )
                }
              }
            }
          }

          // 2. Embedded YouTube Video Section
          item {
            GlowingGlassCard(
              accentColor = UrgentCoral,
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.OndemandVideo, contentDescription = null, tint = UrgentCoral)
                    Text("شرح الفيديو داخل التطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  if (currentVideo != null) {
                    IconButton(
                      onClick = { showFullscreenVideo = true },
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
                    Column(
                      modifier = Modifier.padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        "لم يتم العثور على فيديو موثوق مرتبط بعد",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        "حفاظاً على المصداقية لا نضع روابط فيديو تخمينية. يمكنك البحث مباشرة داخل قسم فيديوهات المواد.",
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
                  if (ytId != null) {
                    EmbeddedYouTubeFrame(
                      youtubeId = ytId,
                      startSeconds = savedVideoSec,
                      modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)),
                    )
                  }
                  Text(
                    "${currentVideo.title} • ${currentVideo.channelName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    "${currentVideo.role.labelAr} • ${currentVideo.matchLevel.labelAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicCyan,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = {
                        scope.launch {
                          CurriculumProgressStore.markVideoWatched(context, lesson.lessonId, !lessonRecord.videoWatched)
                        }
                      },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(if (lessonRecord.videoWatched) "تمت المشاهدة" else "تسجيل مشاهدة")
                    }
                    OutlinedButton(
                      onClick = { openSafeExternalUrl(context, currentVideo.url) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.OpenInNew, contentDescription = "فتح في يوتيوب", modifier = Modifier.size(18.dp))
                    }
                  }
                  if (lesson.videos.size > 1) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      TextButton(
                        onClick = { selectedVideoIndex = (selectedVideoIndex - 1).coerceAtLeast(0) },
                        enabled = selectedVideoIndex > 0,
                      ) {
                        Text("الفيديو السابق")
                      }
                      Text(
                        "${selectedVideoIndex + 1} / ${lesson.videos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.align(Alignment.CenterVertically),
                      )
                      TextButton(
                        onClick = { selectedVideoIndex = (selectedVideoIndex + 1).coerceAtMost(lesson.videos.lastIndex) },
                        enabled = selectedVideoIndex < lesson.videos.lastIndex,
                      ) {
                        Text("الفيديو التالي")
                      }
                    }
                  }
                }
              }
            }
          }

          // 3. Structured written explanation + completion checkbox
          item {
            GlowingGlassCard(
              accentColor = accent,
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accent)
                  Text("الشرح المكتوب المفصّل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                if (lesson.intro.isNotBlank()) {
                  Text(lesson.intro, style = readingBodyStyle, color = MaterialTheme.colorScheme.onSurface)
                }
                lesson.explanationSections.forEach { sec ->
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      if (sec.heading.isNotBlank()) {
                        Text(
                          sec.heading,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = accent,
                        )
                      }
                      Text(sec.body, style = readingBodyStyle, color = MaterialTheme.colorScheme.onSurface)
                    }
                  }
                }
                LessonEducationalDiagramCard(
                  subjectId = subject.subjectId,
                  lessonId = lesson.lessonId,
                  accentColor = accent,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Checkbox(
                    checked = lessonRecord.explanationRead,
                    onCheckedChange = { checked ->
                      scope.launch {
                        CurriculumProgressStore.markExplanationRead(context, lesson.lessonId, checked)
                      }
                    },
                    modifier = Modifier.testTag("lesson_mark_explanation_read"),
                  )
                  Text(
                    "تمت قراءة الشرح بالكامل (+35%)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          // 3b. Safe code snippet card for Programming & AI lessons
          if (!lesson.codeSnippet.isNullOrBlank()) {
            item {
              GlowingGlassCard(
                accentColor = CosmicCyan,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Icon(Icons.Filled.Code, contentDescription = null, tint = CosmicCyan)
                      Text(
                        "مثال برمجي (${lesson.codeLanguage ?: "Code"})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                      )
                    }
                    OutlinedButton(
                      onClick = {
                        clipboardManager.setText(AnnotatedString(lesson.codeSnippet))
                        codeCopied = true
                      },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الكود", modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(if (codeCopied) "تم النسخ" else "نسخ")
                    }
                  }
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0B1120),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = lesson.codeSnippet,
                      color = Color(0xFFE2E8F0),
                      fontFamily = FontFamily.Monospace,
                      fontSize = 12.5.sp,
                      lineHeight = 18.sp,
                      modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
                    )
                  }
                }
              }
            }
          }

          // 4. Objectives & Prerequisites
          if (lesson.objectives.isNotEmpty() || lesson.prerequisites.isNotEmpty()) {
            item {
              LessonBulletCard(
                title = "أهداف الدرس والمتطلبات السابقة",
                iconColor = CosmicCyan,
                sections =
                  buildList {
                    if (lesson.objectives.isNotEmpty()) add("أهداف التعلّم:" to lesson.objectives)
                    if (lesson.prerequisites.isNotEmpty()) add("المتطلبات السابقة:" to lesson.prerequisites)
                  },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
            }
          }

          // 5. Key terms
          if (lesson.keyTerms.isNotEmpty()) {
            item {
              GlowingGlassCard(
                accentColor = CosmicGold,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("المصطلحات الأساسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                  lesson.keyTerms.forEach { t ->
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                          if (t.englishTerm.isNotBlank()) "${t.term} (${t.englishTerm})" else t.term,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = CosmicGold,
                        )
                        Text(t.definition, style = MaterialTheme.typography.bodySmall)
                      }
                    }
                  }
                }
              }
            }
          }

          // 6. Solved Examples
          if (lesson.examples.isNotEmpty()) {
            item {
              GlowingGlassCard(
                accentColor = Color(0xFF10B981),
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Color(0xFF10B981))
                    Text("أمثلة محلولة وتطبيقات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                  }
                  lesson.examples.forEach { ex ->
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = Color(0xFF10B981).copy(alpha = 0.1f),
                      border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ex.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Text(ex.problem, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        ex.steps.forEachIndexed { idx, step ->
                          Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                        }
                        if (ex.finalAnswer.isNotBlank()) {
                          Text("الخلاصة/الناتج: ${ex.finalAnswer}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // 7. Formulas, Common Mistakes, Summary, Memorize
          if (lesson.formulasOrRules.isNotEmpty() || lesson.commonMistakes.isNotEmpty() || lesson.summaryPoints.isNotEmpty() || lesson.memorizePoints.isNotEmpty()) {
            item {
              LessonBulletCard(
                title = "القوانين والأخطاء الشائعة والملخص",
                iconColor = UrgentCoral,
                sections =
                  buildList {
                    if (lesson.formulasOrRules.isNotEmpty()) add("قواعد وقوانين هامة:" to lesson.formulasOrRules)
                    if (lesson.commonMistakes.isNotEmpty()) add("أخطاء شائعة احذر منها:" to lesson.commonMistakes)
                    if (lesson.summaryPoints.isNotEmpty()) add("ملخص سريع:" to lesson.summaryPoints)
                    if (lesson.memorizePoints.isNotEmpty()) add("نقاط للحفظ والمراجعة:" to lesson.memorizePoints)
                  },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
            }
          }

          // 8. Linked PDFs
          if (subject.pdfAssets.isNotEmpty()) {
            item {
              Surface(
                onClick = { onOpenPdfLibrary(subject.subjectId) },
                shape = RoundedCornerShape(16.dp),
                color = CosmicCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CosmicCyan)
                  Column(modifier = Modifier.weight(1f)) {
                    Text("الكتب والملفات المرتبطة بهذه المادة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("عرض ${subject.pdfAssets.size} ملف/بوابة رسمية في مكتبة PDF الداخلية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }
          }

          // 9. Interactive Lesson Quiz & Self-check Exercises
          if (lesson.questions.isNotEmpty()) {
            item {
              val displayedQuestions =
                if (quizOnlyWrongMode) lesson.questions.filter { it.questionId in progress.weakQuestionIds }
                else lesson.questions

              GlowingGlassCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("lesson_quiz_card"),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Icon(Icons.Filled.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Text("اختبار الدرس وتصحيح الأخطاء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    if (lessonRecord.bestQuizScorePercent > 0) {
                      Text(
                        "الأفضل: ${lessonRecord.bestQuizScorePercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF10B981),
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = !quizPracticeReveal,
                      onClick = { quizPracticeReveal = false },
                      label = { Text("وضع الاختبار (إخفاء الإجابة)") },
                    )
                    FilterChip(
                      selected = quizPracticeReveal,
                      onClick = { quizPracticeReveal = true },
                      label = { Text("وضع التدريب (كشف فوري)") },
                    )
                  }

                  if (lesson.questions.any { it.questionId in progress.weakQuestionIds }) {
                    TextButton(
                      onClick = { quizOnlyWrongMode = !quizOnlyWrongMode },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Text(
                        if (quizOnlyWrongMode) "عرض جميع أسئلة الدرس" else "إعادة التدريب على الأخطاء فقط",
                        color = UrgentCoral,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  displayedQuestions.forEachIndexed { qIdx, q ->
                    val chosen = selectedOptions[q.questionId]
                    val revealed = revealedAnswers[q.questionId] == true
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                          "${qIdx + 1}. [${q.type.labelAr} • ${q.difficulty}] ${q.prompt}",
                          style = readingBodyStyle,
                          fontWeight = FontWeight.Bold,
                        )
                        if (q.type.isObjective && q.options.isNotEmpty()) {
                          q.options.forEachIndexed { optIdx, opt ->
                            val isSelected = chosen == optIdx
                            val isCorrect = optIdx == q.correctOptionIndex
                            Surface(
                              onClick = {
                                selectedOptions[q.questionId] = optIdx
                                if (quizPracticeReveal) {
                                  revealedAnswers[q.questionId] = true
                                }
                              },
                              shape = RoundedCornerShape(10.dp),
                              color =
                                when {
                                  revealed && isCorrect -> Color(0xFF10B981).copy(alpha = 0.22f)
                                  revealed && isSelected && !isCorrect -> UrgentCoral.copy(alpha = 0.22f)
                                  isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                  else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                },
                              border =
                                BorderStroke(
                                  1.dp,
                                  when {
                                    revealed && isCorrect -> Color(0xFF10B981)
                                    revealed && isSelected && !isCorrect -> UrgentCoral
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                  },
                                ),
                              modifier = Modifier.fillMaxWidth(),
                            ) {
                              Text(
                                opt,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                              )
                            }
                          }
                          if (revealed && chosen != null && chosen != q.correctOptionIndex) {
                            val wrongReason = q.wrongOptionReasons[chosen]
                            if (!wrongReason.isNullOrBlank()) {
                              Text(
                                "لماذا خيارك غير دقيق؟ $wrongReason",
                                style = MaterialTheme.typography.labelSmall,
                                color = UrgentCoral,
                              )
                            }
                          }
                        } else {
                          OutlinedButton(
                            onClick = { revealedAnswers[q.questionId] = !revealed },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Text(if (revealed) "إخفاء الإجابة النموذجية" else "إظهار الإجابة النموذجية والتقييم الذاتي")
                          }
                        }

                        if (revealed) {
                          Text(
                            "الإجابة النموذجية: ${q.modelAnswer}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Bold,
                          )
                          if (q.explanation.isNotBlank()) {
                            Text(
                              "التفسير: ${q.explanation}",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                      }
                    }
                  }

                  Button(
                    onClick = {
                      val objectiveQs = lesson.questions.filter { it.type.isObjective && it.correctOptionIndex != null }
                      val wrongIds = mutableSetOf<String>()
                      val correctIds = mutableSetOf<String>()
                      objectiveQs.forEach { q ->
                        revealedAnswers[q.questionId] = true
                        val ans = selectedOptions[q.questionId]
                        if (ans == q.correctOptionIndex) correctIds.add(q.questionId)
                        else wrongIds.add(q.questionId)
                      }
                      val pct =
                        if (objectiveQs.isEmpty()) 100
                        else (correctIds.size * 100) / objectiveQs.size
                      scope.launch {
                        CurriculumProgressStore.recordQuizResult(
                          context = context,
                          lessonId = lesson.lessonId,
                          scorePercent = pct,
                          wrongIds = wrongIds,
                          correctIds = correctIds,
                        )
                      }
                      quizFeedbackSummary =
                        if (objectiveQs.isEmpty()) "تم تسجيل إتمام التدريبات (+40%)."
                        else "النتيجة: ${correctIds.size}/${objectiveQs.size} ($pct%) — تم حفظ الأسئلة الخاطئة لإعادة التدريب."
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_submit_quiz_btn"),
                  ) {
                    Text("تصحيح الاختبار وحفظ التقدّم", fontWeight = FontWeight.Bold)
                  }

                  if (quizFeedbackSummary != null) {
                    Text(
                      quizFeedbackSummary.orEmpty(),
                      style = MaterialTheme.typography.labelLarge,
                      color = Color(0xFF10B981),
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }

          if (lesson.editorialNote.isNotBlank()) {
            item {
              Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(16.dp))
                Text(
                  lesson.editorialNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LessonBulletCard(
  title: String,
  iconColor: Color,
  sections: List<Pair<String, List<String>>>,
  modifier: Modifier = Modifier,
) {
  GlowingGlassCard(accentColor = iconColor, modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = iconColor)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      }
      sections.forEach { (heading, bullets) ->
        Text(heading, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = iconColor)
        bullets.forEach { line ->
          Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubeFrame(
  youtubeId: String,
  startSeconds: Int,
  modifier: Modifier = Modifier,
) {
  var webViewRef by remember(youtubeId) { mutableStateOf<WebView?>(null) }
  DisposableEffect(youtubeId) {
    onDispose {
      webViewRef?.apply {
        stopLoading()
        loadUrl("about:blank")
        destroy()
      }
      webViewRef = null
    }
  }
  val safeStart = startSeconds.coerceAtLeast(0)
  val embedUrl = "https://www.youtube-nocookie.com/embed/$youtubeId?rel=0&playsinline=1&start=$safeStart"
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
              return !(host.contains("youtube-nocookie.com") || host.contains("youtube.com"))
            }
          }
        loadUrl(embedUrl)
        webViewRef = this
      }
    },
    modifier = modifier,
  )
}
