package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeStyle
import com.example.data.DarkModePreference
import com.example.data.UiDensityMode

@Immutable
data class CosmicExtendedColors(
  val isDark: Boolean = true,
  val auroraPrimary: Color = RoyalBlueBright,
  val auroraSecondary: Color = GoldAccent,
  val auroraCyan: Color = CosmicCyan,
  val auroraGold: Color = GoldAccent,
  val glassSurface: Color = DeepNavyCard,
  val glassBorder: Color = Color(0x552B6CE0),
  val customBgPath: String = "",
  val customBgDimAlpha: Float = 0.58f,
  val customBgCardOpacity: Float = 0.88f,
) {
  val hasCustomBackground: Boolean
    get() = customBgPath.isNotBlank()
}

val LocalCosmicColors = staticCompositionLocalOf { CosmicExtendedColors() }

private fun makeLightScheme(
  primary: Color,
  primaryContainer: Color,
  onPrimaryContainer: Color,
  secondary: Color,
  secondaryContainer: Color,
  onSecondaryContainer: Color,
  tertiary: Color,
  bg: Color,
  surfaceVariant: Color,
  outline: Color,
): ColorScheme =
  lightColorScheme(
    primary = primary,
    onPrimary = PureWhite,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = PureWhite,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = PureWhite,
    tertiaryContainer = primaryContainer,
    onTertiaryContainer = onPrimaryContainer,
    background = bg,
    onBackground = Color(0xFF0A1D3B),
    surface = PureWhite,
    onSurface = Color(0xFF0A1D3B),
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = outline,
    error = UrgentCoral,
    onError = PureWhite,
  )

private fun makeDarkScheme(
  primary: Color,
  onPrimary: Color,
  primaryContainer: Color,
  onPrimaryContainer: Color,
  secondary: Color,
  secondaryContainer: Color,
  tertiary: Color,
  bg: Color,
  surface: Color,
  surfaceVariant: Color,
  outline: Color,
): ColorScheme =
  darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color(0xFF1E1400),
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = tertiary,
    onTertiary = Color(0xFF042633),
    tertiaryContainer = primaryContainer,
    onTertiaryContainer = onPrimaryContainer,
    background = bg,
    onBackground = Color(0xFFF4F8FF),
    surface = surface,
    onSurface = Color(0xFFF4F8FF),
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = Color(0xFFB3C5DE),
    outline = outline,
    error = Color(0xFFF87171),
    onError = Color(0xFF3F0A0A),
  )

private fun cosmicLight(): ColorScheme =
  makeLightScheme(
    primary = RoyalBlue,
    primaryContainer = SkyBlue,
    onPrimaryContainer = Color(0xFF0A2A66),
    secondary = Color(0xFFB8861A),
    secondaryContainer = Color(0xFFFFF4D6),
    onSecondaryContainer = Color(0xFF4A3200),
    tertiary = Color(0xFF0284C7),
    bg = SoftGrayBg,
    surfaceVariant = Color(0xFFEBF1FA),
    outline = Color(0xFFD0DCEF),
  )

private fun cosmicDark(): ColorScheme =
  makeDarkScheme(
    primary = SkyBlueAccent,
    onPrimary = DeepNavy,
    primaryContainer = Color(0xFF14356B),
    onPrimaryContainer = SkyBlue,
    secondary = GoldAccent,
    secondaryContainer = Color(0xFF4A360B),
    tertiary = CosmicCyan,
    bg = DeepNavy,
    surface = DeepNavyCard,
    surfaceVariant = DeepNavyElevated,
    outline = Color(0xFF2B528C),
  )

private fun royalLight(): ColorScheme =
  makeLightScheme(
    primary = RoyalPrimary,
    primaryContainer = RoyalPrimaryContainer,
    onPrimaryContainer = RoyalOnPrimaryContainer,
    secondary = RoyalSecondary,
    secondaryContainer = RoyalSecondaryContainer,
    onSecondaryContainer = RoyalOnSecondaryContainer,
    tertiary = RoyalTertiary,
    bg = RoyalBgLight,
    surfaceVariant = RoyalSurfaceVariantLight,
    outline = RoyalOutlineLight,
  )

private fun royalDark(): ColorScheme =
  makeDarkScheme(
    primary = RoyalPrimaryDark,
    onPrimary = RoyalOnPrimaryDark,
    primaryContainer = RoyalPrimaryContainerDark,
    onPrimaryContainer = RoyalPrimaryContainer,
    secondary = AmberSecondaryDark,
    secondaryContainer = AmberContainerDark,
    tertiary = EmeraldPrimaryDark,
    bg = RoyalBgDark,
    surface = RoyalSurfaceDark,
    surfaceVariant = RoyalSurfaceVariantDark,
    outline = RoyalOutlineDark,
  )

