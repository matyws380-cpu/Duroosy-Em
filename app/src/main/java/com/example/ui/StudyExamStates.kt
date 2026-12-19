package com.example.ui

import com.example.ai.EssayGradeFeedback
import com.example.ai.ExamQuestionMode
import com.example.ai.MockExamQuestion
import com.example.ai.QuizDifficultyAr
import com.example.data.FetchedYouTubeVideo

sealed interface PhotoSolverUiState {
  data object Idle : PhotoSolverUiState
  data class Loading(val statusText: String) : PhotoSolverUiState
  data class Streaming(val text: String, val checkMySolution: Boolean) : PhotoSolverUiState
  data class Success(val text: String, val checkMySolution: Boolean) : PhotoSolverUiState
  data class Error(val message: String) : PhotoSolverUiState
}

sealed interface MockExamUiState {
  data object Setup : MockExamUiState
  data class Loading(val statusText: String) : MockExamUiState
  data class Active(
    val subjectId: Long = 0L,
    val examTitle: String,
    val mode: ExamQuestionMode,
    val difficulty: QuizDifficultyAr,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val durationMinutes: Int = totalSeconds / 60,
    val questions: List<MockExamQuestion>,
    val mcqSelections: List<Int?> = List(questions.size) { null },
    val essayTexts: List<String> = List(questions.size) { "" },
  ) : MockExamUiState
  data class Grading(val statusText: String) : MockExamUiState
  data class Finished(
    val subjectId: Long = 0L,
    val examTitle: String,
    val questions: List<MockExamQuestion>,
    val mcqSelections: List<Int?>,
    val essayTexts: List<String>,
    val essayGrades: Map<Int, EssayGradeFeedback>,
    val scorePercent: Int,
  ) : MockExamUiState
  data class Error(val message: String) : MockExamUiState
}

sealed interface YouTubeImportUiState {
  data object Idle : YouTubeImportUiState
  data object Loading : YouTubeImportUiState
  data class Ready(val videos: List<FetchedYouTubeVideo>) : YouTubeImportUiState
  data class Error(val message: String) : YouTubeImportUiState
}

data class TutorChatMessage(
  val id: Long,
  val isFromStudent: Boolean,
  val text: String,
  val fileTitle: String? = null,
)

sealed interface PageAiExplanationState {
  data object Idle : PageAiExplanationState
  data class Loading(val pageNumber: Int) : PageAiExplanationState
  data class Streaming(val pageNumber: Int, val text: String) : PageAiExplanationState
  data class Success(val pageNumber: Int, val text: String) : PageAiExplanationState
  data class Error(val pageNumber: Int, val message: String) : PageAiExplanationState
}
