package com.example.curriculum

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold

object CurriculumVisuals {

  @DrawableRes
  fun subjectCoverRes(subjectId: String): Int =
    when (subjectId) {
      "arabic" -> R.drawable.img_subj_arabic
      "english" -> R.drawable.img_subj_english
      "history" -> R.drawable.img_subj_history
      "physics" -> R.drawable.img_subj_physics
      "mathematics" -> R.drawable.img_subj_mathematics
      "chemistry" -> R.drawable.img_subj_chemistry
      "programming_ai" -> R.drawable.img_subj_programming
      "accounting" -> R.drawable.img_subj_accounting
      "business_admin" -> R.drawable.img_subj_business
      "psychology" -> R.drawable.img_subj_psychology
      "second_language" -> R.drawable.img_subj_second_lang
      "financial_literacy" -> R.drawable.img_subj_financial
      "physical_education" -> R.drawable.img_subj_pe
      else -> R.drawable.img_study_hero
    }

  fun subjectCoverDrawableName(subjectId: String): String =
    when (subjectId) {
      "arabic" -> "img_subj_arabic"
      "english" -> "img_subj_english"
      "history" -> "img_subj_history"
      "physics" -> "img_subj_physics"
      "mathematics" -> "img_subj_mathematics"
      "chemistry" -> "img_subj_chemistry"
      "programming_ai" -> "img_subj_programming"
      "accounting" -> "img_subj_accounting"
      "business_admin" -> "img_subj_business"
      "psychology" -> "img_subj_psychology"
      "second_language" -> "img_subj_second_lang"
      "financial_literacy" -> "img_subj_financial"
      "physical_education" -> "img_subj_pe"
      else -> "img_study_hero"
    }

  fun diagramTitleForSubject(subjectId: String, lessonId: String): String =
    when (subjectId) {
      "physics" -> if (lessonId.contains("l2")) "مخطط الدفع وكمية التحرك (F × Δt = Δp)" else "مخطط تحليل متجه السرعة (vx, vy)"
      "mathematics" -> "تمثيل بياني: المجال والمدى لدالة جذرية / تربيعية"
      "chemistry" -> "مخطط تدرّج طاقة المستويات الفرعية (البناء التصاعدي)"
      "programming_ai" -> if (lessonId.contains("u2")) "مخطط ثالوث الأمن السيبراني (CIA Triad)" else "مخطط خطوات بناء نموذج تعلم الآلة"
      "accounting" -> "مخطط توازن المعادلة المحاسبية (الأصول = الالتزامات + الملكية)"
      "business_admin" -> "دورة وظائف الإدارة الأربع"
      "financial_literacy" -> "توزيع الموازنة الشخصية (قاعدة 50 / 30 / 20)"
      "psychology" -> "مخطط تطور مدارس علم النفس"
      "arabic" -> "خريطة ذهنية سريعة لإعراب القاعدة"
      "english" -> "خريطة اختيار ضمير الوصل (Relative Pronouns)"
      "history" -> "مقارنة سريعة: المصادر الأولية مقابل الثانوية"
      else -> "ملخص بصري للدرس"
    }
}

