package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DuroosyElectricViolet
import com.example.ui.theme.DuroosyMidnightNavy
import com.example.ui.theme.DuroosyPurple
import com.example.ui.theme.DuroosySoftLavender
import com.example.ui.theme.DuroosyWarmGold
import com.example.ui.theme.LocalDuroosyUiConfig

/**
 * The 10 official expressions for Dorry (دُرّي), Duroosy's study mascot companion.
 * Drawn consistently in pure Compose Canvas using the official Midnight Navy,
 * Deep Purple, Electric Violet, Soft Lavender, and Warm Gold identity.
 */
enum class DorryExpression(val labelAr: String) {
  HAPPY("سعيد"),
  THINKING("يفكر"),
  TEACHING("يشرح"),
  CELEBRATING("يحتفل"),
  ENCOURAGING("يشجعك"),
  STUDYING("يذاكر"),
  SLEEPING("يرتاح"),
  WARNING("تنبيه"),
  WELCOME("مرحباً"),
  AI_ASSISTANT("مساعد ذكي"),
}

@Composable
fun DorryMascot(
  expression: DorryExpression = DorryExpression.HAPPY,
  modifier: Modifier = Modifier,
  size: Dp = 76.dp,
  animated: Boolean = true,
  contentDescription: String? = null,
) {
  val uiConfig = LocalDuroosyUiConfig.current
  val cd = contentDescription ?: "${stringResource(R.string.cd_dorry_mascot)} — ${expression.labelAr}"
  val shouldAnimate = animated && !uiConfig.reduceMotion

  val infinite = rememberInfiniteTransition(label = "dorry_idle")
  val bobOffset by
    infinite.animateFloat(
      initialValue = -3f,
      targetValue = 3f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = if (expression == DorryExpression.SLEEPING) 2600 else 1800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "dorry_bob",
    )
  val glowPulse by
    infinite.animateFloat(
      initialValue = 0.25f,
      targetValue = 0.55f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "dorry_glow",
    )

  val dy = if (shouldAnimate) bobOffset else 0f
  val pulse = if (shouldAnimate) glowPulse else 0.35f

  Box(
    modifier =
      modifier
        .size(size)
        .semantics { this.contentDescription = cd },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(
      modifier =
        Modifier
          .fillMaxSize()
          .graphicsLayer { translationY = dy },
    ) {
      val w = this.size.width
      val h = this.size.height
      val cx = w * 0.5f
      val cy = h * 0.52f

      val haloColor =
        when (expression) {
          DorryExpression.WARNING -> Color(0xFFF59E0B)
          DorryExpression.CELEBRATING -> DuroosyWarmGold
          DorryExpression.SLEEPING -> Color(0xFF3B82F6)
          DorryExpression.AI_ASSISTANT -> Color(0xFF38BDF8)
          else -> DuroosyElectricViolet
        }

      // Soft radial aura behind Dorry
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(haloColor.copy(alpha = pulse * 0.85f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.49f,
          ),
        radius = w * 0.49f,
        center = Offset(cx, cy),
      )

      // Subtle gold accent ring for showcase states
      if (
        expression == DorryExpression.AI_ASSISTANT ||
          expression == DorryExpression.WELCOME ||
          expression == DorryExpression.CELEBRATING
      ) {
        drawCircle(
          color = DuroosyWarmGold.copy(alpha = 0.72f),
          radius = w * 0.43f,
          center = Offset(cx, cy),
          style = Stroke(width = w * 0.018f),
        )
      }

      // Ground shadow
      drawOval(
        color = DuroosyMidnightNavy.copy(alpha = 0.24f),
        topLeft = Offset(cx - w * 0.22f, h * 0.89f),
        size = Size(w * 0.44f, h * 0.055f),
      )

      val tilt =
        when (expression) {
          DorryExpression.THINKING -> -5f
          DorryExpression.CELEBRATING -> 4f
          DorryExpression.SLEEPING -> -7f
          DorryExpression.WELCOME -> -2f
          else -> 0f
        }

      rotate(degrees = tilt, pivot = Offset(cx, cy)) {
        // White robot torso
        val torsoW = w * 0.40f
        val torsoH = h * 0.22f
        val torsoTop = h * 0.62f
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDCE8F8))),
          topLeft = Offset(cx - torsoW / 2f, torsoTop),
          size = Size(torsoW, torsoH),
          cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
        )
        // Royal blue chest badge
        drawRoundRect(
          color = DuroosyPurple,
          topLeft = Offset(cx - torsoW * 0.20f, torsoTop + torsoH * 0.24f),
          size = Size(torsoW * 0.40f, torsoH * 0.22f),
          cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )

        // Open Royal Blue educational book held in front
        val bookW = w * 0.50f
        val bookH = h * 0.16f
        val bookTop = h * 0.69f
        val leftBook = Path().apply {
          moveTo(cx, bookTop + bookH * 0.22f)
          lineTo(cx - bookW * 0.48f, bookTop)
          lineTo(cx - bookW * 0.44f, bookTop + bookH)
          lineTo(cx, bookTop + bookH * 1.12f)
          close()
        }
        val rightBook = Path().apply {
          moveTo(cx, bookTop + bookH * 0.22f)
          lineTo(cx + bookW * 0.48f, bookTop)
          lineTo(cx + bookW * 0.44f, bookTop + bookH)
          lineTo(cx, bookTop + bookH * 1.12f)
          close()
        }
        drawPath(leftBook, color = DuroosyPurple)
        drawPath(rightBook, color = Color(0xFF1D4ED8))
        // Glowing sky-blue book pages top edge
        drawLine(
          color = Color(0xFFEAF3FF),
          start = Offset(cx - bookW * 0.42f, bookTop + bookH * 0.12f),
          end = Offset(cx, bookTop + bookH * 0.28f),
          strokeWidth = w * 0.028f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color(0xFFBAE6FD),
          start = Offset(cx, bookTop + bookH * 0.28f),
          end = Offset(cx + bookW * 0.42f, bookTop + bookH * 0.12f),
          strokeWidth = w * 0.028f,
          cap = StrokeCap.Round,
        )
        // Little white robot hands gripping the book
        drawCircle(Color(0xFFF8FAFC), w * 0.048f, Offset(cx - bookW * 0.44f, bookTop + bookH * 0.56f))
        drawCircle(Color(0xFFF8FAFC), w * 0.048f, Offset(cx + bookW * 0.44f, bookTop + bookH * 0.56f))

        // Side earpods (Royal Blue accents)
        drawRoundRect(
          color = DuroosyPurple,
          topLeft = Offset(cx - w * 0.34f, h * 0.38f),
          size = Size(w * 0.08f, h * 0.16f),
          cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        drawRoundRect(
          color = DuroosyPurple,
          topLeft = Offset(cx + w * 0.26f, h * 0.38f),
          size = Size(w * 0.08f, h * 0.16f),
          cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )

        // Sleek pure-white rounded robot head
        val headW = w * 0.56f
        val headH = h * 0.38f
        val headLeft = cx - headW / 2f
        val headTop = h * 0.26f
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE3EEFC))),
          topLeft = Offset(headLeft, headTop),
          size = Size(headW, headH),
          cornerRadius = CornerRadius(w * 0.15f, w * 0.15f),
        )
        drawRoundRect(
          color = Color(0xFF93C5FD).copy(alpha = 0.55f),
          topLeft = Offset(headLeft, headTop),
          size = Size(headW, headH),
          cornerRadius = CornerRadius(w * 0.15f, w * 0.15f),
          style = Stroke(width = w * 0.015f),
        )

        // Glowing Royal Blue / Deep Navy visor screen
        val visorW = headW * 0.80f
        val visorH = headH * 0.68f
        val visorLeft = cx - visorW / 2f
        val visorTop = headTop + headH * 0.16f
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFF0A2454), Color(0xFF1247A8))),
          topLeft = Offset(visorLeft, visorTop),
          size = Size(visorW, visorH),
          cornerRadius = CornerRadius(w * 0.095f, w * 0.095f),
        )

        // Facial expression coordinates inside visor
        val faceCx = cx
        val eyeY = visorTop + visorH * 0.44f
        val eyeGap = visorW * 0.22f
        val eyeR = w * 0.036f
        val skyEye = Color(0xFF7DD3FC)

        when (expression) {
          DorryExpression.SLEEPING -> {
            drawArc(
              color = skyEye,
              startAngle = 10f,
              sweepAngle = 160f,
              useCenter = false,
              topLeft = Offset(faceCx - eyeGap - eyeR, eyeY - eyeR * 0.4f),
              size = Size(eyeR * 2f, eyeR * 1.3f),
              style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
            )
            drawArc(
              color = skyEye,
              startAngle = 10f,
              sweepAngle = 160f,
              useCenter = false,
              topLeft = Offset(faceCx + eyeGap - eyeR, eyeY - eyeR * 0.4f),
              size = Size(eyeR * 2f, eyeR * 1.3f),
              style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
            )
          }
          DorryExpression.CELEBRATING, DorryExpression.ENCOURAGING, DorryExpression.WELCOME -> {
            drawArc(
              color = skyEye,
              startAngle = 190f,
              sweepAngle = 160f,
              useCenter = false,
              topLeft = Offset(faceCx - eyeGap - eyeR, eyeY - eyeR * 0.5f),
              size = Size(eyeR * 2f, eyeR * 1.5f),
              style = Stroke(width = w * 0.026f, cap = StrokeCap.Round),
            )
            drawArc(
              color = skyEye,
              startAngle = 190f,
              sweepAngle = 160f,
              useCenter = false,
              topLeft = Offset(faceCx + eyeGap - eyeR, eyeY - eyeR * 0.5f),
              size = Size(eyeR * 2f, eyeR * 1.5f),
              style = Stroke(width = w * 0.026f, cap = StrokeCap.Round),
            )
          }
          else -> {
            val pupilShiftY = if (expression == DorryExpression.THINKING) -eyeR * 0.3f else 0f
            val pupilShiftX = if (expression == DorryExpression.STUDYING) eyeR * 0.2f else 0f
            drawOval(
              color = skyEye,
              topLeft = Offset(faceCx - eyeGap - eyeR * 0.8f + pupilShiftX, eyeY - eyeR * 1.05f + pupilShiftY),
              size = Size(eyeR * 1.6f, eyeR * 2.0f),
            )
            drawOval(
              color = skyEye,
              topLeft = Offset(faceCx + eyeGap - eyeR * 0.8f + pupilShiftX, eyeY - eyeR * 1.05f + pupilShiftY),
              size = Size(eyeR * 1.6f, eyeR * 2.0f),
            )
            drawCircle(
              color = Color.White,
              radius = eyeR * 0.32f,
              center = Offset(faceCx - eyeGap + pupilShiftX + eyeR * 0.22f, eyeY - eyeR * 0.35f + pupilShiftY),
            )
            drawCircle(
              color = Color.White,
              radius = eyeR * 0.32f,
              center = Offset(faceCx + eyeGap + pupilShiftX + eyeR * 0.22f, eyeY - eyeR * 0.35f + pupilShiftY),
            )
          }
        }

        // Cute sky-pink digital cheeks
        if (
          expression == DorryExpression.HAPPY ||
            expression == DorryExpression.WELCOME ||
            expression == DorryExpression.CELEBRATING ||
            expression == DorryExpression.ENCOURAGING
        ) {
          drawOval(
            color = Color(0xFF38BDF8).copy(alpha = 0.42f),
            topLeft = Offset(faceCx - eyeGap * 1.5f, eyeY + eyeR * 0.95f),
            size = Size(w * 0.055f, h * 0.025f),
          )
          drawOval(
            color = Color(0xFF38BDF8).copy(alpha = 0.42f),
            topLeft = Offset(faceCx + eyeGap * 0.9f, eyeY + eyeR * 0.95f),
            size = Size(w * 0.055f, h * 0.025f),
          )
        }

        // Cute mouth
        val mouthY = eyeY + eyeR * 1.35f
        when (expression) {
          DorryExpression.WARNING -> {
            drawCircle(DuroosyWarmGold, w * 0.026f, Offset(faceCx, mouthY + h * 0.01f))
          }
          DorryExpression.THINKING -> {
            drawLine(
              color = skyEye,
              start = Offset(faceCx - w * 0.04f, mouthY + h * 0.01f),
              end = Offset(faceCx + w * 0.04f, mouthY - h * 0.004f),
              strokeWidth = w * 0.02f,
              cap = StrokeCap.Round,
            )
          }
          DorryExpression.STUDYING -> {
            drawLine(
              color = skyEye,
              start = Offset(faceCx - w * 0.032f, mouthY + h * 0.008f),
              end = Offset(faceCx + w * 0.032f, mouthY + h * 0.008f),
              strokeWidth = w * 0.018f,
              cap = StrokeCap.Round,
            )
          }
          else -> {
            drawArc(
              color = skyEye,
              startAngle = 15f,
              sweepAngle = 150f,
              useCenter = false,
              topLeft = Offset(faceCx - w * 0.06f, mouthY - h * 0.018f),
              size = Size(w * 0.12f, h * 0.068f),
              style = Stroke(width = w * 0.024f, cap = StrokeCap.Round),
            )
          }
        }

        // Glasses for TEACHING / STUDYING
        if (expression == DorryExpression.TEACHING || expression == DorryExpression.STUDYING) {
          drawCircle(
            color = DuroosyWarmGold,
            radius = eyeR * 1.45f,
            center = Offset(faceCx - eyeGap, eyeY),
            style = Stroke(width = w * 0.017f),
          )
          drawCircle(
            color = DuroosyWarmGold,
            radius = eyeR * 1.45f,
            center = Offset(faceCx + eyeGap, eyeY),
            style = Stroke(width = w * 0.017f),
          )
          drawLine(
            color = DuroosyWarmGold,
            start = Offset(faceCx - eyeGap + eyeR * 1.4f, eyeY),
            end = Offset(faceCx + eyeGap - eyeR * 1.4f, eyeY),
            strokeWidth = w * 0.017f,
          )
        }

        // Deep Navy graduation cap with Gold tassel
        val capBandTop = headTop - h * 0.035f
        drawRoundRect(
          color = DuroosyMidnightNavy,
          topLeft = Offset(cx - w * 0.17f, capBandTop),
          size = Size(w * 0.34f, h * 0.08f),
          cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        )
        val capTop = Path().apply {
          moveTo(cx, headTop - h * 0.145f)
          lineTo(cx + w * 0.31f, headTop - h * 0.04f)
          lineTo(cx, headTop + h * 0.03f)
          lineTo(cx - w * 0.31f, headTop - h * 0.04f)
          close()
        }
        drawPath(capTop, brush = Brush.linearGradient(listOf(Color(0xFF163466), DuroosyMidnightNavy)))
        drawCircle(DuroosyWarmGold, w * 0.022f, Offset(cx, headTop - h * 0.055f))
        drawLine(
          color = DuroosyWarmGold,
          start = Offset(cx, headTop - h * 0.055f),
          end = Offset(cx - w * 0.25f, headTop + h * 0.075f),
          strokeWidth = w * 0.017f,
          cap = StrokeCap.Round,
        )
        drawCircle(DuroosyWarmGold, w * 0.028f, Offset(cx - w * 0.25f, headTop + h * 0.095f))
      }

      // Expression badge accents
      when (expression) {
        DorryExpression.CELEBRATING -> {
          drawCircle(DuroosyWarmGold, w * 0.03f, Offset(w * 0.16f, h * 0.22f))
          drawCircle(Color(0xFF10B981), w * 0.025f, Offset(w * 0.85f, h * 0.20f))
          drawCircle(Color(0xFF38BDF8), w * 0.025f, Offset(w * 0.84f, h * 0.44f))
        }
        DorryExpression.WARNING -> {
          drawCircle(Color(0xFFF59E0B), w * 0.095f, Offset(w * 0.82f, h * 0.24f))
          drawLine(
            color = DuroosyMidnightNavy,
            start = Offset(w * 0.82f, h * 0.185f),
            end = Offset(w * 0.82f, h * 0.255f),
            strokeWidth = w * 0.028f,
            cap = StrokeCap.Round,
          )
          drawCircle(DuroosyMidnightNavy, w * 0.016f, Offset(w * 0.82f, h * 0.295f))
        }
        DorryExpression.AI_ASSISTANT -> {
          drawCircle(Color(0xFF38BDF8), w * 0.042f, Offset(w * 0.84f, h * 0.21f))
          drawCircle(DuroosyWarmGold, w * 0.032f, Offset(w * 0.16f, h * 0.27f))
        }
        DorryExpression.THINKING -> {
          drawCircle(DuroosySoftLavender, w * 0.03f, Offset(w * 0.79f, h * 0.25f))
          drawCircle(DuroosySoftLavender, w * 0.046f, Offset(w * 0.87f, h * 0.16f))
        }
        DorryExpression.SLEEPING -> {
          drawLine(DuroosySoftLavender, Offset(w * 0.75f, h * 0.18f), Offset(w * 0.85f, h * 0.18f), w * 0.02f, StrokeCap.Round)
          drawLine(DuroosySoftLavender, Offset(w * 0.85f, h * 0.18f), Offset(w * 0.75f, h * 0.27f), w * 0.02f, StrokeCap.Round)
          drawLine(DuroosySoftLavender, Offset(w * 0.75f, h * 0.27f), Offset(w * 0.85f, h * 0.27f), w * 0.02f, StrokeCap.Round)
        }
        else -> Unit
      }
    }
  }
}

/** High-detail 3D Dorry hero portrait for Splash, Onboarding, and AI Tutor showcase. */
@Composable
fun DorryHeroPortrait(
  modifier: Modifier = Modifier,
  size: Dp = 128.dp,
  ringGlow: Boolean = true,
) {
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(DuroosyMidnightNavy)
          .then(
            if (ringGlow) {
              Modifier.border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(DuroosyWarmGold, DuroosyElectricViolet, DuroosyPurple)),
                shape = CircleShape,
              )
            } else {
              Modifier
            }
          ),
    ) {
      Image(
        painter = painterResource(R.drawable.img_dorry_mascot),
        contentDescription = stringResource(R.string.cd_dorry_mascot),
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
      )
    }
  }
}

@Composable
fun DorryTipCard(
  title: String,
  message: String,
  expression: DorryExpression = DorryExpression.ENCOURAGING,
  modifier: Modifier = Modifier,
  action: (@Composable () -> Unit)? = null,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = androidx.compose.foundation.BorderStroke(
      1.dp,
      MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      DorryMascot(expression = expression, size = 56.dp)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) {
          Spacer(Modifier.height(6.dp))
          action()
        }
      }
    }
  }
}
