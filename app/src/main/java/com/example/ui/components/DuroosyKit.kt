package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCosmicColors
import com.example.ui.theme.LocalDuroosyUiConfig

@Composable
fun DuroosyEmptyState(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  actionTestTag: String? = null,
) {
  val cosmic = LocalCosmicColors.current
  val spacing = LocalDuroosyUiConfig.current.spacing
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = cosmic.glassSurface,
    border = BorderStroke(1.dp, cosmic.glassBorder),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spacing.lg),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(Modifier.height(4.dp))
        FilledTonalButton(
          onClick = onAction,
          modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier,
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun DuroosyErrorState(
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  retryLabel: String = "إعادة المحاولة",
  onRetry: (() -> Unit)? = null,
  dismissLabel: String? = null,
  onDismiss: (() -> Unit)? = null,
) {
  val spacing = LocalDuroosyUiConfig.current.spacing
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spacing.md),
      verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (onRetry != null || onDismiss != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (onDismiss != null && !dismissLabel.isNullOrBlank()) {
            TextButton(onClick = onDismiss) { Text(dismissLabel) }
          }
          if (onRetry != null) {
            FilledTonalButton(onClick = onRetry) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(retryLabel)
            }
          }
        }
      }
    }
  }
}

@Composable
fun DuroosySkeletonCard(
  modifier: Modifier = Modifier,
  heightDp: Int = 92,
) {
  val reduceMotion = LocalDuroosyUiConfig.current.reduceMotion
  val cosmic = LocalCosmicColors.current
  val alpha =
    if (reduceMotion) {
      0.6f
    } else {
      val transition = rememberInfiniteTransition(label = "skeletonPulse")
      val animated by
        transition.animateFloat(
          initialValue = 0.42f,
          targetValue = 0.85f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 850, easing = LinearEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "skeletonAlpha",
        )
      animated
    }

  Surface(
    modifier = modifier.fillMaxWidth().height(heightDp.dp).alpha(alpha),
    shape = RoundedCornerShape(22.dp),
    color = cosmic.glassSurface,
    border = BorderStroke(1.dp, cosmic.glassBorder.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(0.55f)
            .height(14.dp)
            .background(
              MaterialTheme.colorScheme.surfaceVariant,
              RoundedCornerShape(8.dp),
            )
      )
      Box(
        modifier =
          Modifier.fillMaxWidth(0.85f)
            .height(10.dp)
            .background(
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
              RoundedCornerShape(8.dp),
            )
      )
    }
  }
}

@Composable
fun DuroosyConfirmDialog(
  title: String,
  message: String,
  confirmLabel: String,
  dismissLabel: String = "إلغاء",
  isDestructive: Boolean = false,
  confirmTestTag: String? = null,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier,
        colors =
          if (isDestructive) {
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            )
          } else {
            ButtonDefaults.buttonColors()
          },
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(dismissLabel) }
    },
  )
}

@Composable
fun AiPrivacyNoticeBanner(
  modifier: Modifier = Modifier,
  text: String =
    "عند استخدام المساعد الذكي أو التصوير، يُرسل نص سؤالك أو الصفحات المختارة فقط لمعالجة الإجابة بأمان ولا تُرفع ملفاتك الخاصة للعامة.",
) {
  val cosmic = LocalCosmicColors.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
    border = BorderStroke(1.dp, cosmic.glassBorder.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
