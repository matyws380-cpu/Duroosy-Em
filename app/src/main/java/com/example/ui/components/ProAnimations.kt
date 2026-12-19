package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CosmicBgDark
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletGlow
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.LocalDuroosyUiConfig
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DuroosyLaunchSplashOverlay(
  visible: Boolean,
  onFinished: () -> Unit,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion

  LaunchedEffect(visible, reduceMotion) {
    if (visible) {
      delay(if (reduceMotion) 250L else 1200L)
      onFinished()
    }
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(if (reduceMotion) 0 else 180)),
    exit =
      if (reduceMotion) fadeOut(tween(0))
      else
        fadeOut(tween(380, easing = FastOutSlowInEasing)) +
          scaleOut(targetScale = 1.06f, animationSpec = tween(380, easing = FastOutSlowInEasing)),
  ) {
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.6f) }
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val titleOffset = remember { Animatable(if (reduceMotion) 0f else 24f) }
    val titleAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val subtitleAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
      if (reduceMotion) {
        logoScale.snapTo(1f)
        logoAlpha.snapTo(1f)
        titleOffset.snapTo(0f)
        titleAlpha.snapTo(1f)
        subtitleAlpha.snapTo(1f)
      } else {
        launch { logoAlpha.animateTo(1f, tween(300)) }
        launch {
          logoScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
          )
        }
        delay(160L)
        launch { titleAlpha.animateTo(1f, tween(320)) }
        launch { titleOffset.animateTo(0f, spring(dampingRatio = 0.74f)) }
        delay(120L)
        subtitleAlpha.animateTo(1f, tween(280))
      }
    }

    val orbitProgress: Float
    val pulseRadius: Float
    if (reduceMotion) {
      orbitProgress = 0.15f
      pulseRadius = 1.0f
    } else {
      val infiniteTransition = rememberInfiniteTransition(label = "splash_orbit")
      val animOrbit by
        infiniteTransition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
          label = "orbit",
        )
      val animPulse by
        infiniteTransition.animateFloat(
          initialValue = 0.88f,
          targetValue = 1.22f,
          animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
          label = "pulse",
        )
      orbitProgress = animOrbit
      pulseRadius = animPulse
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xFF05132B), Color(0xFF071B3A), Color(0xFF1247A8))
            )
          ),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(300.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(CosmicVioletGlow.copy(alpha = 0.28f), Color.Transparent),
              center = center,
              radius = size.minDimension * 0.5f,
            ),
          radius = size.minDimension * 0.5f,
          center = center,
        )
        val baseRadius = size.minDimension * 0.36f
        drawCircle(
          color = CosmicCyan.copy(alpha = 0.26f),
          radius = baseRadius * pulseRadius,
          center = center,
          style = Stroke(width = 2.5.dp.toPx()),
        )
        drawCircle(
          color = CosmicGold.copy(alpha = 0.18f),
          radius = baseRadius * (1.2f + (1f - pulseRadius) * 0.2f),
          center = center,
          style = Stroke(width = 1.5.dp.toPx()),
        )

        val orbitAngle = orbitProgress * (2.0 * Math.PI)
        val orbitR = baseRadius * 1.15f
        drawCircle(
          color = CosmicCyan.copy(alpha = 0.9f),
          radius = 4.5.dp.toPx(),
          center =
            Offset(
              center.x + (cos(orbitAngle) * orbitR).toFloat(),
              center.y + (sin(orbitAngle) * orbitR).toFloat(),
            ),
        )
        drawCircle(
          color = CosmicGold.copy(alpha = 0.9f),
          radius = 4.dp.toPx(),
          center =
            Offset(
              center.x + (cos(orbitAngle + Math.PI) * orbitR).toFloat(),
              center.y + (sin(orbitAngle + Math.PI) * orbitR).toFloat(),
            ),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(24.dp),
      ) {
        Box(
          modifier =
            Modifier.size(144.dp)
              .graphicsLayer {
                scaleX = logoScale.value
                scaleY = logoScale.value
                alpha = logoAlpha.value
              },
          contentAlignment = Alignment.Center,
        ) {
          DorryHeroPortrait(size = 136.dp, ringGlow = true)
        }

        Spacer(Modifier.height(22.dp))

        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displaySmall,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          modifier =
            Modifier.graphicsLayer {
              translationY = titleOffset.value
              alpha = titleAlpha.value
            },
        )

        Spacer(Modifier.height(4.dp))

        Text(
          text = "DUROOSY 5.0",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = CosmicGold,
          modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
        )

        Spacer(Modifier.height(6.dp))

        Text(
          text = stringResource(R.string.splash_subtitle),
          style = MaterialTheme.typography.titleSmall,
          color = Color(0xFFEAE6FF),
          modifier = Modifier.graphicsLayer { alpha = subtitleAlpha.value },
        )

        Spacer(Modifier.height(24.dp))

        LinearProgressIndicator(
          color = CosmicGold,
          trackColor = Color(0xFF163466),
          modifier = Modifier.size(width = 148.dp, height = 4.dp).clip(CircleShape),
        )
      }
    }
  }
}

