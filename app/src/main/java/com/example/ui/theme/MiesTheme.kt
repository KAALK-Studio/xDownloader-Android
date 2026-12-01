package com.example.ui.theme

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.ui.model.AppBuildFeatures
import com.example.ui.model.AppLanguage
import com.example.ui.model.EnglishStrings
import com.example.ui.model.LocalMiesStrings
import com.example.ui.model.MiesStrings
import com.example.ui.model.PersianStrings

object MiesTheme {
  val colors: MiesColors
    @Composable @ReadOnlyComposable get() = LocalMiesColors.current

  val typography: MiesTypographyTokens
    @Composable @ReadOnlyComposable get() = LocalMiesTypography.current

  val strings: MiesStrings
    @Composable @ReadOnlyComposable get() = LocalMiesStrings.current
}

@Composable
fun MiesTheme(
  themeMode: MiesThemeMode = MiesThemeMode.SYSTEM,
  accent: MiesAccent = MiesAccent.MUTED_BLUE,
  language: AppLanguage = AppLanguage.ENGLISH,
  content: @Composable () -> Unit,
) {
  val effectiveLanguage =
    if (AppBuildFeatures.ENABLE_LANGUAGE_SWITCHER == 1) language else AppLanguage.ENGLISH
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      MiesThemeMode.SYSTEM -> systemDark
      MiesThemeMode.LIGHT -> false
      MiesThemeMode.DARK -> true
    }

  val miesColors =
    remember(isDark, accent) {
      if (isDark) MiesPalettes.dark(accent) else MiesPalettes.light(accent)
    }

  val fontFamily =
    if (effectiveLanguage == AppLanguage.PERSIAN) VazirmatnFontFamily else FontFamily.SansSerif
  val miesTypography = remember(fontFamily) { MiesTypographyTokens(fontFamily = fontFamily) }
  val miesStrings =
    if (effectiveLanguage == AppLanguage.PERSIAN) PersianStrings else EnglishStrings
  val layoutDirection =
    if (effectiveLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  val materialColorScheme =
    remember(miesColors) {
      if (miesColors.isDark) {
        darkColorScheme(
          primary = miesColors.accent,
          onPrimary = miesColors.onAccent,
          primaryContainer = miesColors.accentContainer,
          onPrimaryContainer = miesColors.textPrimary,
          secondary = miesColors.iconPrimary,
          onSecondary = miesColors.background,
          secondaryContainer = miesColors.surfaceElevated,
          onSecondaryContainer = miesColors.textPrimary,
          tertiary = miesColors.iconSecondary,
          onTertiary = miesColors.background,
          background = miesColors.background,
          onBackground = miesColors.textPrimary,
          surface = miesColors.surface,
          onSurface = miesColors.textPrimary,
          surfaceVariant = miesColors.surfaceElevated,
          onSurfaceVariant = miesColors.textSecondary,
          surfaceTint = Color.Unspecified,
          surfaceBright = miesColors.surfaceElevated,
          surfaceDim = miesColors.background,
          surfaceContainerLowest = miesColors.background,
          surfaceContainerLow = miesColors.background,
          surfaceContainer = miesColors.surface,
          surfaceContainerHigh = miesColors.surfaceElevated,
          surfaceContainerHighest = miesColors.surfaceElevated,
          outline = miesColors.border,
          outlineVariant = miesColors.divider,
          scrim = miesColors.background,
          error = miesColors.textPrimary,
          onError = miesColors.background,
        )
      } else {
        lightColorScheme(
          primary = miesColors.accent,
          onPrimary = miesColors.onAccent,
          primaryContainer = miesColors.accentContainer,
          onPrimaryContainer = miesColors.textPrimary,
          secondary = miesColors.iconPrimary,
          onSecondary = miesColors.background,
          secondaryContainer = miesColors.surfaceElevated,
          onSecondaryContainer = miesColors.textPrimary,
          tertiary = miesColors.iconSecondary,
          onTertiary = miesColors.background,
          background = miesColors.background,
          onBackground = miesColors.textPrimary,
          surface = miesColors.surface,
          onSurface = miesColors.textPrimary,
          surfaceVariant = miesColors.surfaceElevated,
          onSurfaceVariant = miesColors.textSecondary,
          surfaceTint = Color.Unspecified,
          surfaceBright = miesColors.surfaceElevated,
          surfaceDim = miesColors.background,
          surfaceContainerLowest = miesColors.surfaceElevated,
          surfaceContainerLow = miesColors.surface,
          surfaceContainer = miesColors.surface,
          surfaceContainerHigh = miesColors.surfaceElevated,
          surfaceContainerHighest = miesColors.surfaceElevated,
          outline = miesColors.border,
          outlineVariant = miesColors.divider,
          scrim = miesColors.textPrimary,
          error = miesColors.textPrimary,
          onError = miesColors.background,
        )
      }
    }

  val materialTypography =
    remember(miesTypography) {
      Typography(
        displayLarge = miesTypography.display,
        displayMedium = miesTypography.display,
        displaySmall = miesTypography.display,
        headlineLarge = miesTypography.pageTitle,
        headlineMedium = miesTypography.pageTitle,
        headlineSmall = miesTypography.pageTitle,
        titleLarge = miesTypography.pageTitle,
        titleMedium = miesTypography.sectionTitle,
        titleSmall = miesTypography.sectionTitle,
        bodyLarge = miesTypography.bodyLarge,
        bodyMedium = miesTypography.body,
        bodySmall = miesTypography.secondary,
        labelLarge = miesTypography.button,
        labelMedium = miesTypography.secondary,
        labelSmall = miesTypography.caption,
      )
    }

  val materialShapes =
    remember {
      Shapes(
        extraSmall = RoundedCornerShape(MiesDimens.radiusSmall),
        small = RoundedCornerShape(MiesDimens.radiusButton),
        medium = RoundedCornerShape(MiesDimens.radiusCard),
        large = RoundedCornerShape(MiesDimens.radiusPanel),
        extraLarge = RoundedCornerShape(MiesDimens.radiusDialog),
      )
    }

  val view = LocalView.current
  if (!view.isInEditMode) {
    LaunchedEffect(themeMode, view) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val uim = view.context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val targetNightMode =
          when (themeMode) {
            MiesThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            MiesThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            MiesThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
          }
        runCatching { uim?.setApplicationNightMode(targetNightMode) }
      }
    }
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        window.setBackgroundDrawable(ColorDrawable(miesColors.background.toArgb()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          window.isStatusBarContrastEnforced = false
          window.isNavigationBarContrastEnforced = false
        }
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
      }
    }
  }

  CompositionLocalProvider(
    LocalMiesColors provides miesColors,
    LocalMiesTypography provides miesTypography,
    LocalMiesStrings provides miesStrings,
    LocalLayoutDirection provides layoutDirection,
  ) {
    MaterialTheme(
      colorScheme = materialColorScheme,
      typography = materialTypography,
      shapes = materialShapes,
    ) {
      CompositionLocalProvider(LocalContentColor provides miesColors.textPrimary) {
        ProvideTextStyle(value = miesTypography.body, content = content)
      }
    }
  }
}
