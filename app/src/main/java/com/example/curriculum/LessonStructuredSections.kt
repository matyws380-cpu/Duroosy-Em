package com.example.curriculum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.UrgentCoral

enum class LessonStudyTab(val labelAr: String) {
  TEXTBOOK("الكتاب"),
  SUMMARY("الملخص"),
  EXPLANATION("الشرح"),
  KEY_INFO("أهم المعلومات"),
  TERMS("المصطلحات"),
  EXAMPLES("الأمثلة"),
  VIDEO("الفيديو"),
  QUESTIONS("الأسئلة"),
  FINAL_REVIEW("المراجعة النهائية"),
}

@Composable
fun LessonQualityCard(
  report: LessonCompletenessReport,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val statusColor =
    when {
      !report.hasTextbookSource -> UrgentCoral
      report.percent >= 100 -> Color(0xFF10B981)
      report.percent >= 70 -> CosmicCyan
      else -> CosmicGold
    }
  GlowingGlassCard(accentColor = statusColor, modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = if (report.percent >= 100) Icons.Filled.Verified else Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(18.dp),
          )
          Text("تقييم اكتمال الدرس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        }
        Text("${report.percent}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = statusColor)
      }
      LinearProgressIndicator(
        progress = { (report.percent / 100f).coerceIn(0f, 1f) },
        color = statusColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().height(7.dp),
      )
      Text(report.qualityStatusLabelAr, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
      if (report.missingItemsAr.isNotEmpty()) {
        Text(
          "الأجزاء التي تحتاج استكمالاً: ${report.missingItemsAr.joinToString(" • ")}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Text(
          "جميع الأقسام البنيوية الأساسية متوفرة، ولا تُرفع حالة الدرس إلى VERIFIED إلا بعد مراجعة أكاديمية صريحة.",
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
        )
      }
    }
  }
}

