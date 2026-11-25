package com.example.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MiesDisplaySafePadding
import com.example.ui.components.MiesIcons
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme

/**
 * Non-scrolling two-line MIES Status Bar:
 * - Left: active/total downloads (or selected count) on line 1;
 *         [dlSpeed] [dlIcon]  • (bold)  [ulIcon] [ulSpeed] (protected in LTR) on line 2.
 * - Right: Scheduler on line 1, Speed Limit on line 2.
 */
@Composable
fun MiesStatusBar(
  activeCount: Int,
  downloadingCount: Int,
  seedingCount: Int,
  totalCount: Int,
  selectedCount: Int,
  limitSummary: String,
  schedulerActive: Boolean,
  schedulerWindowLabel: String,
  safePadding: MiesDisplaySafePadding,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings

  val dlSpeedLabel =
    when {
      downloadingCount == 0 -> "0 B/s"
      downloadingCount == 1 -> "4.8 MB/s"
      else -> "6.7 MB/s"
    }
  val uploadStreams = downloadingCount + seedingCount
  val ulSpeedLabel =
    when {
      uploadStreams == 0 -> "0 B/s"
      seedingCount > 0 && downloadingCount == 0 -> "180 KB/s"
      uploadStreams == 1 -> "112 KB/s"
      else -> "292 KB/s"
    }

  val isUnlimited = limitSummary == "Unlimited"
  val localizedLimitSummary = if (isUnlimited) strings.unlimited else limitSummary

  val statusCaptionStyle =
    MiesTheme.typography.caption.copy(
      fontSize = 10.5.sp,
      lineHeight = 14.sp,
      fontFeatureSettings = "tnum",
    )

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(colors.background)
        .padding(bottom = safePadding.bottomInset),
  ) {
    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = MiesDimens.statusBarMinHeight)
          .padding(
            start = maxOf(MiesDimens.space3, safePadding.bottomStart),
            end = maxOf(MiesDimens.space3, safePadding.bottomEnd),
            top = 6.dp,
            bottom = 6.dp,
          ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Left 2-line column: Active / Total + [dlSpeed] [dlIcon] • [ulIcon] [ulSpeed]
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        val countText =
          if (selectedCount > 0) {
            "$selectedCount ${strings.selectedShort} · $activeCount ${strings.activeWord} · $totalCount ${strings.totalWord}"
          } else {
            "$activeCount ${strings.activeWord} · $totalCount ${strings.totalWord}"
          }
        Text(
          text = countText,
          style = statusCaptionStyle.copy(fontWeight = FontWeight.Medium),
          color = if (selectedCount > 0) colors.accent else colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        val dlColor = if (downloadingCount > 0) colors.accent else colors.textSecondary
        val ulColor = if (uploadStreams > 0) colors.accent else colors.textSecondary
        // Protect [dlSpeed] [dlIcon] • [ulIcon] [ulSpeed] from BiDi inversion in RTL
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = dlSpeedLabel,
              style = statusCaptionStyle,
              color = dlColor,
              maxLines = 1,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
              imageVector = MiesIcons.ArrowDown,
              contentDescription = strings.downloadLabel,
              tint = dlColor,
              modifier = Modifier.size(12.dp),
            )
            Box(
              modifier =
                Modifier.padding(horizontal = 7.dp)
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(if (activeCount > 0) colors.textPrimary else colors.textSecondary)
            )
            Icon(
              imageVector = MiesIcons.ArrowUp,
              contentDescription = strings.uploadLabel,
              tint = ulColor,
              modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = ulSpeedLabel,
              style = statusCaptionStyle,
              color = ulColor,
              maxLines = 1,
            )
          }
        }
      }

      Spacer(Modifier.width(MiesDimens.space2))

      // Right 2-line column: Scheduler on top, Speed Limit on bottom
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = if (schedulerActive) "${strings.schedPrefix}: $schedulerWindowLabel" else strings.noSchedule,
          style = statusCaptionStyle.copy(fontWeight = FontWeight.Medium),
          color = if (schedulerActive) colors.accent else colors.textTertiary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${strings.limitPrefix}: $localizedLimitSummary",
          style = statusCaptionStyle,
          color = if (!isUnlimited) colors.accent else colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