@Composable
fun <T> DuroosyAnimatedScreen(
  targetState: T,
  contentKey: (T) -> Any,
  modifier: Modifier = Modifier,
  content: @Composable (T) -> Unit,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  AnimatedContent(
    targetState = targetState,
    contentKey = contentKey,
    modifier = modifier,
    transitionSpec = {
      if (reduceMotion) {
        ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
      } else {
        val enter =
          fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
            slideInHorizontally(
              animationSpec = tween(300, easing = FastOutSlowInEasing),
              initialOffsetX = { fullWidth -> fullWidth / 8 },
            ) +
            scaleIn(
              initialScale = 0.97f,
              animationSpec = tween(280, easing = FastOutSlowInEasing),
            )
        val exit =
          fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(
              animationSpec = tween(210, easing = FastOutSlowInEasing),
              targetOffsetX = { fullWidth -> -fullWidth / 10 },
            ) +
            scaleOut(
              targetScale = 0.98f,
              animationSpec = tween(200, easing = FastOutSlowInEasing),
            )
        ContentTransform(targetContentEnter = enter, initialContentExit = exit)
      }
    },
    label = "duroosy_screen_transition",
  ) { state ->
    content(state)
  }
}

@Composable
fun <T> DuroosyTabContent(
  targetTab: T,
  tabOrder: (T) -> Int,
  modifier: Modifier = Modifier,
  content: @Composable (T) -> Unit,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  AnimatedContent(
    targetState = targetTab,
    modifier = modifier,
    transitionSpec = {
      if (reduceMotion) {
        ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
      } else {
        val forward = tabOrder(targetState) >= tabOrder(initialState)
        val direction = if (forward) 1 else -1
        val enter =
          fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInHorizontally(
              animationSpec = tween(280, easing = FastOutSlowInEasing),
              initialOffsetX = { width -> direction * (width / 9) },
            ) +
            scaleIn(initialScale = 0.98f, animationSpec = tween(260))
        val exit =
          fadeOut(tween(170)) +
            slideOutHorizontally(
              animationSpec = tween(200, easing = FastOutSlowInEasing),
              targetOffsetX = { width -> -direction * (width / 12) },
            )
        ContentTransform(targetContentEnter = enter, initialContentExit = exit)
      }
    },
    label = "duroosy_tab_transition",
  ) { tab ->
    content(tab)
  }
}

@Composable
fun StaggeredSectionEntrance(
  index: Int,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
  val translateY = remember { Animatable(if (reduceMotion) 0f else 18f) }

  LaunchedEffect(reduceMotion) {
    if (reduceMotion) {
      alpha.snapTo(1f)
      translateY.snapTo(0f)
    } else {
      delay((index * 36L).coerceAtMost(200L))
      launch { alpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
      launch {
        translateY.animateTo(
          0f,
          spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        )
      }
    }
  }

  Box(
    modifier =
      modifier.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = translateY.value
      }
  ) {
    content()
  }
}

@Composable
fun AnimatedAiStudioLoader(
  statusText: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  val rotation: Float
  val pulse: Float
  if (reduceMotion) {
    rotation = 45f
    pulse = 1.0f
  } else {
    val infinite = rememberInfiniteTransition(label = "ai_loader")
    val animRot by
      infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "rot",
      )
    val animPulse by
      infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
      )
    rotation = animRot
    pulse = animPulse
  }

  Column(
    modifier = modifier.padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          color = accentColor.copy(alpha = 0.16f),
          radius = (size.minDimension / 2f) * pulse,
        )
        drawArc(
          color = accentColor,
          startAngle = rotation,
          sweepAngle = 120f,
          useCenter = false,
          style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
          color = CosmicMagenta,
          startAngle = rotation + 180f,
          sweepAngle = 80f,
          useCenter = false,
          style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
      }
      Box(
        modifier = Modifier.size(22.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.9f))
      )
    }
    Text(
      text = statusText,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "يتم التحليل الذكي الآن...",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
