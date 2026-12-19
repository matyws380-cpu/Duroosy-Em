package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.DorryExplanationStyle
import com.example.ai.ExtractedStudyPack
import com.example.ai.GeneratedQuizQuestion
import com.example.ai.QuizDifficultyAr
import com.example.data.AiTutorLevel
import com.example.data.PdfToolsHelper
import com.example.data.SubjectFileEntity
import com.example.data.SubjectWithLessons
import com.example.ui.AiAssistantUiState
import com.example.ui.TutorChatMessage
import com.example.ui.components.AiPrivacyNoticeBanner
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.DorryTtsPlayer
import com.example.ui.components.DorryVoiceRecognizer
import com.example.ui.components.DuroosyConfirmDialog
import com.example.ui.components.DuroosyEmptyState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.MarkdownText
import com.example.ui.components.StudioTileItem
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectAssistantScreen(
  subjectGroup: SubjectWithLessons?,
  allSubjects: List<SubjectWithLessons> = emptyList(),
  allFiles: List<SubjectFileEntity> = emptyList(),
  aiState: AiAssistantUiState,
  tutorLevel: AiTutorLevel,
  tutorChatMessages: List<TutorChatMessage>,
  isTutorReplying: Boolean,
  isProcessingFile: Boolean,
  showBackArrow: Boolean = subjectGroup != null,
  onBack: () -> Unit,
  onSetTutorLevel: (AiTutorLevel) -> Unit,
  onAskTutorChat: (subjectName: String, question: String, file: SubjectFileEntity?) -> Unit,
  onClearTutorChat: () -> Unit,
  onOpenPdfReader: (SubjectFileEntity) -> Unit,
  onOpenPhotoSolver: (Long) -> Unit,
  onOpenMockExam: (Long) -> Unit,
  onImportTrimmedPdf: (subjectId: Long, uri: Uri, title: String, startPage: Int, endPage: Int) -> Unit,
  onConvertImagesToPdf: (subjectId: Long, uris: List<Uri>, title: String) -> Unit,
  onDeleteFile: (SubjectFileEntity) -> Unit,
  onExplainFile: (subjectName: String, file: SubjectFileEntity, customQuestion: String?) -> Unit,
  onGenerateQuiz: (subjectName: String, file: SubjectFileEntity, count: Int, difficulty: QuizDifficultyAr) -> Unit,
  onExtractStudyPack: (subjectName: String, file: SubjectFileEntity) -> Unit,
  onExtractFormulaSheet: (subjectName: String, file: SubjectFileEntity) -> Unit,
  onSaveExtractedPack: (subjectId: Long, fileTitle: String, pack: ExtractedStudyPack) -> Unit,
  onSaveQuizMistakes: (subjectId: Long, sourceTitle: String, mistakes: List<Triple<GeneratedQuizQuestion, String, String>>) -> Unit,
  onResetAiState: () -> Unit,
  onShowFeedback: (String) -> Unit,
  tutorErrorMessage: String? = null,
  aiStyleHint: String = "BALANCED",
  aiVoiceSpeed: Float = 1.0f,
  onSetAiStyleHint: (DorryExplanationStyle) -> Unit = {},
  onSaveReplyAsNote: ((subjectId: Long?, title: String, body: String) -> Unit)? = null,
  onDismissTutorError: () -> Unit = {},
) {
  if (showBackArrow) {
    BackHandler(onBack = onBack)
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var activeSubjectId by remember(subjectGroup, allSubjects) {
    mutableStateOf(
      subjectGroup?.subject?.id
        ?: allSubjects.firstOrNull { it.filesCount > 0 }?.subject?.id
        ?: allSubjects.firstOrNull()?.subject?.id
        ?: 0L
    )
  }
  val activeSubject =
    subjectGroup?.subject ?: allSubjects.firstOrNull { it.subject.id == activeSubjectId }?.subject
  val accentColor =
    activeSubject?.let { subjectColorForIndex(it.colorIndex) } ?: CosmicVioletPrimary

  val visibleFiles =
    remember(subjectGroup, allFiles, activeSubjectId) {
      when {
        subjectGroup != null -> subjectGroup.files
        activeSubjectId != 0L -> allFiles.filter { it.subjectId == activeSubjectId }
        else -> allFiles
      }
    }

  var libraryTab by remember { mutableIntStateOf(0) }
  val tabbedFiles =
    remember(visibleFiles, libraryTab) {
      when (libraryTab) {
        1 -> visibleFiles.filter { it.sourceType == "IMAGES_PDF" }
        2 -> visibleFiles.filter { it.lastSummary.isNotBlank() }
        else -> visibleFiles
      }
    }

  var pendingTrimPdf by remember { mutableStateOf<Pair<Uri, PdfToolsHelper.PdfInspection>?>(null) }
  var pendingImages by remember { mutableStateOf<List<Uri>?>(null) }
  var quizTargetFile by remember { mutableStateOf<SubjectFileEntity?>(null) }
  var fileToDelete by remember { mutableStateOf<SubjectFileEntity?>(null) }
  var showClearChatConfirm by remember { mutableStateOf(false) }
  var chatQuestionInput by remember { mutableStateOf("") }
  var expandedCachedSummaryId by remember { mutableStateOf<Long?>(null) }
  var isVoiceListening by remember { mutableStateOf(false) }
  var speakingMessageKey by remember { mutableStateOf<String?>(null) }
  val activeStyle = remember(aiStyleHint, tutorLevel) { DorryExplanationStyle.fromKey(aiStyleHint, tutorLevel) }

  val voiceRecognizer =
    remember(context) {
      DorryVoiceRecognizer(
        context = context,
        onResult = { spoken ->
          chatQuestionInput = if (chatQuestionInput.isBlank()) spoken else "$chatQuestionInput $spoken"
        },
        onListeningChanged = { isVoiceListening = it },
        onError = { msg -> onShowFeedback(msg) },
      )
    }

  val ttsPlayer =
    remember(context) {
      DorryTtsPlayer(
        context = context,
        onSpeakingChanged = { speakingMessageKey = it },
      )
    }

  DisposableEffect(Unit) {
    onDispose {
      voiceRecognizer.stopAndDestroy()
      ttsPlayer.shutdown()
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        voiceRecognizer.startListening("ar-EG")
      } else {
        onShowFeedback("يمكنك الكتابة مباشرة أو السماح بصلاحية الميكروفون لاستخدام الصوت.")
      }
    }

  val pdfPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching { PdfToolsHelper.inspectPdf(context, uri) }
            .onSuccess { inspection ->
              if (inspection.pageCount <= 0) onShowFeedback("الملف لا يحتوي على صفحات صالحة")
              else pendingTrimPdf = uri to inspection
            }
            .onFailure { err -> onShowFeedback(err.localizedMessage ?: "تعذر قراءة ملف PDF") }
        }
      }
    }

  val imagePickerLauncher =
    rememberLauncherForActivityResult(
      ActivityResultContracts.PickMultipleVisualMedia(PdfToolsHelper.MAX_IMAGES_PER_PDF)
    ) { uris ->
      if (uris.isNotEmpty()) pendingImages = uris.take(PdfToolsHelper.MAX_IMAGES_PER_PDF)
    }

  val trimPair = pendingTrimPdf
  if (trimPair != null && activeSubject != null) {
    PdfRangeTrimmerDialog(
      uri = trimPair.first,
      inspection = trimPair.second,
      onDismiss = { pendingTrimPdf = null },
      onConfirmTrim = { title, start, end ->
        onImportTrimmedPdf(activeSubject.id, trimPair.first, title, start, end)
        pendingTrimPdf = null
      },
    )
  }

  val pickedImages = pendingImages
  if (pickedImages != null && activeSubject != null) {
    ImagesToPdfBuilderDialog(
      initialUris = pickedImages,
      onDismiss = { pendingImages = null },
      onConfirmBuild = { uris, title ->
        onConvertImagesToPdf(activeSubject.id, uris, title)
        pendingImages = null
      },
    )
  }

  val targetQuizFile = quizTargetFile
  if (targetQuizFile != null) {
    QuizSetupDialog(
      file = targetQuizFile,
      onDismiss = { quizTargetFile = null },
      onStartQuiz = { count, difficulty ->
        onGenerateQuiz(activeSubject?.name ?: "المادة", targetQuizFile, count, difficulty)
        quizTargetFile = null
      },
    )
  }

  val pendingDeleteFile = fileToDelete
  if (pendingDeleteFile != null) {
    DuroosyConfirmDialog(
      title = "حذف الملزمة؟",
      message = "هل تريد حذف \"${pendingDeleteFile.title}\" وملخصاتها من الجهاز؟",
      confirmLabel = stringResource(R.string.action_delete),
      isDestructive = true,
      confirmTestTag = "confirm_delete_file_button",
      onConfirm = {
        onDeleteFile(pendingDeleteFile)
        fileToDelete = null
      },
      onDismiss = { fileToDelete = null },
    )
  }

  if (showClearChatConfirm) {
    DuroosyConfirmDialog(
      title = "مسح سجل المحادثة؟",
      message = "سيتم حذف جميع الرسائل المحفوظة في هذه المحادثة مع المدرس الذكي.",
      confirmLabel = "مسح المحادثة",
      isDestructive = true,
      confirmTestTag = "confirm_clear_chat_button",
      onConfirm = {
        onClearTutorChat()
        showClearChatConfirm = false
      },
      onDismiss = { showClearChatConfirm = false },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        if (showBackArrow) {
          TopAppBar(
            title = {
              Text(
                text =
                  if (activeSubject != null) "${stringResource(R.string.assistant_title)} • ${activeSubject.name}"
                  else "المساعد الشخصي ومكتبة الملازم",
                fontWeight = FontWeight.ExtraBold,
              )
            },
            navigationIcon = {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("assistant_back_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item { AiPrivacyNoticeBanner() }

          item {
            GlowingGlassCard(accentColor = CosmicVioletPrimary) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                DorryMascot(
                  expression = if (isTutorReplying) DorryExpression.THINKING else DorryExpression.AI_ASSISTANT,
                  size = 66.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = stringResource(R.string.dorry_ai_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Text(
                    text = stringResource(R.string.dorry_ai_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(Modifier.height(10.dp))
              Text("مستوى الشرح:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AiTutorLevel.entries.forEach { lvl ->
                  FilterChip(
                    selected = tutorLevel == lvl,
                    onClick = { onSetTutorLevel(lvl) },
                    label = { Text(lvl.labelAr) },
                  )
                }
              }

              Spacer(Modifier.height(8.dp))
              Text("أسلوب دُرّي:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DorryExplanationStyle.entries.forEach { style ->
                  FilterChip(
                    selected = activeStyle == style,
                    onClick = { onSetAiStyleHint(style) },
                    label = { Text(style.labelAr) },
                  )
                }
              }

              if (subjectGroup == null && allSubjects.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("المادة الحالية:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  allSubjects.forEach { grp ->
                    FilterChip(
                      selected = activeSubjectId == grp.subject.id,
                      onClick = { activeSubjectId = grp.subject.id },
                      label = { Text("${grp.subject.name} (${grp.filesCount})") },
                    )
                  }
                }
              }
            }
          }

          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTileItem(
                  title = "استيراد ملزمة PDF",
                  subtitle = "حتى 50 صفحة",
                  icon = Icons.Filled.PictureAsPdf,
                  gradientColors = listOf(CosmicVioletPrimary, CosmicMagenta),
                  onClick = {
                    if (activeSubject != null) pdfPickerLauncher.launch(arrayOf("application/pdf"))
                    else onShowFeedback("أضف مادة أولاً لاستيراد الملفات")
                  },
                  testTag = "pick_pdf_button",
                  modifier = Modifier.weight(1f),
                )
                StudioTileItem(
                  title = "تحويل صور لـ PDF",
                  subtitle = "حتى 10 صفحات",
                  icon = Icons.Filled.Image,
                  gradientColors = listOf(CosmicCyan, CosmicEmerald),
                  onClick = {
                    if (activeSubject != null) {
                      imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    } else onShowFeedback("أضف مادة أولاً")
                  },
                  testTag = "pick_images_button",
                  modifier = Modifier.weight(1f),
                )
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTileItem(
                  title = "حل مسألة بالصورة",
                  subtitle = "تصحيح خطوة بخطوة",
                  icon = Icons.Filled.CameraAlt,
                  gradientColors = listOf(CosmicGold, UrgentCoral),
                  onClick = {
                    val sid = activeSubject?.id ?: 0L
                    if (sid > 0L) onOpenPhotoSolver(sid) else onShowFeedback("أضف مادة أولاً")
                  },
                  modifier = Modifier.weight(1f),
                )
                StudioTileItem(
                  title = "إنشاء امتحان",
                  subtitle = "بروفة بمؤقت وتصحيح",
                  icon = Icons.Filled.Quiz,
                  gradientColors = listOf(CosmicEmerald, CosmicVioletPrimary),
                  onClick = {
                    val sid = activeSubject?.id ?: 0L
                    if (sid > 0L) onOpenMockExam(sid) else onShowFeedback("أضف مادة أولاً")
                  },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          item {
            GlowingGlassCard(accentColor = CosmicCyan) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("محادثة دُرّي AI (${tutorChatMessages.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (tutorChatMessages.isNotEmpty()) {
                  TextButton(onClick = { showClearChatConfirm = true }) { Text("مسح المحادثة") }
                }
              }

              if (tutorChatMessages.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = "اسأل بالمصري أو الفصحى أو English — حتى لو سؤال قصير زي «ليه؟» أو «اديني مثال»، دُرّي فاكر السياق!",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              tutorChatMessages.forEach { msg ->
                Spacer(Modifier.height(8.dp))
                val msgKey = "msg_${msg.id}"
                val isSpeakingThis = speakingMessageKey == msgKey
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color =
                    if (msg.isFromStudent) CosmicVioletPrimary.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = if (msg.isFromStudent) "أنت" else "دُرّي AI • ${activeStyle.labelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.isFromStudent) CosmicCyan else CosmicGold,
                        fontWeight = FontWeight.Bold,
                      )
                      if (!msg.isFromStudent && msg.text.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          IconButton(
                            onClick = {
                              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                              cm?.setPrimaryClip(ClipData.newPlainText("Dorry AI", msg.text))
                              onShowFeedback("تم نسخ إجابة دُرّي")
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الإجابة", modifier = Modifier.size(16.dp))
                          }
                          IconButton(
                            onClick = {
                              if (isSpeakingThis) ttsPlayer.stop()
                              else ttsPlayer.speak(msgKey, msg.text, speechRate = aiVoiceSpeed)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(
                              imageVector = if (isSpeakingThis) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                              contentDescription = stringResource(R.string.cd_voice_output),
                              tint = if (isSpeakingThis) CosmicGold else MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                          if (onSaveReplyAsNote != null) {
                            IconButton(
                              onClick = {
                                onSaveReplyAsNote(
                                  activeSubject?.id,
                                  "ملخص من دُرّي (${activeSubject?.name ?: "عام"})",
                                  msg.text,
                                )
                              },
                              modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                              Icon(Icons.Filled.BookmarkAdd, contentDescription = "حفظ كملاحظة", modifier = Modifier.size(18.dp))
                            }
                          }
                        }
                      }
                    }
                    if (msg.isFromStudent) {
                      Text(text = msg.text, style = MaterialTheme.typography.bodySmall)
                    } else {
                      MarkdownText(text = msg.text)
                    }
                  }
                }
              }

              if (!tutorErrorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = UrgentCoral.copy(alpha = 0.14f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = tutorErrorMessage,
                      style = MaterialTheme.typography.bodySmall,
                      color = UrgentCoral,
                      modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissTutorError) { Text("إخفاء") }
                  }
                }
              }

              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf("بسّطها أكثر", "اديني مثال عملي", "لخّصها في نقاط", "اختبرني سريعاً").forEach { quick ->
                  Surface(
                    onClick = {
                      if (!isTutorReplying) {
                        onAskTutorChat(activeSubject?.name ?: "المذاكرة العامة", quick, visibleFiles.firstOrNull())
                      }
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text(
                      text = quick,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                  }
                }
              }

              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedTextField(
                  value = chatQuestionInput,
                  onValueChange = { chatQuestionInput = it },
                  placeholder = { Text(if (isVoiceListening) "جاري الاستماع..." else "اكتب سؤالك لدُرّي...") },
                  maxLines = 3,
                  modifier = Modifier.weight(1f).testTag("tutor_chat_input"),
                )
                IconButton(
                  onClick = {
                    if (isVoiceListening) {
                      voiceRecognizer.stopListening()
                    } else {
                      val granted =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                          PackageManager.PERMISSION_GRANTED
                      if (granted) voiceRecognizer.startListening("ar-EG")
                      else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                  },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("tutor_voice_button"),
                ) {
                  Icon(
                    imageVector = if (isVoiceListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = stringResource(R.string.cd_voice_input),
                    tint = if (isVoiceListening) UrgentCoral else CosmicGold,
                  )
                }
                IconButton(
                  onClick = {
                    val q = chatQuestionInput.trim()
                    if (q.isNotEmpty()) {
                      chatQuestionInput = ""
                      onAskTutorChat(
                        activeSubject?.name ?: "المذاكرة العامة",
                        q,
                        visibleFiles.firstOrNull(),
                      )
                    }
                  },
                  enabled = chatQuestionInput.isNotBlank() && !isTutorReplying,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("tutor_chat_send"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = CosmicCyan)
                }
              }
            }
          }

          if (isProcessingFile) {
            item {
              GlowingGlassCard {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text("جاري تجهيز ملف PDF وحفظه...", style = MaterialTheme.typography.labelMedium, color = CosmicCyan)
              }
            }
          }

          if (aiState !is AiAssistantUiState.Idle) {
            item {
              AnimatedContent(
                targetState = aiState,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "ai_panel_anim",
              ) { state ->
                AiStatePanelCard(
                  state = state,
                  allFiles = allFiles,
                  activeSubjectId = activeSubject?.id,
                  activeSubjectName = activeSubject?.name ?: "المادة",
                  accentColor = accentColor,
                  onExplainFile = onExplainFile,
                  onSaveExtractedPack = onSaveExtractedPack,
                  onSaveQuizMistakes = onSaveQuizMistakes,
                  onResetAiState = onResetAiState,
                )
              }
            }
          }

          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null, tint = CosmicCyan)
                Text(
                  text = "مكتبة الملازم والملفات (${visibleFiles.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              TabRow(selectedTabIndex = libraryTab, containerColor = Color.Transparent) {
                Tab(selected = libraryTab == 0, onClick = { libraryTab = 0 }, text = { Text("ملازم (${visibleFiles.size})") })
                Tab(selected = libraryTab == 1, onClick = { libraryTab = 1 }, text = { Text("صور → PDF") })
                Tab(selected = libraryTab == 2, onClick = { libraryTab = 2 }, text = { Text("بها ملخص") })
              }
            }
          }

          if (tabbedFiles.isEmpty()) {
            item {
              DuroosyEmptyState(
                icon = Icons.Filled.Description,
                title = "لا توجد ملفات في هذا القسم حالياً",
                subtitle = "استورد ملف PDF أو حوّل صور الملازم لفتحه في القارئ الداخلي أو تلخيصه.",
                actionLabel = if (activeSubject != null) "استيراد ملف PDF" else null,
                onAction =
                  if (activeSubject != null) {
                    { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
                  } else null,
              )
            }
          } else {
            itemsIndexed(tabbedFiles, key = { _, f -> f.id }) { _, file ->
              val fileSubjName =
                allSubjects.firstOrNull { it.subject.id == file.subjectId }?.subject?.name
                  ?: activeSubject?.name
                  ?: "المادة"
              SubjectFileCard(
                file = file,
                accentColor = accentColor,
                showCachedSummary = expandedCachedSummaryId == file.id,
                onOpenPdfReader = { onOpenPdfReader(file) },
                onToggleCachedSummary = {
                  expandedCachedSummaryId = if (expandedCachedSummaryId == file.id) null else file.id
                },
                onExplain = { onExplainFile(fileSubjName, file, null) },
                onQuiz = { quizTargetFile = file },
                onExtract = { onExtractStudyPack(fileSubjName, file) },
                onFormulaSheet = { onExtractFormulaSheet(fileSubjName, file) },
                onDelete = { fileToDelete = file },
              )
            }
          }
        }
      }
    }
  }
}