private fun emeraldLight(): ColorScheme =
  makeLightScheme(
    primary = EmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = AmberSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = IndigoTertiary,
    bg = WarmBackground,
    surfaceVariant = WarmSurfaceVariant,
    outline = OutlineSubtle,
  )

private fun emeraldDark(): ColorScheme =
  makeDarkScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = AmberSecondaryDark,
    secondaryContainer = AmberContainerDark,
    tertiary = IndigoTertiaryDark,
    bg = SlateBackgroundDark,
    surface = SlateSurfaceDark,
    surfaceVariant = SlateSurfaceVariantDark,
    outline = OutlineSubtleDark,
  )

private fun oceanLight(): ColorScheme =
  makeLightScheme(
    primary = OceanPrimary,
    primaryContainer = OceanPrimaryContainer,
    onPrimaryContainer = OceanOnPrimaryContainer,
    secondary = OceanSecondary,
    secondaryContainer = OceanSecondaryContainer,
    onSecondaryContainer = Color(0xFF4A1800),
    tertiary = RoyalPrimary,
    bg = OceanBgLight,
    surfaceVariant = OceanSurfaceVariantLight,
    outline = OceanOutlineLight,
  )

private fun oceanDark(): ColorScheme =
  makeDarkScheme(
    primary = OceanPrimaryDark,
    onPrimary = OceanOnPrimaryDark,
    primaryContainer = OceanContainerDark,
    onPrimaryContainer = OceanPrimaryContainer,
    secondary = AmberSecondaryDark,
    secondaryContainer = AmberContainerDark,
    tertiary = RoyalPrimaryDark,
    bg = OceanBgDark,
    surface = OceanSurfaceDark,
    surfaceVariant = OceanSurfaceVariantDark,
    outline = OceanOutlineDark,
  )

private fun berryLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFFBE185D),
    primaryContainer = Color(0xFFFCE7F3),
    onPrimaryContainer = Color(0xFF500724),
    secondary = Color(0xFF7C3AED),
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF0284C7),
    bg = Color(0xFFFDF5F9),
    surfaceVariant = Color(0xFFF5E6EE),
    outline = Color(0xFFE7CEDC),
  )

private fun berryDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFFF472B6),
    onPrimary = Color(0xFF500724),
    primaryContainer = Color(0xFF6B1540),
    onPrimaryContainer = Color(0xFFFCE7F3),
    secondary = Color(0xFFC4B5FD),
    secondaryContainer = Color(0xFF3E1F7A),
    tertiary = Color(0xFF7DD3FC),
    bg = Color(0xFF1D0D1A),
    surface = Color(0xFF2B1526),
    surfaceVariant = Color(0xFF3B1F35),
    outline = Color(0xFF5C3152),
  )

private fun amberLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFFB45309),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFF0F766E),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = Color(0xFFD97706),
    bg = Color(0xFFFFFBF4),
    surfaceVariant = Color(0xFFF7EEDF),
    outline = Color(0xFFE6D5B8),
  )

private fun amberDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = Color(0xFF451A03),
    primaryContainer = Color(0xFF5C3409),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFF5EEAD4),
    secondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFFCD34D),
    bg = Color(0xFF1A140B),
    surface = Color(0xFF261E11),
    surfaceVariant = Color(0xFF362A18),
    outline = Color(0xFF544225),
  )

private fun crimsonLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFFB91C1C),
    primaryContainer = Color(0xFFFEE2E2),
    onPrimaryContainer = Color(0xFF450A0A),
    secondary = Color(0xFF334155),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFEA580C),
    bg = Color(0xFFFCF6F6),
    surfaceVariant = Color(0xFFF3E7E7),
    outline = Color(0xFFE5CECE),
  )

private fun crimsonDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFFF87171),
    onPrimary = Color(0xFF450A0A),
    primaryContainer = Color(0xFF631919),
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = Color(0xFFCBD5E1),
    secondaryContainer = Color(0xFF334155),
    tertiary = Color(0xFFFDBA74),
    bg = Color(0xFF1D0E10),
    surface = Color(0xFF291618),
    surfaceVariant = Color(0xFF382023),
    outline = Color(0xFF573337),
  )

private fun forestLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFF15803D),
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFFCA8A04),
    secondaryContainer = Color(0xFFFEF9C3),
    onSecondaryContainer = Color(0xFF422006),
    tertiary = Color(0xFF0D9488),
    bg = Color(0xFFF5FAF6),
    surfaceVariant = Color(0xFFE6F2E9),
    outline = Color(0xFFC8E0CE),
  )

private fun forestDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFFFACC15),
    secondaryContainer = Color(0xFF4D3B09),
    tertiary = Color(0xFF5EEAD4),
    bg = Color(0xFF0B1A11),
    surface = Color(0xFF13261B),
    surfaceVariant = Color(0xFF1C3627),
    outline = Color(0xFF2E543E),
  )

