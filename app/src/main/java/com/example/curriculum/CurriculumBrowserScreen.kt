package com.example.curriculum

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState as rememberVertPlaceholder
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.HeroCommandBanner
import com.example.ui.components.HeroStatPill
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CurriculumBrowserScreen(
  onOpenLesson: (lessonId: String) -> Unit,
  onOpenPdfLibrary: (subjectId: String?) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var catalog by remember { mutableStateOf<CurriculumCatalogPayload?>(null) }
  var showAllTracks by remember { mutableStateOf(false) }
  var expandedSubjectId by remember { mutableStateOf<String?>(null) }
  var showWeakQuizDialog by remember { mutableStateOf(false) }
  var isSyncingCms by remember { mutableStateOf(false) }
  var cmsStatusMessage by remember { mutableStateOf<String?>(null) }
  var activeAggregateQuiz by remember { mutableStateOf<Pair<String, List<CurriculumQuestion>>?>(null) }

  val progress by CurriculumProgressStore.progress.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    CurriculumProgressStore.load(context)
    val loaded = CurriculumRepository.loadCatalog(context)
    catalog = loaded
    if (expandedSubjectId == null) {
      expandedSubjectId = loaded.subjects.firstOrNull()?.subjectId
    }
  }

  val loadedCatalog = catalog
  val weakQuestions =
    remember(loadedCatalog, progress.weakQuestionIds) {
      if (loadedCatalog == null) emptyList()
      else CurriculumRepository.findWeakQuestions(loadedCatalog, progress.weakQuestionIds)
    }

  if (showWeakQuizDialog && weakQuestions.isNotEmpty()) {
    WeakQuestionsQuickDialog(
      questions = weakQuestions,
      onMarkCorrect = { qId, lessonId ->
        scope.launch {
          CurriculumProgressStore.recordQuizResult(
            context = context,
            lessonId = lessonId,
            scorePercent = 100,
            wrongIds = emptySet(),
            correctIds = setOf(qId),
          )
        }
      },
      onOpenLesson = { lessonId ->
        showWeakQuizDialog = false
        onOpenLesson(lessonId)
      },
      onDismiss = { showWeakQuizDialog = false },
    )
  }

  val aggQuiz = activeAggregateQuiz
  if (aggQuiz != null && aggQuiz.second.isNotEmpty()) {
    AggregateQuizDialog(
      title = aggQuiz.first,
      questions = aggQuiz.second,
      onFinish = { wrongIds, correctIds ->
        scope.launch {
          CurriculumProgressStore.recordAggregateQuizResult(context, wrongIds, correctIds)
        }
      },
      onDismiss = { activeAggregateQuiz = null },
    )
  }

  val selectableTracks =
    remember {
      listOf(BacTrackId.MEDICINE, BacTrackId.ENGINEERING, BacTrackId.BUSINESS, BacTrackId.ARTS)
    }

  val visibleSubjects =
    remember(loadedCatalog, showAllTracks, progress.selectedTrack, progress.selectedSpecializationSubjectId) {
      when {
        loadedCatalog == null -> emptyList()
        showAllTracks -> loadedCatalog.subjects
        else ->
          CurriculumRepository.subjectsForSelectedTrack(
            catalog = loadedCatalog,
            track = progress.selectedTrack,
            specializationSubjectId = progress.selectedSpecializationSubjectId,
          )
      }
    }

  val specializationOptions =
    remember(loadedCatalog, progress.selectedTrack) {
      loadedCatalog?.subjects?.filter { it.track == progress.selectedTrack }.orEmpty()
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
              Text("مناهج البكالوريا 2026–2027", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                "الصف الثاني الثانوي — جميع المسارات",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("curriculum_browser_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            IconButton(
              onClick = {
                if (!isSyncingCms) {
                  isSyncingCms = true
                  cmsStatusMessage = null
                  scope.launch {
                    val result = CurriculumCmsSync.syncManifestIfAvailable(context)
                    cmsStatusMessage =
                      when (result) {
                        is CmsSyncResult.Updated -> {
                          catalog = CurriculumRepository.loadCatalog(context, forceReload = true)
                          "تم تحديث المنهج السحابي (${result.versionTag}): ${result.subjectsCount} مادة و${result.lessonsCount} درس."
                        }
                        CmsSyncResult.SkippedUnauthenticated ->
                          "تتم المزامنة السحابية اختيارياً عند تسجيل الدخول بحساب Google في قسم المجتمع. يعمل التطبيق حالياً بالمحتوى المحلي الكامل."
                        CmsSyncResult.NoRemoteManifest ->
                          "لا توجد نسخة سحابية أحدث حالياً؛ يتم عرض النسخة المحلية المعتمدة."
                        is CmsSyncResult.Failed -> result.messageAr
                      }
                    isSyncingCms = false
                  }
                }
              },
              enabled = !isSyncingCms,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("curriculum_sync_cms_btn"),
            ) {
              Icon(Icons.Filled.Sync, contentDescription = "فحص تحديثات المنهج السحابية")
            }
            IconButton(
              onClick = { onOpenPdfLibrary(null) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("curriculum_open_pdf_library"),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = "مكتبة الكتب والملفات PDF", tint = CosmicCyan)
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
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Flagship Live Curriculum Stats Banner
        if (loadedCatalog != null) {
          item {
            val totalLessons = remember(loadedCatalog) { loadedCatalog.allLessons.size }
            val totalQs = remember(loadedCatalog) { loadedCatalog.allLessons.sumOf { it.questions.size } }
            val totalVids = remember(loadedCatalog) { loadedCatalog.allLessons.sumOf { it.videos.size } }
            val totalDirectPdfs = remember(loadedCatalog) { loadedCatalog.allPdfAssets.count { it.isDirectPdf } }
            HeroCommandBanner(
              contentPadding = PaddingValues(16.dp),
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = "مكتبة البكالوريا المصرية الشاملة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                  )
                  Text(
                    text = "الصف الثاني الثانوي • جميع المسارات الرسمية 2026–2027",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = CosmicGold.copy(alpha = 0.92f),
                ) {
                  Text(
                    text = "${loadedCatalog.subjects.size} مادة",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0A1D3B),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                HeroStatPill("$totalLessons درساً", Icons.Filled.MenuBook, CosmicGold)
                HeroStatPill("$totalQs سؤالاً", Icons.Filled.Quiz, CosmicCyan)
                HeroStatPill("$totalVids فيديو", Icons.Filled.PlayCircle, CosmicEmerald)
                HeroStatPill("$totalDirectPdfs كتاب PDF", Icons.Filled.PictureAsPdf, CosmicGold)
              }
            }
          }
        }

        // Track & specialization selector
        item {
          GlowingGlassCard(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Column(modifier = Modifier.weight(1f)) {
                    Text("اختر مسارك ومادتك التخصصية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    if (loadedCatalog != null) {
                      val totalQs = remember(loadedCatalog) { loadedCatalog.allLessons.sumOf { it.questions.size } }
                      Text(
                        "${loadedCatalog.subjects.size} مادة • ${loadedCatalog.allLessons.size} درس • $totalQs سؤال • ${loadedCatalog.allPdfAssets.size} كتاب/بوابة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = !showAllTracks,
                  onClick = { showAllTracks = false },
                  label = { Text("مساري المختار") },
                  modifier = Modifier.testTag("curriculum_filter_my_track"),
                )
                FilterChip(
                  selected = showAllTracks,
                  onClick = { showAllTracks = true },
                  label = { Text("عرض كل المسارات (${loadedCatalog?.subjects?.size ?: 0})") },
                  modifier = Modifier.testTag("curriculum_filter_all_tracks"),
                )
              }

              if (!showAllTracks) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  selectableTracks.forEach { track ->
                    FilterChip(
                      selected = progress.selectedTrack == track,
                      onClick = {
                        val firstSpec = loadedCatalog?.subjects?.firstOrNull { it.track == track }?.subjectId.orEmpty()
                        scope.launch {
                          CurriculumProgressStore.selectTrackAndSpecialization(context, track, firstSpec)
                        }
                      },
                      label = { Text(track.labelAr.removePrefix("مسار ")) },
                    )
                  }
                }

                if (specializationOptions.isNotEmpty()) {
                  Text(
                    "اختر مادة تخصصية واحدة فقط في ${progress.selectedTrack.labelAr}:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    specializationOptions.forEach { spec ->
                      FilterChip(
                        selected = progress.selectedSpecializationSubjectId == spec.subjectId,
                        onClick = {
                          scope.launch {
                            CurriculumProgressStore.selectTrackAndSpecialization(context, progress.selectedTrack, spec.subjectId)
                          }
                        },
                        label = { Text(spec.titleAr) },
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { onOpenPdfLibrary(null) },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("curriculum_pdf_cta"),
                ) {
                  Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("الكتب والملفات PDF", fontWeight = FontWeight.Bold)
                }
                val lastLesson = progress.lastOpenedLessonId
                if (lastLesson != null && loadedCatalog?.let { CurriculumRepository.findLesson(it, lastLesson) } != null) {
                  Button(
                    onClick = { onOpenLesson(lastLesson) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("curriculum_resume_last"),
                  ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("استكمال آخر درس", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
              if (cmsStatusMessage != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = cmsStatusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  )
                }
              }
            }
          }
        }

        // Weak questions review pill
        if (weakQuestions.isNotEmpty()) {
          item {
            Surface(
              onClick = { showWeakQuizDialog = true },
              shape = RoundedCornerShape(16.dp),
              color = UrgentCoral.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, UrgentCoral.copy(alpha = 0.5f)),
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("curriculum_weak_questions_pill"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Filled.Quiz, contentDescription = null, tint = UrgentCoral)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "مراجعة الأسئلة الضعيفة (${weakQuestions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    "اضغط لإعادة التدريب على الأسئلة التي أخطأت فيها سابقاً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        // Subject cards
        items(visibleSubjects, key = { it.subjectId }) { subject ->
          val allLessons = subject.allLessons
          val avgProgress =
            if (allLessons.isEmpty()) 0
            else allLessons.sumOf { progress.lessons[it.lessonId]?.progressPercentFor(it.videos.isNotEmpty()) ?: 0 } / allLessons.size
          val completedCount =
            allLessons.count { progress.lessons[it.lessonId]?.status == LessonStudyStatus.COMPLETED }
          val isExpanded = expandedSubjectId == subject.subjectId
          val accent = Color(subject.colorHex)

          GlowingGlassCard(
            accentColor = accent,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("curriculum_subject_${subject.subjectId}"),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SubjectCoverBanner(
                subjectId = subject.subjectId,
                title = subject.titleAr,
                subtitle = buildString {
                  append(subject.track.labelAr)
                  if (subject.isExcludedFromTotal) append(" • خارج المجموع")
                  append(" • ${allLessons.size} درس ($completedCount مكتمل)")
                },
                accentColor = accent,
                badgeText = subject.verificationStatus.labelAr,
                heightDp = 124,
                modifier = Modifier.clickable { expandedSubjectId = if (isExpanded) null else subject.subjectId },
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                LinearProgressIndicator(
                  progress = { (avgProgress / 100f).coerceIn(0f, 1f) },
                  color = accent,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape),
                )
                Text(
                  text = "$avgProgress%",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = accent,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val subjQs = remember(subject) { CurriculumRepository.questionsForSubject(subject) }
                if (subjQs.isNotEmpty()) {
                  Surface(
                    onClick = { activeAggregateQuiz = "اختبار شامل: ${subject.titleAr}" to subjQs },
                    shape = RoundedCornerShape(50),
                    color = CosmicGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.55f)),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("curriculum_subject_exam_${subject.subjectId}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp), tint = CosmicGold)
                      Text("اختبار (${subjQs.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = CosmicGold)
                    }
                  }
                }
                Surface(
                  onClick = { onOpenPdfLibrary(subject.subjectId) },
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                    Text("PDF (${subject.pdfAssets.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  }
                }
                Surface(
                  onClick = { expandedSubjectId = if (isExpanded) null else subject.subjectId },
                  shape = RoundedCornerShape(50),
                  color = accent.copy(alpha = if (isExpanded) 0.24f else 0.14f),
                  border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = if (isExpanded) "إخفاء الدروس" else "الدروس (${allLessons.size})",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.ExtraBold,
                      color = accent,
                    )
                    Icon(
                      imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                      contentDescription = if (isExpanded) "طي الدروس" else "عرض الدروس",
                      tint = accent,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (subject.verificationNote.isNotBlank()) {
                    Text(
                      text = subject.verificationNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  subject.parts.forEach { part ->
                    Text(
                      text = part.title,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = accent,
                      modifier = Modifier.padding(top = 4.dp),
                    )
                    part.units.forEach { unit ->
                      val unitQs = remember(unit) { CurriculumRepository.questionsForUnit(unit) }
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = unit.title,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                          modifier = Modifier.weight(1f),
                        )
                        if (unitQs.isNotEmpty()) {
                          TextButton(
                            onClick = { activeAggregateQuiz = "اختبار الوحدة: ${unit.title}" to unitQs },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("اختبار (${unitQs.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                          }
                        }
                      }
                      unit.lessons.forEach { lesson ->
                        val lProg = progress.lessons[lesson.lessonId]
                        val status = lProg?.status ?: LessonStudyStatus.NOT_STARTED
                        val isLessonBookmarked = lesson.lessonId in progress.bookmarkedLessonIds
                        val pageLabel =
                          if (lesson.pageStart != null) {
                            if (lesson.pageEnd != null && lesson.pageEnd != lesson.pageStart) "ص ${lesson.pageStart}–${lesson.pageEnd}"
                            else "ص ${lesson.pageStart}"
                          } else {
                            "ص: قيد المطابقة"
                          }
                        Surface(
                          onClick = { onOpenLesson(lesson.lessonId) },
                          shape = RoundedCornerShape(14.dp),
                          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                          border =
                            BorderStroke(
                              1.dp,
                              if (status == LessonStudyStatus.COMPLETED) Color(0xFF10B981).copy(alpha = 0.5f)
                              else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            ),
                          modifier = Modifier.fillMaxWidth().testTag("curriculum_lesson_${lesson.lessonId}"),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                          ) {
                            Icon(
                              imageVector =
                                if (status == LessonStudyStatus.COMPLETED) Icons.Filled.CheckCircle
                                else Icons.Filled.RadioButtonUnchecked,
                              contentDescription = status.labelAr,
                              tint =
                                when (status) {
                                  LessonStudyStatus.COMPLETED -> Color(0xFF10B981)
                                  LessonStudyStatus.IN_PROGRESS -> CosmicGold
                                  LessonStudyStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                              modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                              Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                              )
                              Text(
                                text = "$pageLabel • ${lesson.estimatedMinutes} د • ${lesson.questions.size} أسئلة • ${lesson.contentStage.labelAr} (${lProg?.progressPercentFor(lesson.videos.isNotEmpty()) ?: 0}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                              )
                            }
                            if (isLessonBookmarked) {
                              Icon(Icons.Filled.Bookmark, contentDescription = "محفوظ للمراجعة", tint = CosmicGold, modifier = Modifier.size(18.dp))
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Honest editorial disclaimer footer
        if (loadedCatalog != null && loadedCatalog.editorialDisclaimerAr.isNotBlank()) {
          item {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(18.dp))
                Text(
                  text = loadedCatalog.editorialDisclaimerAr,
                  style = MaterialTheme.typography.bodySmall,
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
private fun WeakQuestionsQuickDialog(
  questions: List<CurriculumQuestion>,
  onMarkCorrect: (questionId: String, lessonId: String) -> Unit,
  onOpenLesson: (lessonId: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var index by remember { mutableStateOf(0) }
  val safeIdx = index.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
  val q = questions[safeIdx]
  var selectedIdx by remember(q.questionId) { mutableStateOf<Int?>(null) }
  var revealAnswer by remember(q.questionId) { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        "مراجعة الأخطاء (${safeIdx + 1}/${questions.size})",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(q.prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        if (q.type.isObjective && q.options.isNotEmpty()) {
          q.options.forEachIndexed { idx, opt ->
            val isChosen = selectedIdx == idx
            val isCorrect = idx == q.correctOptionIndex
            Surface(
              onClick = {
                selectedIdx = idx
                revealAnswer = true
                if (isCorrect) onMarkCorrect(q.questionId, q.lessonId)
              },
              shape = RoundedCornerShape(10.dp),
              color =
                when {
                  revealAnswer && isCorrect -> Color(0xFF10B981).copy(alpha = 0.2f)
                  revealAnswer && isChosen && !isCorrect -> UrgentCoral.copy(alpha = 0.2f)
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(opt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
          }
        }
        if (revealAnswer || !q.type.isObjective) {
          Text(
            "الإجابة النموذجية: ${q.modelAnswer}",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF10B981),
            fontWeight = FontWeight.Bold,
          )
          if (q.explanation.isNotBlank()) {
            Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    },
    confirmButton = {
      if (safeIdx + 1 < questions.size) {
        Button(onClick = { index = safeIdx + 1 }) { Text("السؤال التالي") }
      } else {
        Button(onClick = onDismiss) { Text("تم") }
      }
    },
    dismissButton = {
      TextButton(onClick = { onOpenLesson(q.lessonId) }) { Text("فتح الدرس") }
    },
  )
}

@Composable
private fun AggregateQuizDialog(
  title: String,
  questions: List<CurriculumQuestion>,
  onFinish: (wrongIds: Set<String>, correctIds: Set<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  val objectiveQs = remember(questions) { questions.filter { it.type.isObjective && it.options.isNotEmpty() && it.correctOptionIndex != null } }
  val chosenMap = remember(questions) { mutableStateMapOf<String, Int>() }
  var submitted by remember(questions) { mutableStateOf(false) }

  val correctCount =
    if (submitted) objectiveQs.count { chosenMap[it.questionId] == it.correctOptionIndex } else 0
  val percent =
    if (submitted && objectiveQs.isNotEmpty()) (correctCount * 100) / objectiveQs.size else 0

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberVertPlaceholder()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (submitted && objectiveQs.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = (if (percent >= 70) Color(0xFF10B981) else CosmicGold).copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "النتيجة: $correctCount / ${objectiveQs.size} ($percent%) — تم حفظ الأسئلة الخاطئة في قائمة المراجعة.",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (percent >= 70) Color(0xFF10B981) else CosmicGold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
        if (objectiveQs.isEmpty()) {
          Text(
            "تتضمن هذه الوحدة أسئلة مقالية/تطبيقية فقط — افتح الدروس لمراجعة الإجابات النموذجية.",
            style = MaterialTheme.typography.bodySmall,
          )
        } else {
          objectiveQs.forEachIndexed { idx, q ->
            val selected = chosenMap[q.questionId]
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                q.options.forEachIndexed { optIdx, opt ->
                  val isChosen = selected == optIdx
                  val isCorrect = optIdx == q.correctOptionIndex
                  Surface(
                    onClick = { if (!submitted) chosenMap[q.questionId] = optIdx },
                    shape = RoundedCornerShape(8.dp),
                    color =
                      when {
                        submitted && isCorrect -> Color(0xFF10B981).copy(alpha = 0.22f)
                        submitted && isChosen && !isCorrect -> UrgentCoral.copy(alpha = 0.22f)
                        isChosen -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                      },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(opt, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                  }
                }
                if (submitted) {
                  Text(
                    "الإجابة الصحيحة: ${q.modelAnswer}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.Bold,
                  )
                  if (q.explanation.isNotBlank()) {
                    Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      if (!submitted && objectiveQs.isNotEmpty()) {
        Button(
          onClick = {
            submitted = true
            val wrong = mutableSetOf<String>()
            val right = mutableSetOf<String>()
            objectiveQs.forEach { q ->
              if (chosenMap[q.questionId] == q.correctOptionIndex) right.add(q.questionId)
              else wrong.add(q.questionId)
            }
            onFinish(wrong, right)
          },
          modifier = Modifier.testTag("aggregate_quiz_submit"),
        ) {
          Text("تصحيح الاختبار")
        }
      } else {
        Button(onClick = onDismiss) { Text("إغلاق") }
      }
    },
    dismissButton = {
      if (!submitted) {
        TextButton(onClick = onDismiss) { Text("إلغاء") }
      }
    },
  )
}
