package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChecklistStep
import com.example.data.FetchedYouTubeVideo
import com.example.data.LessonEntity
import com.example.data.LessonPriority
import com.example.data.LessonWithSubject
import com.example.ui.StudyUiState
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.LessonCard
import com.example.ui.components.formatDurationMinutes

@Composable
fun BacklogScreen(
  uiState: StudyUiState,
  onSearchQueryChange: (String) -> Unit,
  onSelectSubjectFilter: (Long?) -> Unit,
  onSelectPriorityFilter: (LessonPriority?) -> Unit,
  onToggleReviewOnly: () -> Unit,
  onCycleStatus: (LessonEntity) -> Unit,
  onMarkDone: (LessonEntity) -> Unit,
  onTogglePinToday: (LessonEntity) -> Unit,
  onToggleReview: (LessonEntity) -> Unit,
  onToggleChecklistStep: (LessonEntity, ChecklistStep) -> Unit,
  onStartFocus: (LessonWithSubject) -> Unit,
  onEditLesson: (LessonEntity) -> Unit,
  onDeleteLesson: (LessonEntity) -> Unit,
  onDuplicateLesson: (LessonEntity) -> Unit = {},
  onMoveLessonToSubject: (LessonEntity) -> Unit = {},
  onArchiveLesson: (LessonEntity) -> Unit = {},
  onAddLessonClick: () -> Unit,
  onOpenExamRescue: () -> Unit,
  onPlayVideo: (FetchedYouTubeVideo) -> Unit,
  onOpenSubjectVideos: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered =
    remember(
      uiState.pendingLessons,
      uiState.backlogSearchQuery,
      uiState.backlogSubjectFilterId,
      uiState.backlogPriorityFilter,
      uiState.backlogReviewOnly,
    ) {
      val query = uiState.backlogSearchQuery.trim()
      uiState.pendingLessons.filter { item ->
        val matchesSubject =
          uiState.backlogSubjectFilterId == null || item.subject.id == uiState.backlogSubjectFilterId
        val matchesPriority =
          uiState.backlogPriorityFilter == null || item.lesson.priority == uiState.backlogPriorityFilter
        val matchesReview = !uiState.backlogReviewOnly || item.lesson.needsReview
        val matchesQuery =
          query.isEmpty() ||
            item.lesson.title.contains(query, ignoreCase = true) ||
            item.lesson.notes.contains(query, ignoreCase = true) ||
            item.subject.name.contains(query, ignoreCase = true)
        matchesSubject && matchesPriority && matchesReview && matchesQuery
      }
    }

  val totalFilteredMinutes = filtered.sumOf { it.lesson.estimatedMinutes }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedTextField(
          value = uiState.backlogSearchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text(stringResource(R.string.search_backlog_hint)) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.backlogSearchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth().testTag("backlog_search_input"),
        )
      }

      item {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = uiState.backlogSubjectFilterId == null,
            onClick = { onSelectSubjectFilter(null) },
            label = { Text(stringResource(R.string.filter_all)) },
          )
          uiState.subjects.forEach { group ->
            FilterChip(
              selected = uiState.backlogSubjectFilterId == group.subject.id,
              onClick = {
                onSelectSubjectFilter(
                  if (uiState.backlogSubjectFilterId == group.subject.id) null else group.subject.id
                )
              },
              label = { Text(group.subject.name) },
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = uiState.backlogReviewOnly,
            onClick = onToggleReviewOnly,
            label = { Text("للمراجعة (${uiState.needsReviewCount})") },
            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
          LessonPriority.entries.forEach { priority ->
            FilterChip(
              selected = uiState.backlogPriorityFilter == priority,
              onClick = {
                onSelectPriorityFilter(
                  if (uiState.backlogPriorityFilter == priority) null else priority
                )
              },
              label = { Text(priority.labelAr) },
            )
          }
        }
      }

      item {
        GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("الدروس المتبقية (${filtered.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "إجمالي الوقت المتوقع: ${formatDurationMinutes(totalFilteredMinutes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (filtered.isNotEmpty()) {
              OutlinedButton(
                onClick = onOpenExamRescue,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("backlog_exam_rescue_btn"),
              ) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("خطة إنقاذ")
              }
            }
          }
        }
      }

      if (filtered.isEmpty()) {
        item {
          DuroosyEmptyState(
            icon = Icons.Filled.Bookmark,
            title = stringResource(R.string.empty_backlog_title),
            subtitle = stringResource(R.string.empty_backlog_desc),
            actionLabel = if (uiState.subjects.isNotEmpty()) stringResource(R.string.add_lesson_btn) else null,
            onAction = if (uiState.subjects.isNotEmpty()) onAddLessonClick else null,
            actionTestTag = "backlog_empty_add_lesson",
          )
        }
      } else {
        items(filtered, key = { it.lesson.id }) { item ->
          LessonCard(
            lesson = item.lesson,
            subject = item.subject,
            onCycleStatus = { onCycleStatus(item.lesson) },
            onMarkDone = { onMarkDone(item.lesson) },
            onTogglePinToday = { onTogglePinToday(item.lesson) },
            onToggleReview = { onToggleReview(item.lesson) },
            onToggleChecklistStep = { step -> onToggleChecklistStep(item.lesson, step) },
            onStartFocus = { onStartFocus(item) },
            onEdit = { onEditLesson(item.lesson) },
            onDelete = { onDeleteLesson(item.lesson) },
            onDuplicate = { onDuplicateLesson(item.lesson) },
            onMoveToSubject = { onMoveLessonToSubject(item.lesson) },
            onArchive = { onArchiveLesson(item.lesson) },
            onPlayVideo = onPlayVideo,
            onOpenSubjectVideos = { onOpenSubjectVideos(item.subject.id) },
          )
        }
      }
    }
  }
}