private fun midnightTealLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFF0F766E),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = Color(0xFFEAB308),
    bg = Color(0xFFF3FAFA),
    surfaceVariant = Color(0xFFE2F2F1),
    outline = Color(0xFFC1DFDD),
  )

private fun midnightTealDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    secondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFFDE047),
    bg = Color(0xFF081A1A),
    surface = Color(0xFF102626),
    surfaceVariant = Color(0xFF183636),
    outline = Color(0xFF295454),
  )

private fun sunsetCoralLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFFC2410C),
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFFD97706),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFFBE185D),
    bg = Color(0xFFFFF8F4),
    surfaceVariant = Color(0xFFF8EBE3),
    outline = Color(0xFFE7CFC0),
  )

private fun sunsetCoralDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFFFB923C),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF6B280D),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFBBF24),
    secondaryContainer = Color(0xFF543308),
    tertiary = Color(0xFFF472B6),
    bg = Color(0xFF1D110A),
    surface = Color(0xFF291A11),
    surfaceVariant = Color(0xFF392519),
    outline = Color(0xFF593B28),
  )

private fun lavenderLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFF6D28D9),
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFFDB2777),
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF500724),
    tertiary = Color(0xFF2563EB),
    bg = Color(0xFFF8F6FE),
    surfaceVariant = Color(0xFFECE7FA),
    outline = Color(0xFFD8CEEE),
  )

private fun lavenderDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFF472B6),
    secondaryContainer = Color(0xFF701A4E),
    tertiary = Color(0xFF60A5FA),
    bg = Color(0xFF140D24),
    surface = Color(0xFF1E1534),
    surfaceVariant = Color(0xFF2B2047),
    outline = Color(0xFF44346B),
  )

private fun graphiteLight(): ColorScheme =
  makeLightScheme(
    primary = Color(0xFF334155),
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = RoyalBlue,
    secondaryContainer = SkyBlue,
    onSecondaryContainer = Color(0xFF0A2A66),
    tertiary = Color(0xFF0284C7),
    bg = Color(0xFFF4F6F9),
    surfaceVariant = Color(0xFFE6EAF0),
    outline = Color(0xFFCBD5E1),
  )

private fun graphiteDark(): ColorScheme =
  makeDarkScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF334155),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = GoldAccent,
    secondaryContainer = Color(0xFF423212),
    tertiary = Color(0xFF38BDF8),
    bg = Color(0xFF0F1318),
    surface = Color(0xFF181E26),
    surfaceVariant = Color(0xFF242D38),
    outline = Color(0xFF394657),
  )

val DuroosyShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

private fun scaledTypography(scale: Float): androidx.compose.material3.Typography {
  val clamped = scale.coerceIn(0.85f, 1.25f)
  if (clamped == 1.0f) return DuroosyTypography
  return DuroosyTypography.copy(
    displaySmall =
      DuroosyTypography.displaySmall.copy(
        fontSize = DuroosyTypography.displaySmall.fontSize * clamped,
        lineHeight = DuroosyTypography.displaySmall.lineHeight * clamped,
      ),
    headlineMedium =
      DuroosyTypography.headlineMedium.copy(
        fontSize = DuroosyTypography.headlineMedium.fontSize * clamped,
        lineHeight = DuroosyTypography.headlineMedium.lineHeight * clamped,
      ),
    headlineSmall =
      DuroosyTypography.headlineSmall.copy(
        fontSize = DuroosyTypography.headlineSmall.fontSize * clamped,
        lineHeight = DuroosyTypography.headlineSmall.lineHeight * clamped,
      ),
    titleLarge =
      DuroosyTypography.titleLarge.copy(
        fontSize = DuroosyTypography.titleLarge.fontSize * clamped,
        lineHeight = DuroosyTypography.titleLarge.lineHeight * clamped,
      ),
    titleMedium =
      DuroosyTypography.titleMedium.copy(
        fontSize = DuroosyTypography.titleMedium.fontSize * clamped,
        lineHeight = DuroosyTypography.titleMedium.lineHeight * clamped,
      ),
    titleSmall =
      DuroosyTypography.titleSmall.copy(
        fontSize = DuroosyTypography.titleSmall.fontSize * clamped,
        lineHeight = DuroosyTypography.titleSmall.lineHeight * clamped,
      ),
    bodyLarge =
      DuroosyTypography.bodyLarge.copy(
        fontSize = DuroosyTypography.bodyLarge.fontSize * clamped,
        lineHeight = DuroosyTypography.bodyLarge.lineHeight * clamped,
      ),
    bodyMedium =
      DuroosyTypography.bodyMedium.copy(
        fontSize = DuroosyTypography.bodyMedium.fontSize * clamped,
        lineHeight = DuroosyTypography.bodyMedium.lineHeight * clamped,
      ),
    bodySmall =
      DuroosyTypography.bodySmall.copy(
        fontSize = DuroosyTypography.bodySmall.fontSize * clamped,
        lineHeight = DuroosyTypography.bodySmall.lineHeight * clamped,
      ),
    labelLarge =
      DuroosyTypography.labelLarge.copy(
        fontSize = DuroosyTypography.labelLarge.fontSize * clamped,
        lineHeight = DuroosyTypography.labelLarge.lineHeight * clamped,
      ),
    labelMedium =
      DuroosyTypography.labelMedium.copy(
        fontSize = DuroosyTypography.labelMedium.fontSize * clamped,
        lineHeight = DuroosyTypography.labelMedium.lineHeight * clamped,
      ),
    labelSmall =
      DuroosyTypography.labelSmall.copy(
        fontSize = DuroosyTypography.labelSmall.fontSize * clamped,
        lineHeight = DuroosyTypography.labelSmall.lineHeight * clamped,
      ),
  )
}

