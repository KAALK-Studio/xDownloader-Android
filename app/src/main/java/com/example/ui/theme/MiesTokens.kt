package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val VazirmatnFontFamily =
  FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
  )

enum class MiesThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class MiesAccent(
  val label: String,
  val hexLabel: String,
  val baseColor: Color,
  val lightActionColor: Color,
) {
  SAGE_GREEN("Sage Green", "#829A86", Color(0xFF829A86), Color(0xFF637B67)),
  MUTED_BLUE("Muted Blue", "#718DA8", Color(0xFF718DA8), Color(0xFF56728D)),
  TERRACOTTA("Terracotta", "#B98270", Color(0xFFB98270), Color(0xFF9C6655)),
  OLIVE("Olive", "#92966B", Color(0xFF92966B), Color(0xFF73774E)),
  LAVENDER("Lavender", "#9387A8", Color(0xFF9387A8), Color(0xFF75698A)),
  MUTED_TEAL("Muted Teal", "#659A96", Color(0xFF659A96), Color(0xFF4B7D79)),
  DUSTY_ROSE("Dusty Rose", "#B98591", Color(0xFFB98591), Color(0xFF9A6874)),
  SOFT_AMBER("Soft Amber", "#B39360", Color(0xFFB39360), Color(0xFF937544)),
}

@Immutable
data class MiesColors(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceElevated: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textTertiary: Color,
  val border: Color,
  val divider: Color,
  val disabled: Color,
  val iconPrimary: Color,
  val iconSecondary: Color,
  val accent: Color,
  val accentContainer: Color,
  val onAccent: Color,
  val selectedSurface: Color,
  val chartAppBlue: Color,
  val chartSystemGreen: Color,
)

/**
 * MIES Design Language v2.3 Neutral Granite & Deep Granite Palettes (Section 3.1).
 * Strictly uses only the 11 Granite / Deep Granite tokens plus the single active accent color.
 */
object MiesPalettes {
  fun light(accent: MiesAccent): MiesColors {
    val accentMain = accent.lightActionColor
    return MiesColors(
      isDark = false,
      background = Color(0xFFE7E7E5),
      surface = Color(0xFFEEEEEC),
      surfaceElevated = Color(0xFFF3F3F1),
      textPrimary = Color(0xFF333331),
      textSecondary = Color(0xFF686865),
      textTertiary = Color(0xFF8A8A86),
      border = Color(0xFFC9C9C5),
      divider = Color(0xFFD8D8D4),
      disabled = Color(0xFFB8B8B3),
      iconPrimary = Color(0xFF555550),
      iconSecondary = Color(0xFF858580),
      accent = accentMain,
      accentContainer = accentMain.copy(alpha = 0.16f),
      onAccent = Color(0xFFF3F3F1),
      selectedSurface = accentMain.copy(alpha = 0.10f),
      chartAppBlue = Color(0xFF4F8CC2),
      chartSystemGreen = Color(0xFF539B6D),
    )
  }

  fun dark(accent: MiesAccent): MiesColors {
    val accentMain = accent.baseColor
    return MiesColors(
      isDark = true,
      background = Color(0xFF292A29),
      surface = Color(0xFF323332),
      surfaceElevated = Color(0xFF3B3C3A),
      textPrimary = Color(0xFFE4E4E0),
      textSecondary = Color(0xFFB0B0AA),
      textTertiary = Color(0xFF8D8D87),
      border = Color(0xFF555651),
      divider = Color(0xFF41423F),
      disabled = Color(0xFF666760),
      iconPrimary = Color(0xFFD0D0CA),
      iconSecondary = Color(0xFFA2A29B),
      accent = accentMain,
      accentContainer = accentMain.copy(alpha = 0.20f),
      onAccent = Color(0xFF292A29),
      selectedSurface = accentMain.copy(alpha = 0.12f),
      chartAppBlue = Color(0xFF6DA8D6),
      chartSystemGreen = Color(0xFF72B588),
    )
  }
}

object MiesDimens {
  val borderWidth = 1.dp

  // Corner Radius (MIES Section 4.2)
  val radiusSmall = 4.dp
  val radiusButton = 6.dp
  val radiusInput = 6.dp
  val radiusSmallContainer = 6.dp
  val radiusCard = 8.dp
  val radiusNavSelection = 8.dp
  val radiusDialog = 9.dp
  val radiusPanel = 9.dp

  // Spacing Scale (MIES Section 4.3)
  val space1 = 4.dp
  val space2 = 8.dp
  val space3 = 12.dp
  val space4 = 16.dp
  val space5 = 20.dp
  val space6 = 24.dp
  val space8 = 32.dp
  val space10 = 40.dp
  val space12 = 48.dp

  // Touch Targets (MIES Section 6 & 15)
  val minTouchTarget = 48.dp
  val statusBarMinHeight = 50.dp
}

@Immutable
data class MiesTypographyTokens(
  val fontFamily: FontFamily = FontFamily.SansSerif,
  val display: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 28.sp,
      lineHeight = 34.sp,
    ),
  val pageTitle: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 22.sp,
      lineHeight = 28.sp,
    ),
  val sectionTitle: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 22.sp,
    ),
  val bodyLarge: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 16.sp,
      lineHeight = 24.sp,
    ),
  val body: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
  val secondary: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
  val caption: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 11.sp,
      lineHeight = 14.sp,
    ),
  val button: TextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
      lineHeight = 18.sp,
    ),
)

val LocalMiesColors = staticCompositionLocalOf { MiesPalettes.light(MiesAccent.MUTED_BLUE) }
val LocalMiesTypography = staticCompositionLocalOf { MiesTypographyTokens() }
