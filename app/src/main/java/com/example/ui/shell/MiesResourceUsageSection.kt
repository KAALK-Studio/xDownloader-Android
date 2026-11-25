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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.telemetry.ResourcePoint
import com.example.ui.telemetry.ResourceTelemetrySnapshot
import com.example.ui.telemetry.formatTelemetryBytes
import com.example.ui.telemetry.formatTelemetryRate
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import kotlin.math.roundToInt

@Composable
fun ResourceUsagePanel(
  snapshot: ResourceTelemetrySnapshot,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(MiesDimens.space2),
  ) {
    // Task Manager Color Legend (Blue 50% = App, Green 50% = System, Empty = Available)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(MiesDimens.radiusButton))
          .background(colors.surface)
          .border(MiesDimens.borderWidth, colors.border, RoundedCornerShape(MiesDimens.radiusButton))
          .padding(horizontal = MiesDimens.space2, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LegendSwatch(
          color = colors.chartAppBlue.copy(alpha = 0.50f),
          border = colors.chartAppBlue,
          label = strings.legendApp,
        )
        LegendSwatch(
          color = colors.chartSystemGreen.copy(alpha = 0.50f),
          border = colors.chartSystemGreen,
          label = strings.legendSystem,
        )
        LegendSwatch(
          color = colors.background,
          border = colors.border,
          label = strings.legendFree,
        )
      }
      Text(
        text = "0.5s",
        style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
        color = colors.accent,
      )
    }

    // 1. RAM
    val totalRam = snapshot.totalRamBytes.coerceAtLeast(1L)
    val sysRamPct = ((snapshot.systemUsedRamBytes.toDouble() / totalRam) * 100.0).roundToInt()
    ResourceGraphCard(
      title = strings.resRam,
      headline = "$sysRamPct% · ${formatTelemetryBytes(snapshot.totalRamBytes)}",
      points = snapshot.ramHistory,
      showAppBand = true,
      detailLine =
        "${strings.legendApp} ${formatTelemetryBytes(snapshot.appRamBytes)} · ${strings.resSysShort} ${formatTelemetryBytes(snapshot.systemUsedRamBytes)} · ${strings.legendFree} ${formatTelemetryBytes(snapshot.availableRamBytes)}",
      testTag = "resource_card_ram",
    )

    // 2. CPU
    val cpuHeadline =
      snapshot.systemCpuPercent?.let {
        "${strings.resSysShort} ${"%.0f".format(it)}% · ${strings.legendApp} ${"%.1f".format(snapshot.appCpuPercent)}%"
      } ?: "${strings.legendApp} ${"%.1f".format(snapshot.appCpuPercent)}%"
    val cpuDetail =
      if (snapshot.systemCpuPercent != null) {
        "${snapshot.cpuCores} ${strings.resCores} · ${snapshot.cpuSourceLabel} · ${strings.legendFree} ${"%.0f".format((100f - snapshot.systemCpuPercent).coerceAtLeast(0f))}%"
      } else {
        "${snapshot.cpuCores} ${strings.resCores} · ${strings.resAppCpuProcess} · ${snapshot.cpuSourceLabel}"
      }
    ResourceGraphCard(
      title = strings.resCpu,
      headline = cpuHeadline,
      points = snapshot.cpuHistory,
      showAppBand = true,
      detailLine = cpuDetail,
      testTag = "resource_card_cpu",
    )

    // 3. GPU
    val gpuHeadline =
      snapshot.systemGpuPercent?.let {
        "${strings.resSysShort} ${"%.0f".format(it)}% · ${strings.legendApp} ${"%.1f".format(snapshot.appGpuPercent)}%"
      } ?: "${strings.legendApp} ${"%.1f".format(snapshot.appGpuPercent)}%"
    val gpuDetail =
      if (snapshot.systemGpuPercent != null) {
        "${snapshot.gpuSourceLabel} · ${strings.legendFree} ${"%.0f".format((100f - snapshot.systemGpuPercent).coerceAtLeast(0f))}%"
      } else {
        "${strings.resAppRender} · ${snapshot.gpuSourceLabel}"
      }
    ResourceGraphCard(
      title = strings.resGpu,
      headline = gpuHeadline,
      points = snapshot.gpuHistory,
      showAppBand = true,
      detailLine = gpuDetail,
      testTag = "resource_card_gpu",
    )

    // 4. Network
    ResourceGraphCard(
      title = "${strings.resNetwork} (${snapshot.networkTransportLabel})",
      headline = "${strings.resSysShort} ${formatTelemetryRate(snapshot.sysNetBytesPerSec)}",
      points = snapshot.netHistory,
      showAppBand = true,
      detailLine =
        "${strings.legendApp} ${formatTelemetryRate(snapshot.appNetBytesPerSec)} · ${strings.resScale} ${formatTelemetryRate(snapshot.netPeakScaleBps)}",
      testTag = "resource_card_network",
    )

    // 5. Storage / Disk
    val diskHeadline =
      snapshot.sysDiskIoBytesPerSec?.let { "${strings.resSysShort} ${formatTelemetryRate(it)}" }
        ?: "${strings.legendApp} ${formatTelemetryRate(snapshot.appDiskIoBytesPerSec)}"
    ResourceGraphCard(
      title = strings.resStorage,
      headline = diskHeadline,
      points = snapshot.storageHistory,
      showAppBand = true,
      detailLine =
        "${strings.resUsed} ${formatTelemetryBytes(snapshot.usedStorageBytes)} / ${formatTelemetryBytes(snapshot.totalStorageBytes)} · ${strings.legendFree} ${formatTelemetryBytes(snapshot.freeStorageBytes)}",
      secondaryDetail =
        "${strings.resAppData} ${formatTelemetryBytes(snapshot.appStorageFootprintBytes)} · ${snapshot.diskIoSourceLabel}",
      testTag = "resource_card_storage",
    )

    // 6. Battery & Power
    val powerStr =
      when {
        snapshot.batteryPowerWatts != null && snapshot.batteryCurrentMa != null ->
          "${"%.1f".format(snapshot.batteryPowerWatts)}W · ${"%.0f".format(snapshot.batteryCurrentMa)}mA"
        else -> snapshot.batteryStatusLabel
      }
    ResourceGraphCard(
      title = strings.resBattery,
      headline = "${snapshot.batteryLevelPercent}% · $powerStr",
      points = snapshot.batteryHistory,
      showAppBand = false,
      detailLine =
        "${snapshot.batteryStatusLabel} · ${"%.1f".format(snapshot.batteryTempCelsius)}°C · ${snapshot.batteryVoltageMv} mV",
      testTag = "resource_card_battery",
    )
  }
}