@Composable
fun LessonTextbookTabCard(
  subject: CurriculumSubject,
  lesson: CurriculumLesson,
  pageLabel: String,
  readingBodyStyle: TextStyle,
  onOpenPdfLibrary: () -> Unit,
  onOpenPdfAssetDirectly: ((asset: CurriculumPdfAsset, localPath: String, sizeBytes: Long, initialPage: Int?) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val accent = Color(subject.colorHex)
  val directPdfs = remember(subject.pdfAssets, lesson.linkedPdfIds) {
    val allDirect = subject.pdfAssets.filter { it.isDirectPdf }
    val linked = allDirect.filter { it.assetId in lesson.linkedPdfIds }
    if (linked.isNotEmpty()) linked else allDirect
  }
  val pdfStates by PdfLibraryManager.states.collectAsStateWithLifecycle()
  LaunchedEffect(subject.subjectId) {
    if (subject.pdfAssets.isNotEmpty()) {
      PdfLibraryManager.refreshAssetStates(context, subject.pdfAssets)
    }
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.fillMaxWidth()) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CosmicCyan)
          Text("المستوى الأول: الكتاب المدرسي الرسمي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        Surface(shape = RoundedCornerShape(12.dp), color = CosmicCyan.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              lesson.textbookSource.ifBlank { "${subject.titleAr} — ${lesson.partTitle} ($pageLabel)" },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(pageLabel, style = MaterialTheme.typography.labelMedium, color = CosmicCyan, fontWeight = FontWeight.Bold)
            Text(
              lesson.textbookContentStatus.ifBlank {
                "اضغط على أي كتاب رسمي بالأسفل لتحميله وفتحه داخل قارئ دروسي عند بداية الدرس مباشرة."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (directPdfs.isNotEmpty()) {
          directPdfs.take(4).forEach { pdf ->
            val st = pdfStates[pdf.assetId] ?: PdfDownloadState.NotDownloaded
            val localFile = remember(pdf.assetId, st) { PdfLibraryManager.targetFile(context, pdf.assetId) }
            val isDownloaded = st is PdfDownloadState.Downloaded || PdfLibraryManager.isValidPdfFile(localFile)
            val isDownloading = st is PdfDownloadState.Downloading
            val targetPage = lesson.pageStart?.takeIf { it >= 1 }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, if (isDownloaded) Color(0xFF10B981).copy(alpha = 0.45f) else Color.Transparent),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(pdf.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    val mbText = pdf.fileSizeBytes?.takeIf { it > 0L }?.let { " • %.1f MB".format(it / (1024.0 * 1024.0)) }.orEmpty()
                    Text(
                      "${pdf.language}$mbText • ${if (isDownloaded) "محمّل جاهز للقراءة" else "تحميل لمرة واحدة"}",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isDownloaded) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                if (isDownloading) {
                  val pct = (st as PdfDownloadState.Downloading).percent
                  LinearProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    color = CosmicCyan,
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                  )
                  Text("جاري تنزيل الكتاب: $pct%", style = MaterialTheme.typography.labelSmall, color = CosmicCyan)
                } else if (st is PdfDownloadState.Failed) {
                  Text(st.messageAr, style = MaterialTheme.typography.labelSmall, color = UrgentCoral)
                }
                if (onOpenPdfAssetDirectly != null) {
                  Button(
                    onClick = {
                      if (isDownloaded) {
                        onOpenPdfAssetDirectly(pdf, localFile.absolutePath, localFile.length(), targetPage)
                      } else {
                        scope.launch {
                          val res = PdfLibraryManager.downloadPdf(context, pdf)
                          res.onSuccess { downloaded ->
                            onOpenPdfAssetDirectly(pdf, downloaded.absolutePath, downloaded.length(), targetPage)
                          }
                        }
                      }
                    },
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_open_direct_pdf_${pdf.assetId}"),
                  ) {
                    Icon(
                      imageVector = if (isDownloaded) Icons.Filled.OpenInNew else Icons.Filled.Download,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      when {
                        isDownloaded && targetPage != null -> "افتح الدرس مباشرة عند ص $targetPage"
                        isDownloaded -> "افتح الكتاب داخل التطبيق الآن"
                        targetPage != null -> "حمّل وافتح مباشرة عند ص $targetPage"
                        else -> "حمّل وافتح داخل التطبيق"
                      },
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
          OutlinedButton(
            onClick = onOpenPdfLibrary,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_open_pdf_tab_btn"),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("عرض كل كتب المادة في مكتبة PDF (${subject.pdfAssets.count { it.isDirectPdf }})", fontWeight = FontWeight.Bold)
          }
        } else {
          Text(
            "لا يوجد رابط PDF مباشر موثّق لهذه المادة حتى الآن؛ يمكنك متابعة الملخص والشرح التفصيلي في التبويبات التالية.",
            style = MaterialTheme.typography.bodySmall,
            color = CosmicGold,
          )
        }
      }
    }

    // Structured official reference points directly inside Tab 1 (no copyrighted commercial copying)
    val officialSections = remember(lesson.explanationSections) { lesson.explanationSections.filter { it.isOfficialDistinction } }
    if (lesson.objectives.isNotEmpty() || lesson.formulasOrRules.isNotEmpty() || officialSections.isNotEmpty() || lesson.memorizePoints.isNotEmpty()) {
      GlowingGlassCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("محتوى الدرس المرجعي (ملخّص عناصر المنهج)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          Text(
            "أهم النقاط والقواعد الرسمية المرتبطة بصفحات الكتاب أعلاه — وللقراءة الكاملة حرفياً من الكتاب الأصلي افتح ملف PDF المباشر.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (lesson.objectives.isNotEmpty()) {
            Text("أهداف الدرس الرسمية:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CosmicCyan)
            lesson.objectives.forEach { Text("• $it", style = readingBodyStyle) }
          }
          if (lesson.formulasOrRules.isNotEmpty()) {
            Text("القواعد والقوانين المحورية:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CosmicGold)
            lesson.formulasOrRules.forEach { rule ->
              Surface(shape = RoundedCornerShape(10.dp), color = CosmicGold.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                Text(rule, style = readingBodyStyle, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
              }
            }
          }
          if (officialSections.isNotEmpty()) {
            Text("الأفكار الأساسية في المنهج:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
            officialSections.forEach { sec ->
              Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  if (sec.heading.isNotBlank()) Text(sec.heading, fontWeight = FontWeight.Bold, color = accent, style = MaterialTheme.typography.titleSmall)
                  Text(sec.body, style = readingBodyStyle)
                }
              }
            }
          }
          if (lesson.memorizePoints.isNotEmpty()) {
            Text("نقاط يجب تثبيتها:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
            lesson.memorizePoints.forEach { Text("✓ $it", style = readingBodyStyle) }
          }
        }
      }
    }
  }
}

@Composable
fun LessonSummaryTabCard(
  lesson: CurriculumLesson,
  accentColor: Color,
  readingBodyStyle: TextStyle,
  modifier: Modifier = Modifier,
) {
  GlowingGlassCard(accentColor = accentColor, modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accentColor)
        Text("المستوى الثاني: الملخص الدراسي المنفصل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      }
      if (lesson.summarySource.isNotBlank()) {
        Text(
          "المصدر: ${lesson.summarySource}",
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
      }
      if (lesson.summarySections.isNotEmpty()) {
        lesson.summarySections.forEach { sec ->
          Surface(shape = RoundedCornerShape(12.dp), color = accentColor.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              if (sec.heading.isNotBlank()) {
                Text(sec.heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
              }
              Text(sec.body, style = readingBodyStyle)
            }
          }
        }
      } else if (lesson.summaryPoints.isNotEmpty()) {
        lesson.summaryPoints.forEach { pt ->
          Text("• $pt", style = readingBodyStyle)
        }
      } else {
        Text(
          "لم يُضف ملخص منفصل لهذا الدرس بعد — يمكنك دراسة الشرح التفصيلي في تبويب «الشرح».",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun LessonKeyInfoTabCard(
  lesson: CurriculumLesson,
  accentColor: Color,
  readingBodyStyle: TextStyle,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (lesson.timelineEvents.isNotEmpty()) {
      GlowingGlassCard(accentColor = CosmicGold, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.HistoryEdu, contentDescription = null, tint = CosmicGold)
            Text("الخط الزمني التفاعلي للأحداث", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          }
          lesson.timelineEvents.forEachIndexed { idx, ev ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = CosmicGold.copy(alpha = 0.09f),
              border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${idx + 1}. ${ev.dateText}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = CosmicGold)
                Text(ev.event, style = readingBodyStyle, fontWeight = FontWeight.Bold)
                if (ev.place.isNotBlank()) Text("المكان: ${ev.place}", style = MaterialTheme.typography.bodySmall)
                if (ev.people.isNotEmpty()) Text("الشخصيات: ${ev.people.joinToString("، ")}", style = MaterialTheme.typography.bodySmall)
                if (ev.causes.isNotBlank()) Text("الأسباب: ${ev.causes}", style = MaterialTheme.typography.bodySmall)
                if (ev.results.isNotBlank()) Text("النتائج: ${ev.results}", style = MaterialTheme.typography.bodySmall)
                if (ev.beforeAndAfter.isNotBlank()) Text("السياق الزمني: ${ev.beforeAndAfter}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }

    if (lesson.people.isNotEmpty() || lesson.places.isNotEmpty()) {
      GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (lesson.people.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Person, contentDescription = null, tint = CosmicCyan)
              Text("الشخصيات المحورية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
            lesson.people.forEach { pe ->
              Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("${pe.name}${if (pe.period.isNotBlank()) " (${pe.period})" else ""}", fontWeight = FontWeight.Bold, color = CosmicCyan)
                  if (pe.role.isNotBlank()) Text("الدور: ${pe.role}", style = MaterialTheme.typography.bodySmall)
                  if (pe.achievements.isNotBlank()) Text("أهم الأعمال: ${pe.achievements}", style = MaterialTheme.typography.bodySmall)
                  if (pe.impact.isNotBlank()) Text("الأثر: ${pe.impact}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
          if (lesson.places.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Place, contentDescription = null, tint = Color(0xFF10B981))
              Text("الأماكن والمواقع الجغرافية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
            lesson.places.forEach { pl ->
              Text("• ${pl.name}${if (pl.type.isNotBlank()) " (${pl.type})" else ""}: ${pl.significance}", style = readingBodyStyle)
            }
          }
        }
      }
    }

    if (lesson.comparisons.isNotEmpty()) {
      lesson.comparisons.forEach { table ->
        GlowingGlassCard(accentColor = accentColor, modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(table.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = accentColor)
            Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              if (table.headers.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(8.dp), color = accentColor.copy(alpha = 0.16f)) {
                  Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    table.headers.forEach { h ->
                      Text(h, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(120.dp))
                    }
                  }
                }
              }
              table.rows.forEach { row ->
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)) {
                  Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { cell ->
                      Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(120.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    GlowingGlassCard(accentColor = UrgentCoral, modifier = Modifier.fillMaxWidth()) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("الأهداف والنقاط المهمة والأخطاء الشائعة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        if (lesson.objectives.isNotEmpty()) {
          Text("أهداف التعلّم:", fontWeight = FontWeight.Bold, color = CosmicCyan)
          lesson.objectives.forEach { Text("• $it", style = readingBodyStyle) }
        }
        if (lesson.prerequisites.isNotEmpty()) {
          Text("متطلبات سابقة:", fontWeight = FontWeight.Bold, color = CosmicGold)
          lesson.prerequisites.forEach { Text("• $it", style = readingBodyStyle) }
        }
        if (lesson.memorizePoints.isNotEmpty()) {
          Text("نقاط يجب حفظها:", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
          lesson.memorizePoints.forEach { Text("• $it", style = readingBodyStyle) }
        }
        if (lesson.commonMistakes.isNotEmpty()) {
          Text("أخطاء شائعة احذر منها:", fontWeight = FontWeight.Bold, color = UrgentCoral)
          lesson.commonMistakes.forEach { Text("• $it", style = readingBodyStyle) }
        }
      }
    }
  }
}

@Composable
fun LessonTermsTabCard(
  terms: List<CurriculumTerm>,
  readingBodyStyle: TextStyle,
  modifier: Modifier = Modifier,
) {
  GlowingGlassCard(accentColor = CosmicGold, modifier = modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("المصطلحات والتعريفات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      if (terms.isEmpty()) {
        Text("لا توجد مصطلحات مسجلة لهذا الدرس بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      terms.forEach { t ->
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              if (t.englishTerm.isNotBlank()) "${t.term} (${t.englishTerm})" else t.term,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = CosmicGold,
            )
            Text("التعريف: ${t.definition}", style = readingBodyStyle)
            if (t.simpleExplanation.isNotBlank()) {
              Text("ببساطة: ${t.simpleExplanation}", style = MaterialTheme.typography.bodySmall, color = CosmicCyan)
            }
            if (t.example.isNotBlank()) {
              Text("مثال: ${t.example}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF10B981))
            }
            if (t.relatedTerms.isNotEmpty()) {
              Text("مصطلحات مرتبطة: ${t.relatedTerms.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
fun LessonExamplesTabCard(
  lesson: CurriculumLesson,
  accentColor: Color,
  readingBodyStyle: TextStyle,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (lesson.formulas.isNotEmpty()) {
      GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Calculate, contentDescription = null, tint = CosmicCyan)
            Text("القوانين والمعادلات التفصيلية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          }
          lesson.formulas.forEach { fm ->
            Surface(shape = RoundedCornerShape(12.dp), color = CosmicCyan.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (fm.title.isNotBlank()) Text(fm.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CosmicCyan)
                Text(fm.formula, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                if (fm.meaning.isNotBlank()) Text("المعنى: ${fm.meaning}", style = MaterialTheme.typography.bodySmall)
                if (fm.symbolsAndUnits.isNotEmpty()) Text("الرموز والوحدات: ${fm.symbolsAndUnits.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall)
                if (fm.whenToUse.isNotBlank()) Text("متى يُستخدم؟ ${fm.whenToUse}", style = MaterialTheme.typography.bodySmall)
                if (fm.conditions.isNotBlank()) Text("الشروط: ${fm.conditions}", style = MaterialTheme.typography.bodySmall)
                if (fm.derivation.isNotBlank()) Text("الاشتقاق/الأصل: ${fm.derivation}", style = MaterialTheme.typography.bodySmall)
                if (fm.commonMistake.isNotBlank()) Text("احذر: ${fm.commonMistake}", style = MaterialTheme.typography.labelSmall, color = UrgentCoral)
              }
            }
          }
        }
      }
    }

    if (lesson.workedProblems.isNotEmpty()) {
      GlowingGlassCard(accentColor = Color(0xFF10B981), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Color(0xFF10B981))
            Text("مسائل محلولة بنظام الخطوات الكاملة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          }
          lesson.workedProblems.forEachIndexed { wpIdx, wp ->
            var expanded by remember(lesson.lessonId, wpIdx) { mutableStateOf(wpIdx == 0) }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color(0xFF10B981).copy(alpha = 0.09f),
              border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${wp.title} (${wp.difficulty})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10B981))
                if (wp.givens.isNotEmpty()) Text("المعطيات: ${wp.givens.joinToString(" ، ")}", style = readingBodyStyle)
                if (wp.required.isNotBlank()) Text("المطلوب: ${wp.required}", style = readingBodyStyle, fontWeight = FontWeight.Bold)
                OutlinedButton(
                  onClick = { expanded = !expanded },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("worked_problem_toggle_$wpIdx"),
                ) {
                  Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(if (expanded) "إخفاء خطوات الحل" else "جرّب بنفسك أولاً — اعرض خطوات الحل", fontWeight = FontWeight.Bold)
                }
                if (expanded) {
                  if (wp.formula.isNotBlank()) Text("القانون: ${wp.formula}", style = readingBodyStyle, fontWeight = FontWeight.Bold, color = CosmicCyan)
                  if (wp.formulaReason.isNotBlank()) Text("سبب اختيار القانون: ${wp.formulaReason}", style = MaterialTheme.typography.bodySmall)
                  if (wp.substitution.isNotBlank()) Text("التعويض: ${wp.substitution}", style = readingBodyStyle)
                  wp.steps.forEachIndexed { idx, st -> Text("• خطوة ${idx + 1}: $st", style = MaterialTheme.typography.bodySmall) }
                  Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF10B981).copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth()) {
                    Text("النتيجة النهائية: ${wp.finalAnswer} ${wp.unit}".trim(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10B981), modifier = Modifier.padding(8.dp))
                  }
                  if (wp.sanityCheck.isNotBlank()) Text("التحقق المنطقي: ${wp.sanityCheck}", style = MaterialTheme.typography.labelSmall, color = CosmicCyan)
                }
              }
            }
          }
        }
      }
    }
    if (lesson.examples.isNotEmpty()) {
      GlowingGlassCard(accentColor = Color(0xFF10B981), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("أمثلة محلولة وتطبيقات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          lesson.examples.forEach { ex ->
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF10B981).copy(alpha = 0.09f), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ex.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                Text(ex.problem, style = readingBodyStyle)
                ex.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", style = MaterialTheme.typography.bodySmall) }
                if (ex.finalAnswer.isNotBlank()) Text("الخلاصة: ${ex.finalAnswer}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    if (lesson.experiments.isNotEmpty()) {
      GlowingGlassCard(accentColor = accentColor, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Science, contentDescription = null, tint = accentColor)
            Text("التجارب العملية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          }
          lesson.experiments.forEach { ex ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(ex.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
                if (ex.goal.isNotBlank()) Text("الهدف: ${ex.goal}", style = MaterialTheme.typography.bodySmall)
                if (ex.tools.isNotEmpty()) Text("الأدوات: ${ex.tools.joinToString("، ")}", style = MaterialTheme.typography.bodySmall)
                ex.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", style = MaterialTheme.typography.bodySmall) }
                if (ex.observation.isNotBlank()) Text("الملاحظة: ${ex.observation}", style = MaterialTheme.typography.bodySmall)
                if (ex.result.isNotBlank()) Text("الاستنتاج: ${ex.result}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    if (lesson.diagrams.isNotEmpty()) {
      lesson.diagrams.forEach { dg ->
        GlowingGlassCard(accentColor = CosmicGold, modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("شرح الشكل/الرسم: ${dg.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CosmicGold)
            if (dg.caption.isNotBlank()) Text(dg.caption, style = MaterialTheme.typography.bodySmall)
            dg.elements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
          }
        }
      }
    }
  }
}

@Composable
fun LessonFinalReviewTabCard(
  subject: CurriculumSubject,
  lesson: CurriculumLesson,
  report: LessonCompletenessReport,
  savedNote: String,
  onSaveNote: (String) -> Unit,
  onAskDorry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var noteDraft by remember(lesson.lessonId, savedNote) { mutableStateOf(savedNote) }
  var savedFlag by remember(lesson.lessonId) { mutableStateOf(false) }

  LaunchedEffect(noteDraft) {
    if (savedFlag && noteDraft != savedNote) savedFlag = false
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    LessonQualityCard(report = report, accentColor = Color(subject.colorHex), modifier = Modifier.fillMaxWidth())

    if (lesson.finalReviewPoints.isNotEmpty() || lesson.examTips.isNotEmpty()) {
      GlowingGlassCard(accentColor = Color(0xFF10B981), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF10B981))
            Text("المراجعة النهائية ونصائح الامتحان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
          }
          lesson.finalReviewPoints.forEach { Text("✓ $it", style = MaterialTheme.typography.bodyMedium) }
          if (lesson.examTips.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text("نصائح للامتحان:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CosmicGold)
            lesson.examTips.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
          }
        }
      }
    }

    GlowingGlassCard(accentColor = CosmicCyan, modifier = Modifier.fillMaxWidth()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.EditNote, contentDescription = null, tint = CosmicCyan)
          Text("ملاحظاتك الشخصية على هذا الدرس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        }
        OutlinedTextField(
          value = noteDraft,
          onValueChange = { noteDraft = it },
          placeholder = { Text("اكتب ملخصك أو نقطة تحتاج تراجعها ليلة الامتحان...") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("lesson_personal_note_input"),
        )
        OutlinedButton(
          onClick = {
            onSaveNote(noteDraft)
            savedFlag = true
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_save_note_btn"),
        ) {
          Text(if (savedFlag) "تم حفظ الملاحظة ✓" else "حفظ الملاحظة الشخصية", fontWeight = FontWeight.Bold)
        }
      }
    }

    Button(
      onClick = onAskDorry,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("lesson_review_ask_dorry_btn"),
    ) {
      Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("اسأل دُرّي AI عن هذا الدرس (مدعوم بمحتواه الموثّق)", fontWeight = FontWeight.Bold)
    }
  }
}