@Composable
fun SubjectCoverBanner(
  subjectId: String,
  title: String,
  subtitle: String,
  accentColor: Color,
  badgeText: String? = null,
  modifier: Modifier = Modifier,
  heightDp: Int = 128,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(heightDp.dp)
        .clip(RoundedCornerShape(16.dp))
  ) {
    Image(
      painter = painterResource(id = CurriculumVisuals.subjectCoverRes(subjectId)),
      contentDescription = "غلاف مادة $title",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize().background(
          Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.78f))
          )
        )
    )
    if (!badgeText.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.9f),
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
      }
    }
    Column(
      modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.88f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Distinct vertical book cover generated natively inside DUROOSY.
 * Clearly labeled as a DUROOSY alternative cover (never claims to be an official ministry scan).
 */
@Composable
fun BookCoverThumbnail(
  subjectId: String,
  subjectTitle: String,
  docTypeLabel: String,
  versionTag: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .width(86.dp)
        .height(122.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accentColor.copy(alpha = 0.9f))
  ) {
    Image(
      painter = painterResource(id = CurriculumVisuals.subjectCoverRes(subjectId)),
      contentDescription = "غلاف بديل من تصميم دروسي لكتاب $subjectTitle",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize().background(
          Brush.verticalGradient(
            listOf(
              accentColor.copy(alpha = 0.55f),
              Color.Black.copy(alpha = 0.72f),
              Color.Black.copy(alpha = 0.90f),
            )
          )
        )
    )
    // Subtle book spine edge on start side
    Box(
      modifier =
        Modifier.width(5.dp).height(122.dp).background(Color.White.copy(alpha = 0.25f)).align(Alignment.CenterStart)
    )
    Column(
      modifier = Modifier.fillMaxSize().padding(start = 9.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White.copy(alpha = 0.2f),
      ) {
        Text(
          text = "دُرُوسي • بديل",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Clip,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
        Text(
          text = subjectTitle,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = docTypeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = CosmicGold,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = versionTag,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.8f),
        maxLines = 1,
      )
    }
  }
}

/**
 * Interactive vector educational diagram embedded directly inside LessonStudyScreen.
 * Supports visual comprehension without external downloads or copyright risk.
 */
@Composable
fun LessonEducationalDiagramCard(
  subjectId: String,
  lessonId: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val title = CurriculumVisuals.diagramTitleForSubject(subjectId, lessonId)
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Filled.Schema, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Text(
          text = "رسم توضيحي تعليمي: $title",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      when (subjectId) {
        "physics" -> PhysicsVectorOrImpulseDiagram(isImpulse = lessonId.contains("l2"), accent = accentColor)
        "mathematics" -> MathFunctionDiagram(accent = accentColor)
        "accounting" -> AccountingBalanceDiagram(accent = accentColor)
        "financial_literacy" -> FinancialBudgetPieDiagram()
        "chemistry" -> ChemistryAufbauDiagram(accent = accentColor)
        "programming_ai" -> ProgrammingFlowDiagram(isSecurity = lessonId.contains("u2"), accent = accentColor)
        "business_admin" -> StructuredFourBoxDiagram(
          items = listOf("1. التخطيط" to "تحديد الأهداف", "2. التنظيم" to "توزيع الموارد", "3. التوجيه" to "تحفيز الفريق", "4. الرقابة" to "قياس وتصحيح"),
          accent = accentColor,
        )
        "psychology" -> StructuredFourBoxDiagram(
          items = listOf("الفلسفية" to "تأمل عقلي", "الفسيولوجية" to "معمل فونت 1879", "السلوكية" to "مثير واستجابة", "المعرفية" to "انتباه وذاكرة"),
          accent = accentColor,
        )
        "english" -> StructuredFourBoxDiagram(
          items = listOf("who / whom" to "للعاقل", "which" to "لغير العاقل", "whose" to "للملكية", "where / when" to "للمكان / الزمان"),
          accent = accentColor,
        )
        "history" -> StructuredFourBoxDiagram(
          items = listOf("مصدر أولي" to "وثيقة/أثر معاصر", "مصدر ثانوي" to "كتب ودراسات لاحقة", "تحليل السبب" to "لماذا وقع الحدث؟", "تحليل النتيجة" to "ما أثره الممتد؟"),
          accent = accentColor,
        )
        else -> StructuredFourBoxDiagram(
          items = listOf("اقرأ بتركيز" to "حدد الكلمات المفتاحية", "افهم القاعدة" to "طبّق على مثال محلول", "درّب نفسك" to "حل أسئلة التقييم", "راجع أخطاءك" to "ثبّت المعلومة"),
          accent = accentColor,
        )
      }
      Text(
        text = "رسم توضيحي أصلي مُولَّد برمجياً داخل دُرُوسي لتبسيط الفهم (يعمل دون إنترنت).",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PhysicsVectorOrImpulseDiagram(isImpulse: Boolean, accent: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A1428))) {
      val pad = 34f
      val ox = pad
      val oy = size.height - pad
      if (!isImpulse) {
        // Axes
        drawLine(Color.White.copy(alpha = 0.45f), Offset(ox, oy), Offset(size.width - pad, oy), 2.5f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(ox, oy), Offset(ox, 18f), 2.5f)
        // Resultant vector v
        val tip = Offset(ox + (size.width - 2 * pad) * 0.62f, oy - (size.height - 2 * pad) * 0.72f)
        drawLine(CosmicGold, Offset(ox, oy), tip, 6f)
        // vx component
        drawLine(CosmicCyan, Offset(ox, oy), Offset(tip.x, oy), 5f)
        // vy dashed projection
        drawLine(Color(0xFF34D399), Offset(tip.x, oy), tip, 4f)
        drawCircle(CosmicGold, 7f, tip)
        // Angle arc
        drawArc(
          color = Color.White.copy(alpha = 0.7f),
          startAngle = -42f,
          sweepAngle = 42f,
          useCenter = false,
          topLeft = Offset(ox - 28f, oy - 28f),
          size = Size(56f, 56f),
          style = Stroke(2.5f),
        )
      } else {
        // Force-time curve area = Impulse J
        val path =
          Path().apply {
            moveTo(ox, oy)
            cubicTo(
              ox + size.width * 0.15f, oy,
              ox + size.width * 0.28f, 18f,
              ox + size.width * 0.42f, 22f,
            )
            cubicTo(
              ox + size.width * 0.56f, 24f,
              ox + size.width * 0.65f, oy,
              size.width - pad, oy,
            )
            close()
          }
        drawPath(path, Brush.verticalGradient(listOf(accent.copy(alpha = 0.65f), accent.copy(alpha = 0.12f))))
        drawPath(path, CosmicCyan, style = Stroke(3.5f))
        drawLine(Color.White.copy(alpha = 0.6f), Offset(ox, oy), Offset(size.width - pad, oy), 2.5f)
        drawLine(Color.White.copy(alpha = 0.6f), Offset(ox, oy), Offset(ox, 18f), 2.5f)
      }
    }
    Text(
      text = if (!isImpulse) "الذهبي: المتجه v • السماوي: المركبة الأفقية vx = v cosθ • الأخضر: الرأسية vy = v sinθ"
      else "المساحة تحت منحنى (القوة F – الزمن Δt) تمثل الدفع J = Δp",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun MathFunctionDiagram(accent: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A1428))) {
      val cx = size.width * 0.25f
      val cy = size.height - 26f
      drawLine(Color.White.copy(alpha = 0.4f), Offset(18f, cy), Offset(size.width - 18f, cy), 2f)
      drawLine(Color.White.copy(alpha = 0.4f), Offset(cx, size.height - 12f), Offset(cx, 12f), 2f)
      val x0 = cx + 60f
      val path = Path().apply {
        moveTo(x0, cy)
        val maxSpan = size.width - x0 - 24f
        for (i in 0..40) {
          val t = i / 40f
          val px = x0 + t * maxSpan
          val py = cy - kotlin.math.sqrt(t) * (cy - 22f)
          lineTo(px, py)
        }
      }
      drawPath(path, accent, style = Stroke(5f))
      drawCircle(CosmicGold, 7f, Offset(x0, cy))
    }
    Text(
      text = "النقطة الذهبية تمثل بداية المجال [a, ∞) للدالة الجذرية √(x − a)، والمدى هو [0, ∞).",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun AccountingBalanceDiagram(accent: Color) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = accent.copy(alpha = 0.18f),
      border = BorderStroke(1.dp, accent),
      modifier = Modifier.weight(1f),
    ) {
      Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("الأصول", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = accent)
        Text("نقدية • مخزون • معدات", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
      }
    }
    Text("=", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterVertically))
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = CosmicGold.copy(alpha = 0.18f),
      border = BorderStroke(1.dp, CosmicGold),
      modifier = Modifier.weight(1f),
    ) {
      Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("الالتزامات + الملكية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CosmicGold, textAlign = TextAlign.Center)
        Text("قروض • دائنون • رأس المال", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
      }
    }
  }
}