@Composable
private fun LegendSwatch(color: Color, border: Color, label: String) {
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
private fun ResourceGraphCard(
  title: String,
  headline: String,
  points: List<ResourcePoint>,
  showAppBand: Boolean,
  detailLine: String,
  secondaryDetail: String? = null,
  testTag: String,
) {
  val colors = MiesTheme.colors
  val cardShape = RoundedCornerShape(MiesDimens.radiusButton)

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .testTag(testTag)
        .clip(cardShape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.border, cardShape)
        .padding(MiesDimens.space2),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = headline,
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

    ResourceTimelineChart(
      points = points,
      showAppBand = showAppBand,
      modifier = Modifier.fillMaxWidth().height(64.dp),
    )

    Text(
      text = detailLine,
      style = MiesTheme.typography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
      color = colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (secondaryDetail != null) {
      Text(
        text = secondaryDetail,
        style = MiesTheme.typography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
        color = colors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ResourceTimelineChart(
  points: List<ResourcePoint>,
  showAppBand: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val chartShape = RoundedCornerShape(MiesDimens.radiusSmall)
  val maxSamples = 60

  val appFill = colors.chartAppBlue.copy(alpha = 0.50f)
  val appStroke = colors.chartAppBlue
  val sysFill = colors.chartSystemGreen.copy(alpha = 0.50f)
  val sysStroke = colors.chartSystemGreen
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

    val strokePx = 1.4.dp.toPx()
    val gridPx = 0.8.dp.toPx()
    val padY = 1.5.dp.toPx()
    val usableH = (h - 2f * padY).coerceAtLeast(1f)

    // Task-Manager-style 4x6 grid (no blur, sharp crisp lines)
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
    fun yFor(fraction: Float): Float = (h - padY) - usableH * fraction.coerceIn(0f, 1f)

    if (count == 1) {
      val p = points[0]
      val x0 = (w - stepX).coerceAtLeast(0f)
      val yApp = yFor(if (showAppBand) p.appFraction else 0f)
      val sys = p.systemFraction
      if (sys != null) {
        val ySys = yFor(sys)
        drawLine(sysStroke, Offset(x0, ySys), Offset(w, ySys), strokeWidth = strokePx)
      }
      if (showAppBand) {
        drawLine(appStroke, Offset(x0, yApp), Offset(w, yApp), strokeWidth = strokePx)
      }
      return@Canvas
    }

    // 1. Stacked System Total Area (between App top edge and System top edge, 50% green, no blur)
    val hasSystemCurve = points.any { it.systemFraction != null }
    if (hasSystemCurve) {
      val sysFillPath = Path()
      val sysLinePath = Path()
      var started = false
      val validIndices = mutableListOf<Int>()

      for (i in 0 until count) {
        val sys = points[i].systemFraction ?: continue
        val x = xFor(i)
        val ySys = yFor(sys)
        if (!started) {
          sysFillPath.moveTo(x, ySys)
          sysLinePath.moveTo(x, ySys)
          started = true
        } else {
          sysFillPath.lineTo(x, ySys)
          sysLinePath.lineTo(x, ySys)
        }
        validIndices.add(i)
      }

      for (j in validIndices.lastIndex downTo 0) {
        val idx = validIndices[j]
        val yBottom = yFor(if (showAppBand) points[idx].appFraction else 0f)
        sysFillPath.lineTo(xFor(idx), yBottom)
      }
      if (started) {
        sysFillPath.close()
        drawPath(path = sysFillPath, color = sysFill)
        drawPath(path = sysLinePath, color = sysStroke, style = Stroke(width = strokePx))
      }
    }

    // 2. Bottom App Area (0 .. appFraction, 50% light blue, no blur)
    if (showAppBand) {
      val appFillPath = Path()
      val appLinePath = Path()
      for (i in 0 until count) {
        val x = xFor(i)
        val yApp = yFor(points[i].appFraction)
        if (i == 0) {
          appFillPath.moveTo(x, yApp)
          appLinePath.moveTo(x, yApp)
        } else {
          appFillPath.lineTo(x, yApp)
          appLinePath.lineTo(x, yApp)
        }
      }
      appFillPath.lineTo(xFor(count - 1), h)
      appFillPath.lineTo(xFor(0), h)
      appFillPath.close()

      drawPath(path = appFillPath, color = appFill)
      drawPath(path = appLinePath, color = appStroke, style = Stroke(width = strokePx))
    }
  }
}
