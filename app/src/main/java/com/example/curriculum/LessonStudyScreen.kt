package com.example.curriculum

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun LessonStudyScreen(
  lessonId: String,
  onNavigateToLesson: (String) -> Unit,
  onOpenPdfLibrary: (subjectId: String?) -> Unit,
  onOpenInAppVideoSearch: (query: String) -> Unit,
  onAskDorry: (subjectTitle: String, lessonTitle: String, summaryHint: String) -> Unit = { _, _, _ -> },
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
  var codeCopied by remember(lessonId) { mutableStateOf(false) }
  val selectedOptions = remember(lessonId) { mutableStateMapOf<String, Int>() }
  val revealedAnswers = remember(lessonId) { mutableStateMapOf<String, Boolean>() }
  var quizFeedbackSummary by remember(lessonId) { mutableStateOf<String?>(null) }
  var quizFeedbackIsWarning by remember(lessonId) { mutableStateOf(false) }
  var scrollRestored by remember(lessonId) { mutableStateOf(false) }

  val progress by CurriculumProgressStore.progress.collectAsStateWithLifecycle()
  val listState = rememberLazyListState()
  val clipboardManager = LocalClipboardManager.current
  val fontScale = progress.readingFontScale.coerceIn(0.85f, 1.35f)
  val nightReadingMode = progress.nightReadingMode
  val isBookmarked = lessonId in progress.bookmarkedLessonIds
  val readingBodyStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = (14.5f * fontScale).sp,
    lineHeight = (22f * fontScale).sp,
  )

  LaunchedEffect(lessonId) {
    scrollRestored = false
    CurriculumProgressStore.load(context)
    val loaded = CurriculumRepository.loadCatalog(context)
    pair = CurriculumRepository.findLesson(loaded, lessonId)
    CurriculumProgressStore.recordLastOpenedLesson(context, lessonId)
    val savedIndex = CurriculumProgressStore.progress.value.lessonScrollPositions[lessonId] ?: 0
    if (savedIndex > 0) {
      runCatching { listState.scrollToItem(savedIndex) }
    }
    scrollRestored = true
  }

  LaunchedEffect(listState, lessonId, scrollRestored) {
    if (!scrollRestored) return@LaunchedEffect
    snapshotFlow { listState.firstVisibleItemIndex }
      .distinctUntilChanged()
      .debounce(400L)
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
    FullscreenLessonVideoDialog(
      video = currentVideo,
      startSeconds = savedVideoSec,
      onDismiss = { showFullscreenVideo = false },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = if (nightReadingMode) Color(0xFF090F1D) else Color.Transparent,
      contentColor = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onBackground,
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
            if (subject != null && lesson != null) {
              IconButton(
                onClick = {
                  val hint = lesson.summaryPoints.take(3).joinToString(" • ").ifBlank { lesson.intro }
                  onAskDorry(subject.titleAr, lesson.title, hint)
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_ask_dorry_top_btn"),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "اسأل دُرّي عن الدرس", tint = CosmicGold)
              }
            }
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
              titleContentColor = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onBackground,
              navigationIconContentColor = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onBackground,
              actionIconContentColor = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onBackground,
            ),
        )
      },
      bottomBar = {
        if (subject != null && lesson != null) {
          val (prevLesson, nextLesson) = CurriculumRepository.adjacentLessons(subject, lesson.lessonId)
          Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f), tonalElevation = 6.dp) {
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
              TextButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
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
        val hasVideos = lesson.videos.isNotEmpty()
        val displayPercent = lessonRecord.progressPercentFor(hasVideos)
        val readBonusText = if (hasVideos) "+35%" else "+45%"
        val quizBonusText = if (hasVideos) "+40%" else "+55%"
        val pageLabel =
          if (lesson.pageStart != null) {
            if (lesson.pageEnd != null && lesson.pageEnd != lesson.pageStart) "ص ${lesson.pageStart}–${lesson.pageEnd}"
            else "ص ${lesson.pageStart}"
          } else {
            "ص: قيد المطابقة مع النسخة الرسمية"
          }

        val hasCode = !lesson.codeSnippet.isNullOrBlank()
        val hasObj = lesson.objectives.isNotEmpty() || lesson.prerequisites.isNotEmpty()
        val hasTerms = lesson.keyTerms.isNotEmpty()
        val hasExamples = lesson.examples.isNotEmpty()
        val hasSummary =
          lesson.formulasOrRules.isNotEmpty() ||
            lesson.commonMistakes.isNotEmpty() ||
            lesson.summaryPoints.isNotEmpty() ||
            lesson.memorizePoints.isNotEmpty()
        val hasQuickCheck = lesson.quickCheckQuestions.isNotEmpty()
        val hasPdf = subject.pdfAssets.isNotEmpty()
        val hasQuiz = lesson.questions.isNotEmpty()

        var nextIdx = 0
        nextIdx++ // Header
        nextIdx++ // Controls
        nextIdx++ // Video
        val idxExplanation = nextIdx++
        val idxCode = if (hasCode) nextIdx++ else -1
        if (hasObj) nextIdx++
        val idxTerms = if (hasTerms) nextIdx++ else -1
        val idxExamples = if (hasExamples) nextIdx++ else -1
        val idxSummary = if (hasSummary) nextIdx++ else -1
        val idxQuickCheck = if (hasQuickCheck) nextIdx++ else -1
        val idxPdf = if (hasPdf) nextIdx++ else -1
        val idxQuiz = if (hasQuiz) nextIdx++ else -1

        val tocItems = buildList {
          add("الشرح" to idxExplanation)
          if (idxCode >= 0) add("الكود" to idxCode)
          if (idxTerms >= 0) add("المصطلحات" to idxTerms)
          if (idxExamples >= 0) add("الأمثلة" to idxExamples)
          if (idxSummary >= 0) add("الملخص" to idxSummary)
          if (idxQuickCheck >= 0) add("فحص سريع" to idxQuickCheck)
          if (idxPdf >= 0) add("الكتب PDF" to idxPdf)
          if (idxQuiz >= 0) add("الاختبار" to idxQuiz)
        }

        val readingBgColor = if (nightReadingMode) Color(0xFF0B1220) else Color.Transparent

        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize().background(readingBgColor).padding(innerPadding),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // 1. Metadata & Progress header
          item {
            GlowingGlassCard(accentColor = accent, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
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
                  Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.14f)) {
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
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFF10B981).copy(alpha = 0.14f)) {
                      Text(
                        "محاولات الاختبار: ${lessonRecord.attemptsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF10B981),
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
                    progress = { (displayPercent / 100f).coerceIn(0f, 1f) },
                    color = if (lessonRecord.status == LessonStudyStatus.COMPLETED) Color(0xFF10B981) else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                  )
                  Text(
                    "$displayPercent%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                  )
                }
                Text(
                  if (hasVideos)
                    "لإكمال الدرس 100%: شاهد الفيديو، اقرأ الشرح، وأتمّ التدريبات/الاختبار."
                  else
                    "لإكمال الدرس 100%: أتمّ قراءة الشرح ($readBonusText) وحل التدريبات/الاختبار ($quizBonusText).",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // 1b. Reading comfort controls & TOC
          item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                  ) { Text("A-", fontWeight = FontWeight.ExtraBold) }
                  Text(
                    "${(fontScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedButton(
                    onClick = { scope.launch { CurriculumProgressStore.setReadingFontScale(context, fontScale + 0.1f) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_font_inc"),
                  ) { Text("A+", fontWeight = FontWeight.ExtraBold) }
                }
                OutlinedButton(
                  onClick = { scope.launch { CurriculumProgressStore.setNightReadingMode(context, !nightReadingMode) } },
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

              Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

          // 2. Video card
          item {
            LessonVideoCard(
              subject = subject,
              lesson = lesson,
              currentVideo = currentVideo,
              selectedVideoIndex = selectedVideoIndex,
              videoWatched = lessonRecord.videoWatched,
              savedVideoSec = savedVideoSec,
              onSelectVideoIndex = { selectedVideoIndex = it },
              onToggleWatched = {
                scope.launch {
                  CurriculumProgressStore.markVideoWatched(context, lesson.lessonId, !lessonRecord.videoWatched)
                }
              },
              onOpenFullscreen = { showFullscreenVideo = true },
              onOpenInAppVideoSearch = onOpenInAppVideoSearch,
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            )
          }

          // 3. Explanation card + Ask Dorry CTA
          item {
            GlowingGlassCard(accentColor = accent, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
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
                    color = if (nightReadingMode) Color(0xFF172033) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      if (sec.heading.isNotBlank()) {
                        Text(sec.heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                      }
                      Text(
                        sec.body,
                        style = readingBodyStyle,
                        color = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
                LessonEducationalDiagramCard(subjectId = subject.subjectId, lessonId = lesson.lessonId, accentColor = accent)
                OutlinedButton(
                  onClick = {
                    val hint = lesson.summaryPoints.take(3).joinToString(" • ").ifBlank { lesson.intro }
                    onAskDorry(subject.titleAr, lesson.title, hint)
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_ask_dorry_btn"),
                ) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("اسأل دُرّي عن هذا الدرس", fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  Checkbox(
                    checked = lessonRecord.explanationRead,
                    onCheckedChange = { checked ->
                      scope.launch { CurriculumProgressStore.markExplanationRead(context, lesson.lessonId, checked) }
                    },
                    modifier = Modifier.testTag("lesson_mark_explanation_read"),
                  )
                  Text("تمت قراءة الشرح بالكامل ($readBonusText)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }

          // 3b. Code snippet
          if (hasCode) {
            item {
              GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Icon(Icons.Filled.Code, contentDescription = null, tint = CosmicCyan)
                      Text("مثال برمجي (${lesson.codeLanguage ?: "Code"})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                      onClick = {
                        clipboardManager.setText(AnnotatedString(lesson.codeSnippet.orEmpty()))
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
                  Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF0B1120), modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = lesson.codeSnippet.orEmpty(),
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

          // 4. Objectives
          if (hasObj) {
            item {
              LessonBulletCard(
                title = "أهداف الدرس والمتطلبات السابقة",
                iconColor = CosmicCyan,
                sections = buildList {
                  if (lesson.objectives.isNotEmpty()) add("أهداف التعلّم:" to lesson.objectives)
                  if (lesson.prerequisites.isNotEmpty()) add("المتطلبات السابقة:" to lesson.prerequisites)
                },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
            }
          }

          // 5. Key terms
          if (hasTerms) {
            item {
              GlowingGlassCard(accentColor = CosmicGold, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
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
          if (hasExamples) {
            item {
              GlowingGlassCard(accentColor = Color(0xFF10B981), modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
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

          // 7. Summary / Rules / Mistakes / Memorize
          if (hasSummary) {
            item {
              LessonBulletCard(
                title = "القواعد والأخطاء الشائعة والملخص",
                iconColor = UrgentCoral,
                sections = buildList {
                  if (lesson.formulasOrRules.isNotEmpty()) add("قواعد وقوانين وتواريخ هامة:" to lesson.formulasOrRules)
                  if (lesson.commonMistakes.isNotEmpty()) add("أخطاء شائعة احذر منها:" to lesson.commonMistakes)
                  if (lesson.summaryPoints.isNotEmpty()) add("ملخص سريع:" to lesson.summaryPoints)
                  if (lesson.memorizePoints.isNotEmpty()) add("نقاط للحفظ والمراجعة:" to lesson.memorizePoints)
                },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
            }
          }

          // 7b. Interactive Quick Check card
          if (hasQuickCheck) {
            item {
              LessonQuickCheckCard(
                lessonId = lesson.lessonId,
                questions = lesson.quickCheckQuestions,
                readingBodyStyle = readingBodyStyle,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
            }
          }

          // 8. Linked PDFs
          if (hasPdf) {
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

          // 9. Quiz card
          if (hasQuiz) {
            item {
              LessonQuizCard(
                lesson = lesson,
                lessonRecord = lessonRecord,
                weakQuestionIds = progress.weakQuestionIds,
                quizOnlyWrongMode = quizOnlyWrongMode,
                quizPracticeReveal = quizPracticeReveal,
                selectedOptions = selectedOptions,
                revealedAnswers = revealedAnswers,
                quizFeedbackSummary = quizFeedbackSummary,
                quizFeedbackIsWarning = quizFeedbackIsWarning,
                readingBodyStyle = readingBodyStyle,
                onToggleOnlyWrongMode = { quizOnlyWrongMode = !quizOnlyWrongMode },
                onSetPracticeReveal = { quizPracticeReveal = it },
                onSubmitQuiz = {
                  val objectiveQs = lesson.questions.filter { it.type.isObjective && it.correctOptionIndex != null }
                  if (objectiveQs.isEmpty()) {
                    scope.launch {
                      CurriculumProgressStore.markExercisesDone(context, lesson.lessonId, true)
                    }
                    quizFeedbackIsWarning = false
                    quizFeedbackSummary = "تم تسجيل إتمام التدريبات المقالية ($quizBonusText)."
                    return@LessonQuizCard
                  }
                  val answeredQs = objectiveQs.filter { selectedOptions.containsKey(it.questionId) }
                  if (answeredQs.isEmpty()) {
                    quizFeedbackIsWarning = true
                    quizFeedbackSummary = "اختر إجابة سؤال موضوعي واحد على الأقل قبل التصحيح."
                    return@LessonQuizCard
                  }
                  val wrongIds = mutableSetOf<String>()
                  val correctIds = mutableSetOf<String>()
                  answeredQs.forEach { q ->
                    revealedAnswers[q.questionId] = true
                    if (selectedOptions[q.questionId] == q.correctOptionIndex) correctIds.add(q.questionId)
                    else wrongIds.add(q.questionId)
                  }
                  val pct = (correctIds.size * 100) / answeredQs.size
                  scope.launch {
                    CurriculumProgressStore.recordQuizResult(
                      context = context,
                      lessonId = lesson.lessonId,
                      scorePercent = pct,
                      wrongIds = wrongIds,
                      correctIds = correctIds,
                    )
                  }
                  quizFeedbackIsWarning = false
                  val unansweredCount = objectiveQs.size - answeredQs.size
                  quizFeedbackSummary =
                    if (unansweredCount > 0)
                      "النتيجة: ${correctIds.size}/${answeredQs.size} ($pct%) — لم تُجب بعد عن $unansweredCount سؤالاً."
                    else
                      "النتيجة: ${correctIds.size}/${objectiveQs.size} ($pct%) — تم حفظ الأسئلة الخاطئة لإعادة التدريب."
                },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              )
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