@Composable
private fun FinancialBudgetPieDiagram() {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Canvas(modifier = Modifier.size(100.dp)) {
      drawArc(Color(0xFF2563EB), -90f, 180f, true) // 50% Needs
      drawArc(Color(0xFFF59E0B), 90f, 108f, true)  // 30% Wants
      drawArc(Color(0xFF10B981), 198f, 72f, true)  // 20% Savings
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      LegendDot("50% احتياجات أساسية", Color(0xFF2563EB))
      LegendDot("30% رغبات شخصية", Color(0xFFF59E0B))
      LegendDot("20% ادخار وطوارئ", Color(0xFF10B981))
    }
  }
}

@Composable
private fun LegendDot(text: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(color))
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun ChemistryAufbauDiagram(accent: Color) {
  val levels = listOf("4s (طاقة أقل — يُملأ أولاً)" to 0.55f, "3d (طاقة أعلى — بعد 4s)" to 0.72f, "4p" to 0.85f)
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    levels.forEachIndexed { idx, (label, frac) ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = (if (idx == 0) Color(0xFF10B981) else accent).copy(alpha = 0.16f),
        modifier = Modifier.fillMaxWidth(frac),
      ) {
        Text(
          label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun ProgrammingFlowDiagram(isSecurity: Boolean, accent: Color) {
  val items =
    if (isSecurity) {
      listOf("C — السرية" to "حماية من الاطلاع غير المصرح", "I — السلامة" to "منع العبث بالبيانات", "A — التوافر" to "الوصول الآمن وقت الحاجة")
    } else {
      listOf("1. البيانات" to "جمع وتنظيف", "2. التدريب" to "اكتشاف الأنماط", "3. التقييم" to "الدقة ومنع التحيز", "4. النشر" to "مراقبة مستمرة")
    }
  StructuredFourBoxDiagram(items = items, accent = accent)
}

@Composable
private fun StructuredFourBoxDiagram(items: List<Pair<String, String>>, accent: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    items.chunked(2).forEach { pair ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pair.forEach { (title, sub) ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f),
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
              Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = accent)
              Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
          }
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }
  }
}
