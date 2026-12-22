package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletGlow
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.LocalCosmicColors
import java.io.File

@Composable
fun CosmicBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val cosmic = LocalCosmicColors.current
  val bgColor = MaterialTheme.colorScheme.background
  val onBgColor = MaterialTheme.colorScheme.onBackground
  val primaryGlow = MaterialTheme.colorScheme.primary
  val tertiaryGlow = MaterialTheme.colorScheme.tertiary
  val secondaryGlow = MaterialTheme.colorScheme.secondary
  val bgFile =
    remember(cosmic.customBgPath) {
      cosmic.customBgPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    }

  CompositionLocalProvider(LocalContentColor provides onBgColor) {
    Box(modifier = modifier.fillMaxSize().background(bgColor)) {
      if (bgFile != null) {
        AsyncImage(
          model = bgFile,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        // Adaptive translucent scrim guarantees text legibility over bright or busy photos
        val dim = cosmic.customBgDimAlpha.coerceIn(0.2f, 0.88f)
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    bgColor.copy(alpha = (dim + 0.08f).coerceAtMost(0.92f)),
                    bgColor.copy(alpha = dim),
                    bgColor.copy(alpha = (dim + 0.12f).coerceAtMost(0.94f)),
                  )
                )
              )
        )
      } else {
        Canvas(modifier = Modifier.fillMaxSize()) {
          if (cosmic.isDark) {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(primaryGlow.copy(alpha = 0.24f), Color.Transparent),
                  center = Offset(size.width * 0.85f, size.height * 0.08f),
                  radius = size.minDimension * 0.8f,
                ),
              radius = size.minDimension * 0.8f,
              center = Offset(size.width * 0.85f, size.height * 0.08f),
            )
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(tertiaryGlow.copy(alpha = 0.14f), Color.Transparent),
                  center = Offset(size.width * 0.08f, size.height * 0.56f),
                  radius = size.minDimension * 0.62f,
                ),
              radius = size.minDimension * 0.62f,
              center = Offset(size.width * 0.08f, size.height * 0.56f),
            )
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(secondaryGlow.copy(alpha = 0.08f), Color.Transparent),
                  center = Offset(size.width * 0.82f, size.height * 0.90f),
                  radius = size.minDimension * 0.5f,
                ),
              radius = size.minDimension * 0.5f,
              center = Offset(size.width * 0.82f, size.height * 0.90f),
            )
          } else {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(primaryGlow.copy(alpha = 0.08f), Color.Transparent),
                  center = Offset(size.width * 0.88f, size.height * 0.06f),
                  radius = size.minDimension * 0.72f,
                ),
              radius = size.minDimension * 0.72f,
              center = Offset(size.width * 0.88f, size.height * 0.06f),
            )
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(tertiaryGlow.copy(alpha = 0.07f), Color.Transparent),
                  center = Offset(size.width * 0.12f, size.height * 0.85f),
                  radius = size.minDimension * 0.56f,
                ),
              radius = size.minDimension * 0.56f,
              center = Offset(size.width * 0.12f, size.height * 0.85f),
            )
          }
        }
      }
      content()
    }
  }
}

@Composable
fun GlowingGlassCard(
  modifier: Modifier = Modifier,
  accentColor: Color? = null,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val cosmic = LocalCosmicColors.current
  val topBorder =
    if (cosmic.isDark) (accentColor ?: Color.White).copy(alpha = 0.42f)
    else (accentColor ?: MaterialTheme.colorScheme.outline).copy(alpha = 0.42f)
  val bottomBorder =
    accentColor?.copy(alpha = if (cosmic.isDark) 0.16f else 0.14f)
      ?: cosmic.glassBorder.copy(alpha = if (cosmic.isDark) 0.45f else 0.6f)
  val cardModifier =
    if (onClick != null) modifier.clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick)
    else modifier

  Surface(
    modifier = cardModifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = cosmic.glassSurface,
    border = BorderStroke(1.dp, Brush.linearGradient(listOf(topBorder, bottomBorder))),
    shadowElevation = if (cosmic.isDark) 10.dp else 3.dp,
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

/**
 * Dramatic atmospheric banner (deep Royal Blue -> Deep Navy + subtle orbital arcs & gold glow).
 * Gives key entry screens (Home, Curriculum Hub) an unmistakable flagship EdTech presence.
 */
@Composable
fun HeroCommandBanner(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  gradientColors: List<Color> = listOf(Color(0xFF0A2454), Color(0xFF1247A8), Color(0xFF0B357A)),
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val clickMod =
    if (onClick != null) modifier.clip(RoundedCornerShape(26.dp)).clickable(onClick = onClick)
    else modifier
  Surface(
    modifier = clickMod.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        1.dp,
        Brush.linearGradient(
          listOf(CosmicGold.copy(alpha = 0.55f), Color.White.copy(alpha = 0.25f), CosmicCyan.copy(alpha = 0.35f))
        ),
      ),
    shadowElevation = 12.dp,
  ) {
    Box(modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(gradientColors))) {
      Canvas(modifier = Modifier.matchParentSize()) {
        // Warm golden halo top-start
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(CosmicGold.copy(alpha = 0.22f), Color.Transparent),
              center = Offset(size.width * 0.12f, size.height * 0.12f),
              radius = size.minDimension * 0.95f,
            ),
          radius = size.minDimension * 0.95f,
          center = Offset(size.width * 0.12f, size.height * 0.12f),
        )
        // Cyan glow bottom-end
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(CosmicCyan.copy(alpha = 0.20f), Color.Transparent),
              center = Offset(size.width * 0.92f, size.height * 0.88f),
              radius = size.minDimension * 0.85f,
            ),
          radius = size.minDimension * 0.85f,
          center = Offset(size.width * 0.92f, size.height * 0.88f),
        )
        // Subtle architectural orbital arcs
        drawArc(
          color = Color.White.copy(alpha = 0.08f),
          startAngle = -60f,
          sweepAngle = 210f,
          useCenter = false,
          topLeft = Offset(size.width * 0.58f, -size.height * 0.45f),
          size = Size(size.height * 1.55f, size.height * 1.55f),
          style = Stroke(width = 1.5.dp.toPx()),
        )
        drawArc(
          color = CosmicGold.copy(alpha = 0.14f),
          startAngle = 110f,
          sweepAngle = 160f,
          useCenter = false,
          topLeft = Offset(-size.height * 0.45f, size.height * 0.28f),
          size = Size(size.height * 1.2f, size.height * 1.2f),
          style = Stroke(width = 1.2.dp.toPx()),
        )
      }
      Column(modifier = Modifier.fillMaxWidth().padding(contentPadding), content = content)
    }
  }
}

