package com.example.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatTransferRate
import com.example.ui.model.SpeedMonitorHistory
import com.example.ui.model.SpeedSamplePoint
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme

@Composable
fun SpeedMonitorPanel(
  history: SpeedMonitorHistory,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val dlColor = colors.chartSystemGreen
  val ulColor = colors.chartAppBlue
  val cardShape = RoundedCornerShape(MiesDimens.radiusButton)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(MiesDimens.space2),
  ) {
    // Legend Strip
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(cardShape)
          .background(colors.surface)
          .border(MiesDimens.borderWidth, colors.border, cardShape)
          .padding(horizontal = MiesDimens.space2, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SpeedLegendSwatch(
          color = dlColor.copy(alpha = 0.50f),
          border = dlColor,
          label = "↓ ${strings.downloadLabel}",
        )
        SpeedLegendSwatch(
          color = ulColor.copy(alpha = 0.50f),
          border = ulColor,
          label = "↑ ${strings.uploadLabel}",
        )
      }
      Text(
        text = strings.speedAvgWindow,
        style = MiesTheme.typography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
        color = colors.accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // Dual-Series Rolling 8s Moving Average Chart Card
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .testTag("speed_monitor_card")
          .clip(cardShape)
          .background(colors.surface)
          .border(MiesDimens.borderWidth, colors.border, cardShape)
          .padding(MiesDimens.space2),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.speedMonitor,
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "↓ ${formatTransferRate(history.currentAvgDownloadBps)} · ↑ ${formatTransferRate(history.currentAvgUploadBps)}",
          style =
            MiesTheme.typography.caption.copy(
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Medium,
              fontFeatureSettings = "tnum",
            ),
          color = colors.accent,
          maxLines = 1,
        )
      }

      SpeedTimelineChart(
        points = history.points,
        peakScaleBps = history.peakScaleBps,
        downloadColor = dlColor,
        uploadColor = ulColor,
        modifier = Modifier.fillMaxWidth().height(96.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${strings.speedScaleLabel}: ${formatTransferRate(history.peakScaleBps)}",
          style = MiesTheme.typography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
          color = colors.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "30s",
          style = MiesTheme.typography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
          color = colors.textTertiary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun SpeedLegendSwatch(color: Color, border: Color, label: String) {
  val colors = MiesTheme.colors
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier =
        Modifier.size(10.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(color)
          .border(1.dp, border, RoundedCornerShape(2.dp))
    )
    Spacer(Modifier.width(4.dp))
    Text(
      text = label,
      style = MiesTheme.typography.caption,
      color = colors.textSecondary,
    )
  }
}

@Composable
private fun SpeedTimelineChart(
  points: List<SpeedSamplePoint>,
  peakScaleBps: Long,
  downloadColor: Color,
  uploadColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val chartShape = RoundedCornerShape(MiesDimens.radiusSmall)
  val maxSamples = 60

  val dlFill = downloadColor.copy(alpha = 0.50f)
  val ulFill = uploadColor.copy(alpha = 0.50f)
  val gridColor = colors.divider.copy(alpha = 0.7f)

  Canvas(
    modifier =
      modifier
        .clip(chartShape)
        .background(colors.background)
        .border(MiesDimens.borderWidth, colors.border, chartShape)
  ) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val strokePx = 1.5.dp.toPx()
    val gridPx = 0.8.dp.toPx()
    val padY = 2.dp.toPx()
    val usableH = (h - 2f * padY).coerceAtLeast(1f)
    val scale = peakScaleBps.coerceAtLeast(1L).toFloat()

    // Crisp 4x6 grid matching ResourceUsagePanel
    for (row in 1..3) {
      val y = h * (row / 4f)
      drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = gridPx)
    }
    for (col in 1..5) {
      val x = w * (col / 6f)
      drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = gridPx)
    }

    if (points.isEmpty()) return@Canvas

    val count = points.size
    val stepX = w / (maxSamples - 1).coerceAtLeast(1)
    val startSlot = (maxSamples - count).coerceAtLeast(0)

    fun xFor(index: Int): Float = ((startSlot + index) * stepX).coerceIn(0f, w)
    fun yFor(bps: Long): Float {
      val fraction = (bps.coerceAtLeast(0L).toFloat() / scale).coerceIn(0f, 1f)
      return (h - padY) - usableH * fraction
    }

    if (count == 1) {
      val p = points[0]
      val x0 = (w - stepX).coerceAtLeast(0f)
      val yUl = yFor(p.avgUploadBps)
      val yDl = yFor(p.avgDownloadBps)
      val ulSingleFill =
        Path().apply {
          moveTo(x0, yUl)
          lineTo(w, yUl)
          lineTo(w, h)
          lineTo(x0, h)
          close()
        }
      drawPath(path = ulSingleFill, color = ulFill)
      drawLine(uploadColor, Offset(x0, yUl), Offset(w, yUl), strokeWidth = strokePx)

      val dlSingleFill =
        Path().apply {
          moveTo(x0, yDl)
          lineTo(w, yDl)
          lineTo(w, h)
          lineTo(x0, h)
          close()
        }
      drawPath(path = dlSingleFill, color = dlFill)
      drawLine(downloadColor, Offset(x0, yDl), Offset(w, yDl), strokeWidth = strokePx)
      return@Canvas
    }

    fun drawSeries(
      fillColor: Color,
      strokeColor: Color,
      valueSelector: (SpeedSamplePoint) -> Long,
    ) {
      val fillPath = Path()
      val linePath = Path()
      for (i in 0 until count) {
        val x = xFor(i)
        val y = yFor(valueSelector(points[i]))
        if (i == 0) {
          fillPath.moveTo(x, y)
          linePath.moveTo(x, y)
        } else {
          fillPath.lineTo(x, y)
          linePath.lineTo(x, y)
        }
      }
      fillPath.lineTo(xFor(count - 1), h)
      fillPath.lineTo(xFor(0), h)
      fillPath.close()

      drawPath(path = fillPath, color = fillColor)
      drawPath(
        path = linePath,
        color = strokeColor,
        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }

    // Draw Upload first, then Download on top; each with 50% opacity area fill down to baseline 0
    drawSeries(fillColor = ulFill, strokeColor = uploadColor) { it.avgUploadBps }
    drawSeries(fillColor = dlFill, strokeColor = downloadColor) { it.avgDownloadBps }
  }
}
