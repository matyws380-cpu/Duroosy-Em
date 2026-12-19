package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChecklistStep
import com.example.data.EducationalCatalog
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.LessonStatus
import com.example.data.LessonWithSubject
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.data.YouTubePlaylistHelper
import com.example.ui.SubjectLessonFilter
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.LessonCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.formatExamCountdown
import com.example.ui.components.formatPercent
import com.example.ui.components.subjectColorForIndex
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.UrgentCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
  subjectGroup: SubjectWithLessons,
  activeFilter: SubjectLessonFilter,
  onFilterChange: (SubjectLessonFilter) -> Unit,
  onBack: () -> Unit,
  onOpenFlashcards: () -> Unit,
  onOpenAssistant: () -> Unit,
  onOpenErrorLog: () -> Unit,
  onOpenPhotoSolver: () -> Unit,
  onOpenMockExam: () -> Unit,
  onOpenSubjectVideos: () -> Unit,
  onOpenYouTubeImport: () -> Unit,
  onOpenExamRescue: () -> Unit,
  onOpenPdfReader: (SubjectFileEntity) -> Unit,
  onPlayVideo: (FetchedYouTubeVideo) -> Unit,
  onAddLesson: () -> Unit,
  onBatchAddLessons: () -> Unit,
  onEditSubject: () -> Unit,
  onDeleteSubject: () -> Unit,
  onCycleLessonStatus: (LessonEntity) -> Unit,
  onMarkLessonDone: (Long) -> Unit,
  onTogglePinToday: (LessonEntity) -> Unit,
  onToggleReview: (LessonEntity) -> Unit,
  onToggleChecklistStep: (LessonEntity, ChecklistStep) -> Unit,
  onStartFocus: (LessonWithSubject) -> Unit,
  onEditLesson: (LessonEntity) -> Unit,
  onDeleteLesson: (LessonEntity) -> Unit,
  onDuplicateLesson: (LessonEntity) -> Unit = {},
  onMoveLessonToSubject: (LessonEntity) -> Unit = {},
  onArchiveLesson: (LessonEntity) -> Unit = {},
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var showDeleteConfirm by remember { mutableStateOf(false) }
  var selectedSectionTab by remember { mutableIntStateOf(0) }
  val subject = subjectGroup.subject
  val color = subjectColorForIndex(subject.colorIndex)
  val icon = subjectIconForKey(subject.iconKey)
  val examDays = subject.daysUntilExam()

  val curatedChannels = remember(subject.name) { EducationalCatalog.curatedChannelsForSubject(subject.name) }
  val videoLessons =
    remember(subjectGroup.lessons) {
      subjectGroup.lessons.filter {
        !it.isArchived && (YouTubePlaylistHelper.extractYouTubeVideoId(it.resourceUrl) != null || it.resourceUrl.contains("http"))
      }
    }

  val visibleLessons =
    remember(subjectGroup.lessons, activeFilter) {
      val active = subjectGroup.lessons.filter { !it.isArchived }
      val list =
        when (activeFilter) {
          SubjectLessonFilter.PENDING -> active.filter { it.status != LessonStatus.DONE }
          SubjectLessonFilter.DONE -> active.filter { it.status == LessonStatus.DONE }
          SubjectLessonFilter.REVIEW -> active.filter { it.needsReview }
          SubjectLessonFilter.ALL -> active
        }
      list.sortedWith(
        compareBy<LessonEntity> { if (it.status == LessonStatus.DONE) 1 else 0 }
          .thenByDescending { if (it.isPinnedToday) 1 else 0 }
          .thenByDescending { it.priority.weight }
          .thenBy { it.createdAt }
      )
    }

  if (showDeleteConfirm) {
    DuroosyConfirmDialog(
      title = "حذف مادة ${subject.name}؟",
      message = "سيتم حذف المادة وجميع الدروس والملفات المسجلة بداخلها نهائياً.",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      confirmTestTag = "confirm_delete_subject_btn",
      onConfirm = {
        showDeleteConfirm = false
        onDeleteSubject()
      },
      onDismiss = { showDeleteConfirm = false },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text(subject.name, fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("subject_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          actions = {
            IconButton(onClick = onBatchAddLessons, modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_add_lessons_button")) {
              Icon(Icons.Filled.PlaylistAdd, contentDescription = stringResource(R.string.batch_add_btn))
            }
            IconButton(onClick = onEditSubject, modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_subject_button")) {
              Icon(Icons.Filled.Edit, contentDescription = "تعديل المادة")
            }
            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_subject_button")) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_subject), tint = MaterialTheme.colorScheme.error)
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
      floatingActionButton = {
        FloatingActionButton(
          onClick = onAddLesson,
          containerColor = color,
          contentColor = Color.White,
          modifier = Modifier.testTag("subject_add_lesson_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_lesson))
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
          GlowingGlassCard(
            accentColor = color,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            contentPadding = PaddingValues(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(color, CosmicMagenta))),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(icon, contentDescription = null, tint = Color.White)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("${subjectGroup.doneCount} مُنجز • ${subjectGroup.pendingCount} متراكم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  if (examDays != null && examDays >= 0) {
                    Text(formatExamCountdown(examDays), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (examDays <= 7) UrgentCoral else CosmicCyan)
                  }
                  Text(
                    text = if (subject.targetNote.isNotBlank()) subject.targetNote else "المتبقي: ${formatDurationMinutes(subjectGroup.remainingMinutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              CompletionRing(progress = subjectGroup.progressFraction, ringSize = 64.dp, strokeWidth = 7.dp, activeColor = color) {
                Text("${formatPercent(subjectGroup.progressFraction)}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
              }
            }
          }

          TabRow(selectedTabIndex = selectedSectionTab, containerColor = Color.Transparent) {
            Tab(selected = selectedSectionTab == 0, onClick = { selectedSectionTab = 0 }, text = { Text("الدروس (${subjectGroup.totalCount})") })
            Tab(selected = selectedSectionTab == 1, onClick = { selectedSectionTab = 1 }, text = { Text("شروحات ومنصات") })
            Tab(selected = selectedSectionTab == 2, onClick = { selectedSectionTab = 2 }, text = { Text("الملازم والأدوات") })
          }

          when (selectedSectionTab) {
            0 -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                item {
                  Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubjectLessonFilter.entries.forEach { filter ->
                      val count =
                        when (filter) {
                          SubjectLessonFilter.PENDING -> subjectGroup.pendingCount
                          SubjectLessonFilter.DONE -> subjectGroup.doneCount
                          SubjectLessonFilter.REVIEW -> subjectGroup.reviewCount
                          SubjectLessonFilter.ALL -> subjectGroup.totalCount
                        }
                      FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text("${filter.labelAr} ($count)") },
                        modifier = Modifier.testTag("subject_filter_${filter.name.lowercase()}"),
                      )
                    }
                  }
                }

                if (visibleLessons.isEmpty()) {
                  item {
                    DuroosyEmptyState(
                      icon = Icons.Filled.MenuBook,
                      title =
                        when (activeFilter) {
                          SubjectLessonFilter.PENDING -> "لا توجد دروس متراكمة في ${subject.name}!"
                          SubjectLessonFilter.DONE -> "لم تسجّل دروساً مُنجزة بعد"
                          SubjectLessonFilter.REVIEW -> "لا توجد دروس محددة للمراجعة"
                          SubjectLessonFilter.ALL -> "أضف أول درس في ${subject.name}"
                        },
                      subtitle = "ابدأ بإضافة درس واحد أو استيراد قائمة الدروس دفعة واحدة.",
                      actionLabel = stringResource(R.string.add_lesson_btn),
                      onAction = onAddLesson,
                      actionTestTag = "subject_empty_add_lesson",
                    )
                  }
                } else {
                  items(visibleLessons, key = { it.id }) { lesson ->
                    LessonCard(
                      lesson = lesson,
                      subject = null,
                      onCycleStatus = { onCycleLessonStatus(lesson) },
                      onMarkDone = { onMarkLessonDone(lesson.id) },
                      onTogglePinToday = { onTogglePinToday(lesson) },
                      onToggleReview = { onToggleReview(lesson) },
                      onToggleChecklistStep = { step -> onToggleChecklistStep(lesson, step) },
                      onStartFocus = { onStartFocus(LessonWithSubject(lesson, subject)) },
                      onEdit = { onEditLesson(lesson) },
                      onDelete = { onDeleteLesson(lesson) },
                      onDuplicate = { onDuplicateLesson(lesson) },
                      onMoveToSubject = { onMoveLessonToSubject(lesson) },
                      onArchive = { onArchiveLesson(lesson) },
                      onPlayVideo = onPlayVideo,
                      onOpenSubjectVideos = onOpenSubjectVideos,
                    )
                  }
                }
                item { Spacer(Modifier.height(76.dp)) }
              }
            }

            1 ->
              SubjectVideosTabContent(
                subjectName = subject.name,
                videoLessons = videoLessons,
                curatedChannels = curatedChannels,
                context = context,
                onOpenSubjectVideos = onOpenSubjectVideos,
                onOpenYouTubeImport = onOpenYouTubeImport,
                onPlayVideo = onPlayVideo,
              )

            else ->
              SubjectToolsAndFilesTabContent(
                subjectGroup = subjectGroup,
                onOpenAssistant = onOpenAssistant,
                onOpenFlashcards = onOpenFlashcards,
                onOpenMockExam = onOpenMockExam,
                onOpenErrorLog = onOpenErrorLog,
                onOpenPhotoSolver = onOpenPhotoSolver,
                onOpenExamRescue = onOpenExamRescue,
                onOpenPdfReader = onOpenPdfReader,
              )
          }
        }
      }
    }
  }
}