@Composable
fun HeroStatPill(
  text: String,
  icon: ImageVector? = null,
  accentColor: Color = CosmicGold,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = Color.White.copy(alpha = 0.14f),
    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(13.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Bold gradient Bento card for primary spotlight destinations on the Home dashboard.
 */
@Composable
fun BentoSpotlightCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  gradientColors: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  badgeColor: Color = CosmicGold,
  testTag: String = "",
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
    shadowElevation = 8.dp,
    modifier = modifier.height(114.dp).then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
  ) {
    Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(gradientColors))) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.11f),
          radius = size.minDimension * 0.62f,
          center = Offset(size.width * 0.92f, size.height * 0.10f),
        )
        drawCircle(
          color = Color.Black.copy(alpha = 0.10f),
          radius = size.minDimension * 0.52f,
          center = Offset(size.width * 0.08f, size.height * 1.05f),
        )
      }
      Column(
        modifier = Modifier.fillMaxSize().padding(13.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.20f))
                .border(0.75.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
          }
          if (!badgeText.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = badgeColor.copy(alpha = 0.92f),
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0A1D3B),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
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
  }
}

/**
 * Compact rounded chip card for the scrollable fast-tools rail on the Home dashboard.
 */
@Composable
fun QuickActionChipCard(
  title: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  testTag: String = "",
) {
  val cosmic = LocalCosmicColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = cosmic.glassSurface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = if (cosmic.isDark) 0.42f else 0.25f)),
    shadowElevation = if (cosmic.isDark) 4.dp else 1.5.dp,
    modifier = modifier.then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.72f)))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      if (!badgeText.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(50),
          color = accentColor.copy(alpha = if (cosmic.isDark) 0.26f else 0.14f),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (cosmic.isDark) Color.White else accentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
      }
    }
  }
}

