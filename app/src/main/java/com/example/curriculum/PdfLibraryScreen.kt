package com.example.curriculum

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfLibraryScreen(
  initialSubjectId: String? = null,
  onOpenDownloadedPdf: (asset: CurriculumPdfAsset, localPath: String, sizeBytes: Long) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var catalog by remember { mutableStateOf<CurriculumCatalogPayload?>(null) }
  var selectedSubjectId by remember(initialSubjectId) { mutableStateOf(initialSubjectId) }
  var selectedDocType by remember { mutableStateOf<PdfDocumentType?>(null) }
  var pendingDeleteAsset by remember { mutableStateOf<CurriculumPdfAsset?>(null) }
  var storageUsed by remember { mutableStateOf(0L) }
  var storageFree by remember { mutableStateOf(0L) }
  var statusBanner by remember { mutableStateOf<String?>(null) }

  val downloadStates by PdfLibraryManager.states.collectAsStateWithLifecycle()

  fun refreshStorageAndStates(loaded: CurriculumCatalogPayload) {
    PdfLibraryManager.refreshAssetStates(context, loaded.allPdfAssets)
    storageUsed = PdfLibraryManager.totalDownloadedBytes(context)
    storageFree = PdfLibraryManager.availableStorageBytes(context)
  }

  LaunchedEffect(Unit) {
    val loaded = CurriculumRepository.loadCatalog(context)
    catalog = loaded
    refreshStorageAndStates(loaded)
  }

  val pendingDelete = pendingDeleteAsset
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteAsset = null },
      title = { Text("حذف النسخة المحمّلة؟", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "سيتم حذف الملف المحلي لـ «${pendingDelete.title}» من ذاكرة التطبيق فقط. يمكنك إعادة تحميله أو فتح البوابة الرسمية في أي وقت."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            PdfLibraryManager.deleteDownloadedPdf(context, pendingDelete.assetId)
            catalog?.let { refreshStorageAndStates(it) }
            statusBanner = "تم حذف الملف المحلي بنجاح"
            pendingDeleteAsset = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = UrgentCoral, contentColor = Color.White),
          modifier = Modifier.testTag("pdf_confirm_delete_button"),
        ) {
          Text("حذف")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteAsset = null }) {
          Text("إلغاء")
        }
      },
    )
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
              Text("الكتب والملفات PDF", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                "مكتبة البكالوريا المصرية 2026–2027",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_library_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            IconButton(
              onClick = { catalog?.let { refreshStorageAndStates(it) } },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_library_refresh"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "تحديث حالة الملفات")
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
      val loaded = catalog
      val filteredAssets =
        remember(loaded, selectedSubjectId, selectedDocType) {
          loaded?.allPdfAssets.orEmpty().filter { asset ->
            (selectedSubjectId == null || asset.subjectId == selectedSubjectId) &&
              (selectedDocType == null || asset.documentType == selectedDocType)
          }
        }
      val subjectTitleById =
        remember(loaded) {
          loaded?.subjects?.associate { it.subjectId to it.titleAr }.orEmpty()
        }

      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Storage & honest source policy summary
        item {
          GlowingGlassCard(
            accentColor = CosmicCyan,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Box(
                modifier = Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(14.dp))
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_study_hero),
                  contentDescription = "مكتبة الكتب والملفات الدراسية",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(
                  modifier =
                    Modifier.fillMaxSize().background(
                      Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.78f))
                      )
                    )
                )
                Column(
                  modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                  Text(
                    "مكتبة دُرُوسي للكتب الرسمية",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                  )
                  Text(
                    "الأغلفة المعروضة أغلفة بديلة من تصميم دُرُوسي لتمييز المواد",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Filled.Storage, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(22.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "مساحة الكتب المحمّلة: ${PdfLibraryManager.formatSizeMb(storageUsed)} • المتاح: ${PdfLibraryManager.formatSizeMb(storageFree)}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  "الروابط المباشرة تُحمَّل داخل التطبيق مع فحص %PDF- وبدون أذونات تخزين عامة. روابط البوابات تُفتح بأمان في المتصفح لاختيار الملف الرسمي.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (statusBanner != null) {
              Spacer(Modifier.height(8.dp))
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = statusBanner.orEmpty(),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
            }
          }
        }

        // Subject filter row
        if (loaded != null) {
          item {
            Row(
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = selectedSubjectId == null,
                onClick = { selectedSubjectId = null },
                label = { Text("كل المواد (${loaded.allPdfAssets.size})") },
              )
              loaded.subjects.forEach { subj ->
                FilterChip(
                  selected = selectedSubjectId == subj.subjectId,
                  onClick = { selectedSubjectId = if (selectedSubjectId == subj.subjectId) null else subj.subjectId },
                  label = { Text(subj.titleAr) },
                )
              }
            }
          }

          // Document type filter row
          item {
            Row(
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = selectedDocType == null,
                onClick = { selectedDocType = null },
                label = { Text("كل الأنواع") },
              )
              PdfDocumentType.entries.forEach { docType ->
                val count = loaded.allPdfAssets.count { it.documentType == docType }
                if (count > 0) {
                  FilterChip(
                    selected = selectedDocType == docType,
                    onClick = { selectedDocType = if (selectedDocType == docType) null else docType },
                    label = { Text("${docType.labelAr} ($count)") },
                  )
                }
              }
            }
          }
        }

        if (loaded == null) {
          item {
            Text(
              "جاري تحميل فهرس الكتب...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(24.dp),
            )
          }
        } else if (filteredAssets.isEmpty()) {
          item {
            GlowingGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
              Text(
                "لا توجد ملفات مطابقة للفلتر الحالي.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(filteredAssets, key = { it.assetId }) { asset ->
            val state = downloadStates[asset.assetId] ?: PdfDownloadState.NotDownloaded
            PdfAssetCard(
              asset = asset,
              subjectLabel = subjectTitleById[asset.subjectId] ?: asset.subjectId,
              state = state,
              onDownload = {
                statusBanner = null
                var createdJob: Job? = null
                createdJob =
                  scope.launch {
                    val res = PdfLibraryManager.downloadPdf(context, asset, createdJob)
                    res.onSuccess {
                      refreshStorageAndStates(loaded)
                      statusBanner = "تم تحميل «${asset.title}» بنجاح وهو جاهز دون إنترنت"
                    }
                  }
              },
              onPause = { PdfLibraryManager.pauseDownload(asset.assetId) },
              onOpenDownloaded = { path, size -> onOpenDownloadedPdf(asset, path, size) },
              onOpenPortal = {
                if (!openSafeExternalUrl(context, asset.sourceUrl)) {
                  statusBanner = "تعذر فتح الرابط الخارجي"
                }
              },
              onRequestDelete = { pendingDeleteAsset = asset },
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PdfAssetCard(
  asset: CurriculumPdfAsset,
  subjectLabel: String,
  state: PdfDownloadState,
  onDownload: () -> Unit,
  onPause: () -> Unit,
  onOpenDownloaded: (path: String, sizeBytes: Long) -> Unit,
  onOpenPortal: () -> Unit,
  onRequestDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isNotFound = asset.verificationStatus == BookVerificationStatus.NOT_FOUND
  val accent =
    when {
      state is PdfDownloadState.Downloaded -> Color(0xFF10B981)
      isNotFound -> UrgentCoral
      asset.isDirectPdf -> CosmicCyan
      else -> CosmicGold
    }

  GlowingGlassCard(
    accentColor = accent,
    modifier = modifier.testTag("pdf_asset_card_${asset.assetId}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        BookCoverThumbnail(
          subjectId = asset.subjectId,
          subjectTitle = subjectLabel,
          docTypeLabel = asset.documentType.labelAr,
          versionTag = asset.versionTag,
          accentColor = accent,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = asset.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "$subjectLabel • ${asset.documentType.labelAr} • ${asset.language}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          // Honest metadata badges
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusPill(
              text = asset.verificationStatus.labelAr,
              color = if (isNotFound) UrgentCoral else MaterialTheme.colorScheme.primary,
            )
            StatusPill(
              text =
                if (asset.isDirectPdf) "رابط PDF مباشر"
                else "بوابة رسمية (ليس PDF مباشر)",
              color = if (asset.isDirectPdf) Color(0xFF10B981) else CosmicGold,
            )
          }
          Text(
            text = "المصدر: ${asset.sourceName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (asset.notes.isNotBlank()) {
            Text(
              text = asset.notes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
            )
          }
        }
      }

      when (state) {
        is PdfDownloadState.Downloading -> {
          LinearProgressIndicator(
            progress = { (state.percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "جاري التحميل: ${state.percent}% (${PdfLibraryManager.formatSizeMb(state.downloadedBytes)})",
              style = MaterialTheme.typography.labelSmall,
              color = CosmicCyan,
              fontWeight = FontWeight.Bold,
            )
            OutlinedButton(onClick = onPause, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("إيقاف مؤقت")
            }
          }
        }
        is PdfDownloadState.Paused -> {
          Text(
            "متوقف مؤقتاً عند ${PdfLibraryManager.formatSizeMb(state.downloadedBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = CosmicGold,
          )
        }
        is PdfDownloadState.Failed -> {
          Text(
            text = state.messageAr,
            style = MaterialTheme.typography.labelSmall,
            color = UrgentCoral,
            fontWeight = FontWeight.Medium,
          )
        }
        is PdfDownloadState.Downloaded -> {
          Text(
            text = "متوفر دون إنترنت (${PdfLibraryManager.formatSizeMb(state.sizeBytes)})",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF10B981),
            fontWeight = FontWeight.Bold,
          )
        }
        PdfDownloadState.NotDownloaded -> Unit
      }

      // Action row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        when {
          state is PdfDownloadState.Downloaded -> {
            Button(
              onClick = { onOpenDownloaded(state.filePath, state.sizeBytes) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pdf_open_${asset.assetId}"),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("فتح الكتاب", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = onRequestDelete,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_delete_${asset.assetId}"),
            ) {
              Icon(Icons.Filled.Delete, contentDescription = "حذف الكتاب", tint = UrgentCoral, modifier = Modifier.size(18.dp))
            }
          }
          asset.isDirectPdf && state !is PdfDownloadState.Downloading -> {
            Button(
              onClick = onDownload,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pdf_download_${asset.assetId}"),
            ) {
              Icon(
                if (state is PdfDownloadState.Paused) Icons.Filled.PlayArrow else Icons.Filled.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                when (state) {
                  is PdfDownloadState.Paused -> "استكمال التحميل"
                  is PdfDownloadState.Failed -> "إعادة المحاولة"
                  else -> "تحميل PDF"
                },
                fontWeight = FontWeight.Bold,
              )
            }
          }
          asset.sourceUrl.startsWith("https://") -> {
            OutlinedButton(
              onClick = onOpenPortal,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pdf_open_portal_${asset.assetId}"),
            ) {
              Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("فتح البوابة الرسمية", fontWeight = FontWeight.Bold)
            }
          }
          else -> {
            Text(
              "لا يوجد رابط موثّق مرفق حالياً حفاظاً على دقة المصادر.",
              style = MaterialTheme.typography.labelSmall,
              color = UrgentCoral,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatusPill(text: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(50),
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}
