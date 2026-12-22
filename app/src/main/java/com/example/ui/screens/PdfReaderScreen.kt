package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PdfBookmarkEntity
import com.example.data.SubjectFileEntity
import com.example.ui.PageAiExplanationState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DuroosyErrorState
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
  file: SubjectFileEntity,
  subjectName: String = "",
  bookmark: PdfBookmarkEntity? = null,
  pageAiState: PageAiExplanationState = PageAiExplanationState.Idle,
  onSaveBookmark: (PdfBookmarkEntity) -> Unit = {},
  onExplainPageBitmap: (pageNumber1Based: Int, bitmap: Bitmap, customQuestion: String?) -> Unit = { _, _, _ -> },
  onResetPageAi: () -> Unit = {},
  onBack: () -> Unit,
  onAskTutorOnPage: ((file: SubjectFileEntity, pageNumber1Based: Int) -> Unit)? = null,
  allowBookmarksOverride: Boolean = false,
  initialPageOverride1Based: Int? = null,
) {
  BackHandler(onBack = onBack)

  var restoredInitialPage by remember(file.id, initialPageOverride1Based) { mutableStateOf(false) }
  var currentPage by remember(file.id, initialPageOverride1Based) {
    val start0 = initialPageOverride1Based?.let { (it - 1).coerceAtLeast(0) } ?: (bookmark?.lastPage ?: 0).coerceAtLeast(0)
    mutableIntStateOf(start0)
  }
  var totalPages by remember(file.id) { mutableIntStateOf(max(1, file.pageCount)) }
  var pageBitmap by remember(file.id) { mutableStateOf<Bitmap?>(null) }
  var isLoading by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var showJumpDialog by remember { mutableStateOf(false) }
  var showNoteDialog by remember { mutableStateOf(false) }
  var showAiSheet by remember { mutableStateOf(false) }
  var nightMode by remember { mutableStateOf(false) }
  var fullscreen by remember { mutableStateOf(false) }
  val canBookmark = file.id > 0L || allowBookmarksOverride

  val nightInvertFilter =
    remember {
      ColorFilter.colorMatrix(
        ColorMatrix(
          floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    }

  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  val transformState =
    rememberTransformableState { zoomChange, panChange, _ ->
      val newScale = (scale * zoomChange).coerceIn(1f, 3.5f)
      scale = newScale
      offset = if (newScale > 1f) offset + panChange else Offset.Zero
    }

  val bookmarkedPages =
    remember(bookmark?.bookmarkedPagesCsv) {
      bookmark?.bookmarkedPagesCsv.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.sorted()
    }
  val notesMap =
    remember(bookmark?.pageNotesJson) {
      parsePageNotesJson(bookmark?.pageNotesJson.orEmpty())
    }
  val currentPage1 = currentPage + 1
  val isCurrentBookmarked = bookmarkedPages.contains(currentPage1)
  val currentPageNote = notesMap[currentPage1].orEmpty()

  LaunchedEffect(file.id, bookmark?.lastPage, initialPageOverride1Based) {
    if (!restoredInitialPage && initialPageOverride1Based == null && bookmark != null) {
      currentPage = bookmark.lastPage.coerceIn(0, max(0, totalPages - 1))
      restoredInitialPage = true
    } else if (initialPageOverride1Based != null && !restoredInitialPage) {
      restoredInitialPage = true
    }
  }

  LaunchedEffect(file.filePath, currentPage) {
    isLoading = true
    errorMsg = null
    scale = 1f
    offset = Offset.Zero
    val result =
      withContext(Dispatchers.IO) {
        runCatching {
          val localFile = File(file.filePath)
          require(localFile.exists()) { "ملف PDF غير موجود على الجهاز" }
          ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
              val count = renderer.pageCount
              require(count > 0) { "الملف فارغ" }
              val safeIdx = currentPage.coerceIn(0, count - 1)
              renderer.openPage(safeIdx).use { page ->
                val targetW = 1280
                val ratio = page.height.toFloat() / max(1, page.width).toFloat()
                val targetH = (targetW * ratio).roundToInt().coerceAtLeast(300)
                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(AndroidColor.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                Triple(bmp, count, safeIdx)
              }
            }
          }
        }
      }
    isLoading = false
    result
      .onSuccess { (bmp, count, idx) ->
        pageBitmap = bmp
        totalPages = count
        currentPage = idx
        if (canBookmark) {
          onSaveBookmark(
            (bookmark ?: PdfBookmarkEntity(fileId = file.id)).copy(
              fileId = file.id,
              lastPage = idx,
              updatedAt = System.currentTimeMillis(),
            )
          )
        }
      }
      .onFailure { e ->
        errorMsg = e.localizedMessage ?: "تعذر عرض هذه الصفحة"
      }
  }

  if (showJumpDialog) {
    PdfJumpToPageDialog(
      totalPages = totalPages,
      currentPage1Based = currentPage1,
      onJump = { page1 ->
        currentPage = (page1 - 1).coerceIn(0, totalPages - 1)
        showJumpDialog = false
      },
      onDismiss = { showJumpDialog = false },
    )
  }

  if (showNoteDialog) {
    PdfPageNoteDialog(
      page1Based = currentPage1,
      initialNote = currentPageNote,
      onSaveNote = { newNote ->
        val updated = notesMap.toMutableMap()
        if (newNote.isBlank()) updated.remove(currentPage1) else updated[currentPage1] = newNote
        onSaveBookmark(
          (bookmark ?: PdfBookmarkEntity(fileId = file.id)).copy(
            fileId = file.id,
            lastPage = currentPage,
            pageNotesJson = encodePageNotesJson(updated),
            updatedAt = System.currentTimeMillis(),
          )
        )
        showNoteDialog = false
      },
      onDismiss = { showNoteDialog = false },
    )
  }

  val triggerExplainPage: (String?) -> Unit = { customQ ->
    val bmp = pageBitmap
    if (bmp != null) {
      onExplainPageBitmap(currentPage1, bmp, customQ)
    } else {
      onAskTutorOnPage?.invoke(file, currentPage1)
    }
  }

  CosmicBackground {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWideLayout = maxWidth >= 760.dp

      if (showAiSheet && !isWideLayout) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
          onDismissRequest = {
            showAiSheet = false
            onResetPageAi()
          },
          sheetState = sheetState,
        ) {
          PdfReaderAiPanel(
            pageNumber1Based = currentPage1,
            pageAiState = pageAiState,
            onAskPage = triggerExplainPage,
            onClosePanel = {
              showAiSheet = false
              onResetPageAi()
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
        }
      }

      Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
          if (!fullscreen) TopAppBar(
            title = {
              Column {
                Text(file.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Surface(
                  onClick = { showJumpDialog = true },
                  color = Color.Transparent,
                  modifier = Modifier.testTag("pdf_jump_page_chip"),
                ) {
                  Text(
                    text = "صفحة $currentPage1 من $totalPages • انتقال سريع",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicCyan,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            },
            navigationIcon = {
              IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_reader_back"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
              }
            },
            actions = {
              IconButton(
                onClick = { nightMode = !nightMode },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_night_mode_toggle"),
              ) {
                Icon(
                  imageVector = if (nightMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = if (nightMode) "الوضع النهاري" else "الوضع الليلي",
                  tint = if (nightMode) CosmicGold else MaterialTheme.colorScheme.onBackground,
                )
              }
              IconButton(
                onClick = { fullscreen = !fullscreen },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_fullscreen_toggle"),
              ) {
                Icon(
                  imageVector = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                  contentDescription = if (fullscreen) "إنهاء ملء الشاشة" else "ملء الشاشة",
                )
              }
              if (canBookmark) {
                IconButton(
                  onClick = {
                    val updated = bookmarkedPages.toMutableSet()
                    if (!updated.add(currentPage1)) updated.remove(currentPage1)
                    onSaveBookmark(
                      (bookmark ?: PdfBookmarkEntity(fileId = file.id)).copy(
                        fileId = file.id,
                        lastPage = currentPage,
                        bookmarkedPagesCsv = updated.sorted().joinToString(","),
                        updatedAt = System.currentTimeMillis(),
                      )
                    )
                  },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_bookmark_toggle"),
                ) {
                  Icon(
                    imageVector = if (isCurrentBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "إشارة مرجعية",
                    tint = if (isCurrentBookmarked) CosmicGold else MaterialTheme.colorScheme.onBackground,
                  )
                }
                IconButton(
                  onClick = { showNoteDialog = true },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_note_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = "ملاحظة على الصفحة",
                    tint = if (currentPageNote.isNotBlank()) CosmicCyan else MaterialTheme.colorScheme.onBackground,
                  )
                }
              }
              IconButton(
                onClick = {
                  scale = if (scale > 1.2f) 1f else 1.8f
                  if (scale == 1f) offset = Offset.Zero
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = if (scale > 1.2f) Icons.Filled.ZoomOutMap else Icons.Filled.ZoomIn,
                  contentDescription = "تكبير أو إعادة ضبط",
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
        bottomBar = {
          if (!fullscreen)
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (totalPages > 1) {
                Slider(
                  value = currentPage.toFloat(),
                  onValueChange = { currentPage = it.roundToInt().coerceIn(0, totalPages - 1) },
                  valueRange = 0f..(totalPages - 1).toFloat(),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(
                  onClick = { if (currentPage > 0) currentPage-- },
                  enabled = currentPage > 0,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "الصفحة السابقة")
                }
                Button(
                  onClick = {
                    if (!isWideLayout) showAiSheet = true
                    triggerExplainPage(null)
                  },
                  enabled = pageBitmap != null && !isLoading,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).testTag("ask_tutor_on_pdf_page"),
                ) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("اشرح صفحة $currentPage1 بالذكاء", fontWeight = FontWeight.Bold)
                }
                IconButton(
                  onClick = { if (currentPage < totalPages - 1) currentPage++ },
                  enabled = currentPage < totalPages - 1,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "الصفحة التالية")
                }
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier.fillMaxSize().padding(innerPadding).padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(
            modifier = Modifier.weight(1.3f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (bookmarkedPages.isNotEmpty() || currentPageNote.isNotBlank()) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                bookmarkedPages.forEach { pg ->
                  FilterChip(
                    selected = pg == currentPage1,
                    onClick = { currentPage = (pg - 1).coerceIn(0, totalPages - 1) },
                    label = { Text("★ ص $pg") },
                  )
                }
                if (currentPageNote.isNotBlank()) {
                  FilterChip(
                    selected = true,
                    onClick = { showNoteDialog = true },
                    label = { Text("ملحوظة: $currentPageNote", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  )
                }
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              when {
                isLoading -> CircularProgressIndicator()
                errorMsg != null -> {
                  DuroosyErrorState(
                    title = "تعذر فتح الصفحة",
                    message = errorMsg.orEmpty(),
                    modifier = Modifier.widthIn(max = 500.dp),
                  )
                }
                pageBitmap != null -> {
                  val bmp = pageBitmap!!
                  Box(
                    modifier =
                      Modifier.widthIn(max = if (fullscreen) 1200.dp else 760.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(if (fullscreen) 8.dp else 16.dp))
                        .background(if (nightMode) Color(0xFF0E1117) else Color.White)
                        .transformable(state = transformState)
                        .pointerInput(Unit) {
                          detectTapGestures(
                            onTap = { fullscreen = !fullscreen },
                            onDoubleTap = {
                              scale = if (scale > 1.2f) 1f else 2f
                              offset = Offset.Zero
                            }
                          )
                        },
                    contentAlignment = Alignment.Center,
                  ) {
                    Image(
                      bitmap = bmp.asImageBitmap(),
                      contentDescription = "صفحة $currentPage1",
                      contentScale = ContentScale.Fit,
                      colorFilter = if (nightMode) nightInvertFilter else null,
                      modifier =
                        Modifier.fillMaxSize().graphicsLayer(
                          scaleX = scale,
                          scaleY = scale,
                          translationX = offset.x,
                          translationY = offset.y,
                        ),
                    )
                  }
                }
              }
            }
          }

          if (isWideLayout && !fullscreen) {
            GlowingGlassCard(
              accentColor = CosmicCyan,
              modifier = Modifier.weight(0.9f).fillMaxHeight(),
              contentPadding = PaddingValues(16.dp),
            ) {
              PdfReaderAiPanel(
                pageNumber1Based = currentPage1,
                pageAiState = pageAiState,
                onAskPage = triggerExplainPage,
              )
            }
          }
        }
      }
    }
  }
}

private fun parsePageNotesJson(raw: String): Map<Int, String> {
  if (raw.isBlank()) return emptyMap()
  return runCatching {
    val obj = JSONObject(raw)
    buildMap {
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val p = k.toIntOrNull() ?: continue
        val v = obj.optString(k)
        if (v.isNotBlank()) put(p, v)
      }
    }
  }.getOrDefault(emptyMap())
}

private fun encodePageNotesJson(map: Map<Int, String>): String {
  val obj = JSONObject()
  map.forEach { (page, note) ->
    if (note.isNotBlank()) obj.put(page.toString(), note)
  }
  return obj.toString()
}