@Composable
fun CosmicGradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  colors: List<Color> = listOf(CosmicVioletPrimary, CosmicMagenta),
) {
  val brush =
    if (enabled) Brush.horizontalGradient(colors)
    else Brush.horizontalGradient(listOf(Color.Gray.copy(alpha = 0.45f), Color.Gray.copy(alpha = 0.45f)))

  Button(
    onClick = onClick,
    enabled = enabled,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
      ),
    contentPadding = PaddingValues(0.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.height(48.dp),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(brush, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
        }
        Text(
          text = text,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
fun StudioTileItem(
  title: String,
  subtitle: String,
  icon: ImageVector,
  gradientColors: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
  testTag: String = "",
) {
  val cosmic = LocalCosmicColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = cosmic.glassSurface,
    border = BorderStroke(1.dp, gradientColors.first().copy(alpha = if (cosmic.isDark) 0.42f else 0.24f)),
    shadowElevation = if (cosmic.isDark) 2.dp else 1.dp,
    modifier =
      modifier.then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(19.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (!badgeText.isNullOrBlank()) {
            Surface(
              color = gradientColors.first().copy(alpha = if (cosmic.isDark) 0.28f else 0.14f),
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (cosmic.isDark) Color(0xFFEAF3FF) else gradientColors.first(),
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                maxLines = 1,
              )
            }
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun CosmicBookLogoArt(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    // Glowing backdrop book spine
    drawRoundRect(
      brush = Brush.linearGradient(listOf(CosmicVioletGlow, CosmicMagenta)),
      topLeft = Offset(w * 0.14f, h * 0.24f),
      size = Size(w * 0.72f, h * 0.62f),
      cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
    )
    // Open luminous pages
    val pagePath =
      Path().apply {
        moveTo(w * 0.20f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.40f)
        lineTo(w * 0.80f, h * 0.34f)
        lineTo(w * 0.80f, h * 0.74f)
        lineTo(w * 0.50f, h * 0.80f)
        lineTo(w * 0.20f, h * 0.74f)
        close()
      }
    drawPath(pagePath, color = Color(0xFFF5F3FF))
    drawLine(
      color = CosmicVioletPrimary,
      start = Offset(w * 0.50f, h * 0.40f),
      end = Offset(w * 0.50f, h * 0.80f),
      strokeWidth = w * 0.04f,
      cap = StrokeCap.Round,
    )
    // Mortarboard cap top diamond
    val capPath =
      Path().apply {
        moveTo(w * 0.50f, h * 0.05f)
        lineTo(w * 0.86f, h * 0.20f)
        lineTo(w * 0.50f, h * 0.33f)
        lineTo(w * 0.14f, h * 0.20f)
        close()
      }
    drawPath(
      path = capPath,
      brush = Brush.linearGradient(listOf(CosmicCyan, CosmicGold)),
    )
    // Cap tassel
    drawLine(
      color = CosmicGold,
      start = Offset(w * 0.80f, h * 0.22f),
      end = Offset(w * 0.84f, h * 0.42f),
      strokeWidth = w * 0.04f,
      cap = StrokeCap.Round,
    )
    drawCircle(color = CosmicGold, radius = w * 0.045f, center = Offset(w * 0.84f, h * 0.45f))
  }
}

@Composable
fun CosmicAiBotAvatar(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush = Brush.radialGradient(listOf(CosmicVioletGlow.copy(alpha = 0.45f), Color.Transparent)),
      radius = w * 0.5f,
    )
    drawRoundRect(
      brush = Brush.linearGradient(listOf(CosmicVioletPrimary, CosmicMagenta)),
      topLeft = Offset(w * 0.16f, h * 0.22f),
      size = Size(w * 0.68f, h * 0.56f),
      cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
    )
    // Visor screen
    drawRoundRect(
      color = Color(0xFF071B3A),
      topLeft = Offset(w * 0.25f, h * 0.34f),
      size = Size(w * 0.50f, h * 0.26f),
      cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
    )
    // Luminous cyan eyes
    drawCircle(color = CosmicCyan, radius = w * 0.065f, center = Offset(w * 0.39f, h * 0.47f))
    drawCircle(color = CosmicCyan, radius = w * 0.065f, center = Offset(w * 0.61f, h * 0.47f))
    // Antenna
    drawLine(
      color = CosmicGold,
      start = Offset(w * 0.5f, h * 0.22f),
      end = Offset(w * 0.5f, h * 0.09f),
      strokeWidth = w * 0.05f,
      cap = StrokeCap.Round,
    )
    drawCircle(color = CosmicGold, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.08f))
  }
}

@Composable
fun CosmicTrophyArt(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush = Brush.radialGradient(listOf(CosmicGold.copy(alpha = 0.35f), Color.Transparent)),
      radius = w * 0.48f,
    )
    // Cup
    val cup =
      Path().apply {
        moveTo(w * 0.26f, h * 0.20f)
        lineTo(w * 0.74f, h * 0.20f)
        lineTo(w * 0.65f, h * 0.56f)
        lineTo(w * 0.35f, h * 0.56f)
        close()
      }
    drawPath(cup, brush = Brush.linearGradient(listOf(CosmicGold, Color(0xFFF59E0B))))
    // Handles
    drawArc(
      color = CosmicGold,
      startAngle = 90f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(w * 0.14f, h * 0.24f),
      size = Size(w * 0.16f, h * 0.22f),
      style = Stroke(width = w * 0.045f, cap = StrokeCap.Round),
    )
    drawArc(
      color = CosmicGold,
      startAngle = -90f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(w * 0.70f, h * 0.24f),
      size = Size(w * 0.16f, h * 0.22f),
      style = Stroke(width = w * 0.045f, cap = StrokeCap.Round),
    )
    // Stem & Base
    drawRect(
      color = Color(0xFFF59E0B),
      topLeft = Offset(w * 0.44f, h * 0.56f),
      size = Size(w * 0.12f, h * 0.18f),
    )
    drawRoundRect(
      brush = Brush.horizontalGradient(listOf(CosmicVioletPrimary, CosmicMagenta)),
      topLeft = Offset(w * 0.28f, h * 0.74f),
      size = Size(w * 0.44f, h * 0.12f),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
  }
}

@Composable
fun StudentAvatarBadge(
  studentName: String,
  modifier: Modifier = Modifier,
) {
  val initial = studentName.trim().firstOrNull()?.toString() ?: "ط"
  Box(
    modifier =
      modifier.size(44.dp)
        .clip(CircleShape)
        .background(Brush.linearGradient(listOf(CosmicVioletPrimary, CosmicMagenta)))
        .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initial,
      color = Color.White,
      fontWeight = FontWeight.ExtraBold,
      style = MaterialTheme.typography.titleMedium,
    )
  }
}
