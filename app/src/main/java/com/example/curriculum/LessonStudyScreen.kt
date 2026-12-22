package com.example.curriculum

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
  onOpenPdfAssetDirectly: ((asset: CurriculumPdfAsset, localPath: String, sizeBytes: Long, initialPage: Int?) -> Unit)? = null,
  onOpenInAppVideoSearch: (query: String) -> Unit,
  onAskDorry: (subjectTitle: String, lessonTitle: String, summaryHint: String) -> Unit = { _, _, _ -> },
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var pair by remember(lessonId) { mutableStateOf<Pair<CurriculumSubject, CurriculumLesson>?>(null) }
  var selectedTab by remember(lessonId) { mutableStateOf(LessonStudyTab.EXPLANATION) }
  var searchQuery by remember(lessonId) { mutableStateOf("") }
  var showSearchBar by remember(lessonId) { mutableStateOf(false) }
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
    fontSize = (15f * fontScale).sp,
    lineHeight = (25f * fontScale).sp,
    color = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
  )

  LaunchedEffect(lessonId) {
    scrollRestored = false
    CurriculumProgressStore.load(context)
    val loaded = CurriculumRepository.loadCatalog(context)
    pair = CurriculumRepository.findLesson(loaded, lessonId)
    CurriculumProgressStore.recordLastOpenedLesson(context, lessonId)
    val savedIndex = CurriculumProgressStore.progress.value.lessonScrollPositions[lessonId] ?: 0
    if (savedIndex > 0) runCatching { listState.scrollToItem(savedIndex) }
    scrollRestored = true
  }

  LaunchedEffect(listState, lessonId, scrollRestored) {
    if (!scrollRestored) return@LaunchedEffect
    snapshotFlow { listState.firstVisibleItemIndex }
      .distinctUntilChanged()
      .debounce(400L)
      .collect { idx ->
        if (idx >= 0) CurriculumProgressStore.saveLessonScrollPosition(context, lessonId, idx)
      }
  }

  val subject = pair?.first
  val lesson = pair?.second
  val lessonRecord = remember(progress, lessonId) { progress.lessons[lessonId] ?: LessonProgressRecord(lessonId = lessonId) }
  val currentVideo = lesson?.videos?.getOrNull(selectedVideoIndex.coerceIn(0, (lesson.videos.size - 1).coerceAtLeast(0)))
  val savedVideoSec = currentVideo?.let { progress.videoPositionsSeconds[it.videoId] ?: 0 } ?: 0

  if (showFullscreenVideo && currentVideo != null) {
    FullscreenLessonVideoDialog(video = currentVideo, startSeconds = savedVideoSec, onDismiss = { showFullscreenVideo = false })
  }

  val buildGroundedHint: (CurriculumLesson) -> String = { l ->
    buildString {
      if (l.textbookSource.isNotBlank()) append("المصدر: ").append(l.textbookSource).append("\n")
      if (l.summaryPoints.isNotEmpty()) append("ملخص: ").append(l.summaryPoints.take(3).joinToString(" • ")).append("\n")
      if (l.explanationSections.isNotEmpty()) append("الشرح الموثّق: ").append(l.explanationSections.first().body.take(300))
      if (l.formulas.isNotEmpty()) append("\nالقوانين: ").append(l.formulas.joinToString(" | ") { it.formula })
    }.trim()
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
              Text(lesson?.title ?: "دراسة الدرس", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (subject != null && lesson != null) {
                Text("${subject.titleAr} • ${lesson.unitTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_study_back")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_search_toggle_btn")) {
              Icon(if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search, contentDescription = "بحث داخل الدرس")
            }
            if (subject != null && lesson != null) {
              IconButton(
                onClick = { onAskDorry(subject.titleAr, lesson.title, buildGroundedHint(lesson)) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_ask_dorry_top_btn"),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "اسأل دُرّي", tint = CosmicGold)
              }
            }
            IconButton(
              onClick = { scope.launch { CurriculumProgressStore.toggleBookmarkLesson(context, lessonId) } },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_bookmark_btn"),
            ) {
              Icon(
                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = if (isBookmarked) "إزالة من المراجعة" else "حفظ للمراجعة",
                tint = if (isBookmarked) CosmicGold else MaterialTheme.colorScheme.onBackground,
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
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
          Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), tonalElevation = 6.dp) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedButton(
                onClick = { prevLesson?.let { onNavigateToLesson(it.lessonId) } },
                enabled = prevLesson != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lesson_prev_btn"),
              ) {
                Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("السابق", maxLines = 1)
              }
              TextButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) { Text("الوحدة", maxLines = 1) }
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
            if (lesson.pageEnd != null && lesson.pageEnd != lesson.pageStart) "ص ${lesson.pageStart}–${lesson.pageEnd}" else "ص ${lesson.pageStart}"
          } else "ص: قيد المطابقة مع النسخة الرسمية"
        val report = remember(subject, lesson) { lesson.completenessReport(subject.pdfAssets.any { it.isDirectPdf }) }
        val normalizedQuery = searchQuery.trim()
        val readingBgColor = if (nightReadingMode) Color(0xFF0B1220) else Color.Transparent

        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize().background(readingBgColor).padding(innerPadding),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (showSearchBar) {
            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث داخل الشرح أو المصطلحات أو القوانين...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                    }
                  }
                },
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("lesson_search_input"),
              )
            }
          }

          // Compact header + progress
          item {
            GlowingGlassCard(accentColor = accent, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectCoverBanner(
                  subjectId = subject.subjectId,
                  title = lesson.title,
                  subtitle = "${subject.titleAr} • $pageLabel",
                  accentColor = accent,
                  badgeText = "اكتمال ${report.percent}%",
                  heightDp = 104,
                )
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.14f)) {
                    Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Icon(Icons.Filled.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                      Text("${lesson.estimatedMinutes} دقيقة", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                    }
                  }
                  if (lesson.videos.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFEF4444).copy(alpha = 0.14f)) {
                      Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                        Text("${lesson.videos.size} فيديو", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                  if (lesson.questions.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50), color = CosmicGold.copy(alpha = 0.16f)) {
                      Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(14.dp))
                        Text("${lesson.questions.size} سؤال", style = MaterialTheme.typography.labelSmall, color = CosmicGold, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                  Text(report.qualityStatusLabelAr, style = MaterialTheme.typography.labelSmall, color = CosmicCyan, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  LinearProgressIndicator(
                    progress = { (displayPercent / 100f).coerceIn(0f, 1f) },
                    color = if (lessonRecord.status == LessonStudyStatus.COMPLETED) Color(0xFF10B981) else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                  )
                  Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.14f)) {
                    Text(
                      "$displayPercent%",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.ExtraBold,
                      color = accent,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }
          }

          // Font scale, night mode & 9 clear RTL tabs
          item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (nightReadingMode) 0.25f else 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { scope.launch { CurriculumProgressStore.setReadingFontScale(context, fontScale - 0.1f) } }, modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_font_dec")) {
                      Text("A-", fontWeight = FontWeight.ExtraBold)
                    }
                    Text("${(fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { scope.launch { CurriculumProgressStore.setReadingFontScale(context, fontScale + 0.1f) } }, modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_font_inc")) {
                      Text("A+", fontWeight = FontWeight.ExtraBold)
                    }
                  }
                  TextButton(onClick = { scope.launch { CurriculumProgressStore.setNightReadingMode(context, !nightReadingMode) } }, modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_night_toggle")) {
                    Icon(imageVector = if (nightReadingMode) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (nightReadingMode) "إضاءة عادية" else "قراءة ليلية", fontWeight = FontWeight.Bold)
                  }
                }
              }

              Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LessonStudyTab.entries.forEach { tab ->
                  FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.labelAr, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("lesson_tab_${tab.name.lowercase()}"),
                  )
                }
              }
            }
          }

          // Active tab content
          item {
            val tabMod = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            if (normalizedQuery.isNotEmpty()) {
              val matchingSections = lesson.explanationSections.filter { it.heading.contains(normalizedQuery, true) || it.body.contains(normalizedQuery, true) }
              val matchingSummary = lesson.summarySections.filter { it.heading.contains(normalizedQuery, true) || it.body.contains(normalizedQuery, true) }
              val matchingSummaryPts = lesson.summaryPoints.filter { it.contains(normalizedQuery, true) }
              val matchingTerms = lesson.keyTerms.filter { it.term.contains(normalizedQuery, true) || it.definition.contains(normalizedQuery, true) || it.englishTerm.contains(normalizedQuery, true) }
              val matchingFormulas = lesson.formulas.filter { it.title.contains(normalizedQuery, true) || it.formula.contains(normalizedQuery, true) || it.meaning.contains(normalizedQuery, true) }
              val matchingExamples = lesson.examples.filter { it.title.contains(normalizedQuery, true) || it.problem.contains(normalizedQuery, true) || it.finalAnswer.contains(normalizedQuery, true) }
              val matchingWorked = lesson.workedProblems.filter { it.title.contains(normalizedQuery, true) || it.required.contains(normalizedQuery, true) || it.finalAnswer.contains(normalizedQuery, true) }
              val matchingEvents = lesson.timelineEvents.filter { it.dateText.contains(normalizedQuery, true) || it.event.contains(normalizedQuery, true) }
              val matchingPeople = lesson.people.filter { it.name.contains(normalizedQuery, true) || it.role.contains(normalizedQuery, true) || it.achievements.contains(normalizedQuery, true) }
              val matchingTips = (lesson.examTips + lesson.finalReviewPoints).filter { it.contains(normalizedQuery, true) }
              val hasAny = matchingSections.isNotEmpty() || matchingSummary.isNotEmpty() || matchingSummaryPts.isNotEmpty() ||
                matchingTerms.isNotEmpty() || matchingFormulas.isNotEmpty() || matchingExamples.isNotEmpty() ||
                matchingWorked.isNotEmpty() || matchingEvents.isNotEmpty() || matchingPeople.isNotEmpty() || matchingTips.isNotEmpty()
              GlowingGlassCard(accentColor = CosmicCyan, modifier = tabMod) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("نتائج البحث عن «$normalizedQuery»", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CosmicCyan)
                  if (!hasAny) {
                    Text("لم يتم العثور على مطابقات داخل هذا الدرس.", style = MaterialTheme.typography.bodySmall)
                  }
                  matchingSections.forEach { Text("• [الشرح] ${it.heading}: ${it.body.take(180)}...", style = readingBodyStyle) }
                  matchingSummary.forEach { Text("• [الملخص] ${it.heading}: ${it.body.take(180)}...", style = readingBodyStyle) }
                  matchingSummaryPts.forEach { Text("• [ملخص] $it", style = readingBodyStyle) }
                  matchingTerms.forEach { Text("• [مصطلح] ${it.term}: ${it.definition}", style = readingBodyStyle) }
                  matchingFormulas.forEach { Text("• [قانون] ${it.title}: ${it.formula}", style = readingBodyStyle, fontWeight = FontWeight.Bold) }
                  matchingWorked.forEach { Text("• [مسألة محلولة] ${it.title}: ${it.required}", style = readingBodyStyle) }
                  matchingExamples.forEach { Text("• [مثال] ${it.title}: ${it.problem.take(160)}", style = readingBodyStyle) }
                  matchingEvents.forEach { Text("• [حدث] ${it.dateText}: ${it.event}", style = readingBodyStyle) }
                  matchingPeople.forEach { Text("• [شخصية] ${it.name}: ${it.role}", style = readingBodyStyle) }
                  matchingTips.forEach { Text("• [مراجعة] $it", style = readingBodyStyle) }
                }
              }
            } else when (selectedTab) {
              LessonStudyTab.TEXTBOOK -> LessonTextbookTabCard(
                subject = subject,
                lesson = lesson,
                pageLabel = pageLabel,
                readingBodyStyle = readingBodyStyle,
                onOpenPdfLibrary = { onOpenPdfLibrary(subject.subjectId) },
                onOpenPdfAssetDirectly = onOpenPdfAssetDirectly,
                modifier = tabMod,
              )
              LessonStudyTab.SUMMARY -> LessonSummaryTabCard(lesson, accent, readingBodyStyle, tabMod)
              LessonStudyTab.EXPLANATION -> {
                Column(modifier = tabMod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  GlowingGlassCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accent)
                        Text("المستوى الثالث: الشرح التعليمي المفصّل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                      }
                      if (lesson.intro.isNotBlank()) {
                        Surface(
                          shape = RoundedCornerShape(14.dp),
                          color = accent.copy(alpha = 0.12f),
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ابدأ من هنا — الفكرة ببساطة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = accent)
                            Text(lesson.intro, style = readingBodyStyle, color = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface)
                          }
                        }
                      }
                      lesson.explanationSections.forEachIndexed { idx, sec ->
                        Surface(
                          shape = RoundedCornerShape(14.dp),
                          color = if (nightReadingMode) Color(0xFF172033) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                              modifier = Modifier.fillMaxWidth(),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                              Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(26.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
                              ) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = accent)
                              }
                              if (sec.heading.isNotBlank()) {
                                Text(sec.heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = accent, modifier = Modifier.weight(1f))
                              }
                              Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (sec.isOfficialDistinction) CosmicGold else CosmicCyan).copy(alpha = 0.16f),
                              ) {
                                Text(
                                  if (sec.isOfficialDistinction) "أساسي" else "شرح مبسّط",
                                  style = MaterialTheme.typography.labelSmall,
                                  fontWeight = FontWeight.Bold,
                                  color = if (sec.isOfficialDistinction) CosmicGold else CosmicCyan,
                                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                              }
                            }
                            Text(sec.body, style = readingBodyStyle, color = if (nightReadingMode) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface)
                          }
                        }
                      }
                      LessonEducationalDiagramCard(subjectId = subject.subjectId, lessonId = lesson.lessonId, accentColor = accent)
                      // Quick jump strip inside Explanation tab
                      Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        OutlinedButton(onClick = { selectedTab = LessonStudyTab.TEXTBOOK }, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("افتح الكتاب")
                        }
                        OutlinedButton(onClick = { selectedTab = LessonStudyTab.TERMS }, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                          Text("المعاني والمصطلحات")
                        }
                        OutlinedButton(onClick = { selectedTab = LessonStudyTab.EXAMPLES }, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                          Text("الأمثلة والحلول")
                        }
                        Button(onClick = { selectedTab = LessonStudyTab.QUESTIONS }, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                          Text("اختبر نفسك (${lesson.questions.size})")
                        }
                      }
                      OutlinedButton(
                        onClick = { onAskDorry(subject.titleAr, lesson.title, buildGroundedHint(lesson)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_ask_dorry_btn"),
                      ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مش فاهم جزئية؟ اسأل دُرّي يشرحهالك بأسلوب أبسط", fontWeight = FontWeight.Bold)
                      }
                      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                          checked = lessonRecord.explanationRead,
                          onCheckedChange = { checked -> scope.launch { CurriculumProgressStore.markExplanationRead(context, lesson.lessonId, checked) } },
                          modifier = Modifier.testTag("lesson_mark_explanation_read"),
                        )
                        Text("تمت قراءة الشرح بالكامل ($readBonusText)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                      }
                    }
                  }
                  if (!lesson.codeSnippet.isNullOrBlank()) {
                    GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.fillMaxWidth()) {
                      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = CosmicCyan)
                            Text("مثال برمجي (${lesson.codeLanguage ?: "Code"})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                          }
                          OutlinedButton(onClick = { clipboardManager.setText(AnnotatedString(lesson.codeSnippet)); codeCopied = true }, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الكود", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (codeCopied) "تم النسخ" else "نسخ")
                          }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF0B1120), modifier = Modifier.fillMaxWidth()) {
                          Text(lesson.codeSnippet, color = Color(0xFFE2E8F0), fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp))
                        }
                      }
                    }
                  }
                }
              }
              LessonStudyTab.KEY_INFO -> LessonKeyInfoTabCard(lesson, accent, readingBodyStyle, tabMod)
              LessonStudyTab.TERMS -> LessonTermsTabCard(lesson.keyTerms, readingBodyStyle, tabMod)
              LessonStudyTab.EXAMPLES -> LessonExamplesTabCard(lesson, accent, readingBodyStyle, tabMod)
              LessonStudyTab.VIDEO -> LessonVideoCard(
                subject = subject, lesson = lesson, currentVideo = currentVideo, selectedVideoIndex = selectedVideoIndex,
                videoWatched = lessonRecord.videoWatched, savedVideoSec = savedVideoSec,
                onSelectVideoIndex = { selectedVideoIndex = it },
                onToggleWatched = { scope.launch { CurriculumProgressStore.markVideoWatched(context, lesson.lessonId, !lessonRecord.videoWatched) } },
                onOpenFullscreen = { showFullscreenVideo = true }, onOpenInAppVideoSearch = onOpenInAppVideoSearch, modifier = tabMod,
              )
              LessonStudyTab.QUESTIONS -> {
                Column(modifier = tabMod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  if (lesson.quickCheckQuestions.isNotEmpty()) {
                    LessonQuickCheckCard(lessonId = lesson.lessonId, questions = lesson.quickCheckQuestions, readingBodyStyle = readingBodyStyle, modifier = Modifier.fillMaxWidth())
                  }
                  if (lesson.questions.isNotEmpty()) {
                    LessonQuizCard(
                      lesson = lesson, lessonRecord = lessonRecord, weakQuestionIds = progress.weakQuestionIds,
                      quizOnlyWrongMode = quizOnlyWrongMode, quizPracticeReveal = quizPracticeReveal,
                      selectedOptions = selectedOptions, revealedAnswers = revealedAnswers,
                      quizFeedbackSummary = quizFeedbackSummary, quizFeedbackIsWarning = quizFeedbackIsWarning,
                      readingBodyStyle = readingBodyStyle,
                      onToggleOnlyWrongMode = { quizOnlyWrongMode = !quizOnlyWrongMode },
                      onSetPracticeReveal = { quizPracticeReveal = it },
                      onSubmitQuiz = {
                        val objectiveQs = lesson.questions.filter { it.type.isObjective && it.correctOptionIndex != null }
                        if (objectiveQs.isEmpty()) {
                          scope.launch { CurriculumProgressStore.markExercisesDone(context, lesson.lessonId, true) }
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
                          if (selectedOptions[q.questionId] == q.correctOptionIndex) correctIds.add(q.questionId) else wrongIds.add(q.questionId)
                        }
                        val pct = (correctIds.size * 100) / answeredQs.size
                        scope.launch { CurriculumProgressStore.recordQuizResult(context, lesson.lessonId, pct, wrongIds, correctIds) }
                        quizFeedbackIsWarning = false
                        val unansweredCount = objectiveQs.size - answeredQs.size
                        quizFeedbackSummary = if (unansweredCount > 0) "النتيجة: ${correctIds.size}/${answeredQs.size} ($pct%) — لم تُجب بعد عن $unansweredCount سؤالاً."
                        else "النتيجة: ${correctIds.size}/${objectiveQs.size} ($pct%) — تم حفظ الأسئلة الخاطئة لإعادة التدريب."
                      },
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                }
              }
              LessonStudyTab.FINAL_REVIEW -> LessonFinalReviewTabCard(
                subject = subject, lesson = lesson, report = report,
                savedNote = progress.personalNotes[lesson.lessonId].orEmpty(),
                onSaveNote = { note -> scope.launch { CurriculumProgressStore.savePersonalNote(context, lesson.lessonId, note) } },
                onAskDorry = { onAskDorry(subject.titleAr, lesson.title, buildGroundedHint(lesson)) },
                modifier = tabMod,
              )
            }
          }

          if (lesson.editorialNote.isNotBlank()) {
            item {
              Row(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(16.dp))
                Text(lesson.editorialNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }
  }
}
