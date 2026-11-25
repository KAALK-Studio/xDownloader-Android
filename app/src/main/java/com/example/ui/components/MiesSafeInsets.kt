package com.example.ui.components

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Immutable
data class MiesDisplaySafePadding(
  val topStart: Dp,
  val topEnd: Dp,
  val bottomStart: Dp,
  val bottomEnd: Dp,
  val cutoutStart: Dp,
  val cutoutEnd: Dp,
  val topInset: Dp,
  val bottomInset: Dp,
)

/**
 * Computes hardware-aware corner-safe insets using DisplayCutout, SystemBars, and API 31+
 * RoundedCorner radii so top bar & bottom Status Bar metrics never clip inside rounded corners,
 * while middle workspace panels keep uniform horizontal and vertical margins.
 */
@Composable
fun rememberMiesDisplaySafePadding(): MiesDisplaySafePadding {
  val view = LocalView.current
  val density = LocalDensity.current
  val layoutDir = LocalLayoutDirection.current

  val cutoutPadding = WindowInsets.displayCutout.asPaddingValues()
  val statusPadding = WindowInsets.statusBars.asPaddingValues()
  val navPadding = WindowInsets.navigationBars.asPaddingValues()

  val cutoutLeft = cutoutPadding.calculateStartPadding(layoutDir)
  val cutoutRight = cutoutPadding.calculateEndPadding(layoutDir)

  var topLeftRadiusDp = 0.dp
  var topRightRadiusDp = 0.dp
  var bottomLeftRadiusDp = 0.dp
  var bottomRightRadiusDp = 0.dp

  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val rootInsets = view.rootWindowInsets
    if (rootInsets != null) {
      with(density) {
        topLeftRadiusDp =
          (rootInsets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0).toDp()
        topRightRadiusDp =
          (rootInsets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0).toDp()
        bottomLeftRadiusDp =
          (rootInsets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0).toDp()
        bottomRightRadiusDp =
          (rootInsets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0).toDp()
      }
    }
  }

  val topStartCorner = max(topLeftRadiusDp.value * 0.35f, 8f).dp
  val topEndCorner = max(topRightRadiusDp.value * 0.35f, 8f).dp
  val bottomStartCorner = max(bottomLeftRadiusDp.value * 0.50f, 14f).dp
  val bottomEndCorner = max(bottomRightRadiusDp.value * 0.50f, 14f).dp

  val extraBottomFromCorner =
    max(
      max(bottomLeftRadiusDp.value, bottomRightRadiusDp.value) * 0.18f,
      0f,
    ).dp

  return MiesDisplaySafePadding(
    topStart = maxOf(cutoutLeft, topStartCorner),
    topEnd = maxOf(cutoutRight, topEndCorner),
    bottomStart = maxOf(cutoutLeft, bottomStartCorner),
    bottomEnd = maxOf(cutoutRight, bottomEndCorner),
    cutoutStart = cutoutLeft,
    cutoutEnd = cutoutRight,
    topInset = maxOf(statusPadding.calculateTopPadding(), cutoutPadding.calculateTopPadding()),
    bottomInset =
      maxOf(navPadding.calculateBottomPadding(), cutoutPadding.calculateBottomPadding()) +
        extraBottomFromCorner,
  )
}
