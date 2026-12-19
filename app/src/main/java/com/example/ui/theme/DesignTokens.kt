package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.UiDensityMode

@Immutable
data class DuroosySpacing(
  val xxs: Dp = 4.dp,
  val xs: Dp = 8.dp,
  val sm: Dp = 12.dp,
  val md: Dp = 16.dp,
  val lg: Dp = 24.dp,
  val xl: Dp = 32.dp,
  val xxl: Dp = 48.dp,
)

@Immutable
data class DuroosyRadius(
  val sm: Dp = 12.dp,
  val md: Dp = 18.dp,
  val lg: Dp = 24.dp,
  val xl: Dp = 30.dp,
  val pill: Dp = 999.dp,
)

@Immutable
data class DuroosyUiConfig(
  val density: UiDensityMode = UiDensityMode.COMFORTABLE,
  val fontScale: Float = 1.0f,
  val reduceMotion: Boolean = false,
  val spacing: DuroosySpacing = DuroosySpacing(),
  val radius: DuroosyRadius = DuroosyRadius(),
) {
  companion object {
    fun from(
      density: UiDensityMode,
      fontScale: Float,
      reduceMotion: Boolean,
    ): DuroosyUiConfig {
      val spacing =
        if (density == UiDensityMode.COMPACT) {
          DuroosySpacing(
            xxs = 2.dp,
            xs = 6.dp,
            sm = 10.dp,
            md = 12.dp,
            lg = 18.dp,
            xl = 24.dp,
            xxl = 36.dp,
          )
        } else {
          DuroosySpacing()
        }
      return DuroosyUiConfig(
        density = density,
        fontScale = fontScale.coerceIn(0.85f, 1.25f),
        reduceMotion = reduceMotion,
        spacing = spacing,
        radius = DuroosyRadius(),
      )
    }
  }
}

val LocalDuroosyUiConfig = staticCompositionLocalOf { DuroosyUiConfig() }