@Composable
fun DuroosyTheme(
  themeStyle: AppThemeStyle = AppThemeStyle.COSMIC_VIOLET,
  darkMode: DarkModePreference = DarkModePreference.DARK,
  uiDensity: UiDensityMode = UiDensityMode.COMFORTABLE,
  fontScale: Float = 1.0f,
  reduceMotion: Boolean = false,
  dynamicColorEnabled: Boolean = false,
  customBgPath: String = "",
  customBgDimAlpha: Float = 0.58f,
  customBgCardOpacity: Float = 0.88f,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (darkMode) {
      DarkModePreference.SYSTEM -> isSystemInDarkTheme()
      DarkModePreference.LIGHT -> false
      DarkModePreference.DARK -> true
    }

  val context = LocalContext.current
  val colorScheme =
    if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      when (themeStyle) {
        AppThemeStyle.COSMIC_VIOLET -> if (useDark) cosmicDark() else cosmicLight()
        AppThemeStyle.ROYAL_INDIGO -> if (useDark) royalDark() else royalLight()
        AppThemeStyle.EMERALD_STUDIO -> if (useDark) emeraldDark() else emeraldLight()
        AppThemeStyle.OCEAN_CYAN -> if (useDark) oceanDark() else oceanLight()
        AppThemeStyle.ROSE_BERRY -> if (useDark) berryDark() else berryLight()
        AppThemeStyle.AMBER_GOLD -> if (useDark) amberDark() else amberLight()
        AppThemeStyle.CRIMSON_PRO -> if (useDark) crimsonDark() else crimsonLight()
        AppThemeStyle.FOREST_MINT -> if (useDark) forestDark() else forestLight()
        AppThemeStyle.MIDNIGHT_TEAL -> if (useDark) midnightTealDark() else midnightTealLight()
        AppThemeStyle.SUNSET_CORAL -> if (useDark) sunsetCoralDark() else sunsetCoralLight()
        AppThemeStyle.LAVENDER_DREAM -> if (useDark) lavenderDark() else lavenderLight()
        AppThemeStyle.GRAPHITE_MONO -> if (useDark) graphiteDark() else graphiteLight()
      }
    }

  val hasCustomBg = customBgPath.isNotBlank()
  val cardAlpha =
    if (hasCustomBg) customBgCardOpacity.coerceIn(0.68f, 0.98f)
    else if (useDark) 0.92f else 0.98f

  val extended =
    CosmicExtendedColors(
      isDark = useDark,
      auroraPrimary = colorScheme.primary,
      auroraSecondary = colorScheme.secondary,
      auroraCyan = colorScheme.tertiary,
      auroraGold = if (useDark) GoldAccent else Color(0xFFD97706),
      glassSurface = colorScheme.surface.copy(alpha = cardAlpha),
      glassBorder =
        if (useDark) colorScheme.primary.copy(alpha = 0.34f)
        else colorScheme.outline.copy(alpha = 0.8f),
      customBgPath = customBgPath,
      customBgDimAlpha = customBgDimAlpha.coerceIn(0.2f, 0.88f),
      customBgCardOpacity = customBgCardOpacity.coerceIn(0.65f, 0.98f),
    )

  val uiConfig = DuroosyUiConfig.from(uiDensity, fontScale, reduceMotion)

  CompositionLocalProvider(
    LocalCosmicColors provides extended,
    LocalDuroosyUiConfig provides uiConfig,
    // CRITICAL: guarantee readable default text/icon color everywhere, even outside Surface!
    LocalContentColor provides colorScheme.onBackground,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = scaledTypography(fontScale),
      shapes = DuroosyShapes,
      content = content,
    )
  }
}
