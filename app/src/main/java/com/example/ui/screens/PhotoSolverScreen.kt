package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SubjectWithLessons
import com.example.ui.PhotoSolverUiState
import com.example.ui.components.AnimatedAiStudioLoader
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.UrgentCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSolverScreen(
  subjectGroup: SubjectWithLessons,
  photoSolverState: PhotoSolverUiState,
  onBack: () -> Unit,
  onAnalyzePhoto: (imageUri: Uri, checkMySolution: Boolean, studentNote: String) -> Unit,
  onSaveToErrorLog: (questionHint: String, solutionText: String) -> Unit,
  onResetState: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val subject = subjectGroup.subject
  val accentColor = subjectColorForIndex(subject.colorIndex)

  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var checkMySolution by remember { mutableStateOf(false) }
  var studentNote by remember { mutableStateOf("") }
  var savedToErrorLog by remember(photoSolverState) { mutableStateOf(false) }

  val imagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        selectedImageUri = uri
        onResetState()
      }
    }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("مصحح المسائل بالصورة • ${subject.name}", fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("photo_solver_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            GlowingGlassCard(accentColor = accentColor) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Surface(shape = RoundedCornerShape(12.dp), color = accentColor.copy(alpha = 0.16f)) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = accentColor, modifier = Modifier.padding(10.dp).size(22.dp))
                  }
                  Column {
                    Text("صوّر المسألة أو خطوات حلك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      text = "اختَر صورة من كتاب أو كراسة لتصحيح حلك أو شرح الحل خطوة بخطوة",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (selectedImageUri != null) {
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                  ) {
                    AsyncImage(
                      model = selectedImageUri,
                      contentDescription = "صورة المسألة المحددة",
                      contentScale = ContentScale.Fit,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }

                OutlinedButton(
                  onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().testTag("pick_solver_image_button"),
                ) {
                  Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = accentColor)
                  Spacer(Modifier.width(8.dp))
                  Text(if (selectedImageUri == null) "اختيار صورة من الاستوديو" else "تغيير الصورة", color = accentColor, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(
                    selected = !checkMySolution,
                    onClick = { checkMySolution = false },
                    label = { Text("حلّها خطوة بخطوة") },
                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).testTag("mode_solve_step"),
                  )
                  FilterChip(
                    selected = checkMySolution,
                    onClick = { checkMySolution = true },
                    label = { Text("صحّح حلي") },
                    leadingIcon = { Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).testTag("mode_check_solution"),
                  )
                }

                OutlinedTextField(
                  value = studentNote,
                  onValueChange = { studentNote = it },
                  label = { Text("ملاحظة أو عنوان المسألة (اختياري)") },
                  placeholder = { Text("مثال: تمرين النهايات ص 45 أو أين أخطأت؟") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )

                val isLoading = photoSolverState is PhotoSolverUiState.Loading || photoSolverState is PhotoSolverUiState.Streaming

                CosmicGradientButton(
                  text = if (checkMySolution) "فحص وتصحيح الحل" else "شرح وحل المسألة",
                  icon = Icons.Filled.AutoAwesome,
                  enabled = selectedImageUri != null && !isLoading,
                  colors = listOf(CosmicVioletPrimary, CosmicMagenta),
                  onClick = { selectedImageUri?.let { uri -> onAnalyzePhoto(uri, checkMySolution, studentNote) } },
                  modifier = Modifier.fillMaxWidth().testTag("analyze_photo_button"),
                )
              }
            }
          }

          if (photoSolverState !is PhotoSolverUiState.Idle) {
            item {
              AnimatedContent(
                targetState = photoSolverState,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "photo_solver_state_anim",
              ) { state ->
                when (state) {
                  is PhotoSolverUiState.Loading -> {
                    GlowingGlassCard {
                      AnimatedAiStudioLoader(
                        statusText = state.statusText,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }

                  is PhotoSolverUiState.Streaming,
                  is PhotoSolverUiState.Success -> {
                    val text = if (state is PhotoSolverUiState.Streaming) state.text else (state as PhotoSolverUiState.Success).text
                    val isCheckedMode = if (state is PhotoSolverUiState.Streaming) state.checkMySolution else (state as PhotoSolverUiState.Success).checkMySolution
                    val isStreaming = state is PhotoSolverUiState.Streaming

                    GlowingGlassCard(accentColor = if (isCheckedMode) accentColor else DoneEmerald) {
                      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          Icon(
                            imageVector = if (isCheckedMode) Icons.Filled.FactCheck else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isCheckedMode) accentColor else DoneEmerald,
                          )
                          Text(
                            text = if (isCheckedMode) "تقرير تصحيح الحل" else "الحل المفصل خطوة بخطوة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        if (isStreaming) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = accentColor)
                        Text(text = text, style = MaterialTheme.typography.bodyMedium)

                        if (!isStreaming) {
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                              onClick = {
                                onSaveToErrorLog(studentNote, text)
                                savedToErrorLog = true
                              },
                              enabled = !savedToErrorLog,
                              shape = RoundedCornerShape(12.dp),
                              modifier = Modifier.weight(1f).testTag("save_photo_error_button"),
                            ) {
                              Icon(Icons.Filled.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                              Spacer(Modifier.width(6.dp))
                              Text(if (savedToErrorLog) "تم الحفظ ✓" else "احفظ في دفتر أخطائي", maxLines = 1)
                            }
                            OutlinedButton(
                              onClick = {
                                selectedImageUri = null
                                studentNote = ""
                                onResetState()
                              },
                              shape = RoundedCornerShape(12.dp),
                            ) {
                              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                              Spacer(Modifier.width(4.dp))
                              Text("جديدة")
                            }
                          }
                        }
                      }
                    }
                  }

                  is PhotoSolverUiState.Error -> {
                    GlowingGlassCard(accentColor = UrgentCoral) {
                      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تعذر تحليل الصورة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = UrgentCoral)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = UrgentCoral)
                      }
                    }
                  }

                  PhotoSolverUiState.Idle -> Unit
                }
              }
            }
          }

          item { Spacer(Modifier.height(40.dp)) }
        }
      }
    }
  }
}
