package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimal outline iconography aligned with MIES Section 6:
 * - 24x24dp standard grid
 * - ~1.7dp stroke width
 * - Rounded caps and joins
 * - Minimal internal detail and fill
 */
object MiesIcons {
  private val strokeColor = SolidColor(Color.Black)

  private inline fun lucideIcon(
    name: String,
    crossinline block: PathBuilder.() -> Unit,
  ): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
      )
      .apply {
        path(
          fill = null,
          stroke = strokeColor,
          strokeLineWidth = 1.7f,
          strokeLineCap = StrokeCap.Round,
          strokeLineJoin = StrokeJoin.Round,
          pathFillType = PathFillType.NonZero,
        ) {
          block()
        }
      }
      .build()

  val Menu: ImageVector by lazy {
    lucideIcon("Menu") {
      moveTo(4f, 6f)
      lineTo(20f, 6f)
      moveTo(4f, 12f)
      lineTo(20f, 12f)
      moveTo(4f, 18f)
      lineTo(20f, 18f)
    }
  }

  val ChevronDown: ImageVector by lazy {
    lucideIcon("ChevronDown") {
      moveTo(6f, 9f)
      lineTo(12f, 15f)
      lineTo(18f, 9f)
    }
  }

  val ChevronUp: ImageVector by lazy {
    lucideIcon("ChevronUp") {
      moveTo(18f, 15f)
      lineTo(12f, 9f)
      lineTo(6f, 15f)
    }
  }

  val ChevronRight: ImageVector by lazy {
    lucideIcon("ChevronRight") {
      moveTo(9f, 18f)
      lineTo(15f, 12f)
      lineTo(9f, 6f)
    }
  }

  val MoreVertical: ImageVector by lazy {
    ImageVector.Builder(
        name = "MoreVertical",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
      )
      .apply {
        fun dot(cy: Float) {
          path(
            fill = strokeColor,
            stroke = null,
            pathFillType = PathFillType.NonZero,
          ) {
            val r = 1.7f
            moveTo(12f + r, cy)
            arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f - r, cy)
            arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f + r, cy)
            close()
          }
        }
        dot(5f)
        dot(12f)
        dot(19f)
      }
      .build()
  }

  val ArrowDown: ImageVector by lazy {
    lucideIcon("ArrowDown") {
      moveTo(12f, 4f)
      verticalLineTo(19f)
      moveTo(6f, 13f)
      lineTo(12f, 19f)
      lineTo(18f, 13f)
    }
  }

  val ArrowUp: ImageVector by lazy {
    lucideIcon("ArrowUp") {
      moveTo(12f, 20f)
      verticalLineTo(5f)
      moveTo(6f, 11f)
      lineTo(12f, 5f)
      lineTo(18f, 11f)
    }
  }

  val Search: ImageVector by lazy {
    lucideIcon("Search") {
      // Circle (11, 11) r=7
      moveTo(18f, 11f)
      arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 11f)
      arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 11f)
      moveTo(20f, 20f)
      lineTo(16.1f, 16.1f)
    }
  }

  val Plus: ImageVector by lazy {
    lucideIcon("Plus") {
      moveTo(12f, 5f)
      lineTo(12f, 19f)
      moveTo(5f, 12f)
      lineTo(19f, 12f)
    }
  }

  val Download: ImageVector by lazy {
    lucideIcon("Download") {
      moveTo(21f, 15f)
      verticalLineTo(19f)
      curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
      horizontalLineTo(5f)
      curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
      verticalLineTo(15f)
      moveTo(7f, 10f)
      lineTo(12f, 15f)
      lineTo(17f, 10f)
      moveTo(12f, 15f)
      verticalLineTo(3f)
    }
  }

  val Clipboard: ImageVector by lazy {
    lucideIcon("Clipboard") {
      moveTo(16f, 4f)
      horizontalLineTo(18f)
      curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
      verticalLineTo(20f)
      curveTo(20f, 21.1f, 19.1f, 22f, 18f, 22f)
      horizontalLineTo(6f)
      curveTo(4.9f, 22f, 4f, 21.1f, 4f, 20f)
      verticalLineTo(6f)
      curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
      horizontalLineTo(8f)
      moveTo(9f, 2f)
      horizontalLineTo(15f)
      curveTo(15.55f, 2f, 16f, 2.45f, 16f, 3f)
      verticalLineTo(5f)
      curveTo(16f, 5.55f, 15.55f, 6f, 15f, 6f)
      horizontalLineTo(9f)
      curveTo(8.45f, 6f, 8f, 5.55f, 8f, 5f)
      verticalLineTo(3f)
      curveTo(8f, 2.45f, 8.45f, 2f, 9f, 2f)
      close()
    }
  }

  val Import: ImageVector by lazy {
    lucideIcon("Import") {
      moveTo(12f, 3f)
      verticalLineTo(15f)
      moveTo(8f, 11f)
      lineTo(12f, 15f)
      lineTo(16f, 11f)
      moveTo(4f, 17f)
      verticalLineTo(19f)
      curveTo(4f, 20.1f, 4.9f, 21f, 6f, 21f)
      horizontalLineTo(18f)
      curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
      verticalLineTo(17f)
    }
  }

  val Export: ImageVector by lazy {
    lucideIcon("Export") {
      moveTo(12f, 15f)
      verticalLineTo(3f)
      moveTo(8f, 7f)
      lineTo(12f, 3f)
      lineTo(16f, 7f)
      moveTo(4f, 17f)
      verticalLineTo(19f)
      curveTo(4f, 20.1f, 4.9f, 21f, 6f, 21f)
      horizontalLineTo(18f)
      curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
      verticalLineTo(17f)
    }
  }

  val Trash: ImageVector by lazy {
    lucideIcon("Trash") {
      moveTo(3f, 6f)
      horizontalLineTo(21f)
      moveTo(19f, 6f)
      verticalLineTo(20f)
      curveTo(19f, 21f, 18f, 22f, 17f, 22f)
      horizontalLineTo(7f)
      curveTo(6f, 22f, 5f, 21f, 5f, 20f)
      verticalLineTo(6f)
      moveTo(8f, 6f)
      verticalLineTo(4f)
      curveTo(8f, 3f, 9f, 2f, 10f, 2f)
      horizontalLineTo(14f)
      curveTo(15f, 2f, 16f, 3f, 16f, 4f)
      verticalLineTo(6f)
    }
  }

  val Play: ImageVector by lazy {
    lucideIcon("Play") {
      moveTo(6f, 4f)
      lineTo(19f, 12f)
      lineTo(6f, 20f)
      close()
    }
  }

  val Pause: ImageVector by lazy {
    lucideIcon("Pause") {
      moveTo(6f, 4f)
      horizontalLineTo(10f)
      verticalLineTo(20f)
      horizontalLineTo(6f)
      close()
      moveTo(14f, 4f)
      horizontalLineTo(18f)
      verticalLineTo(20f)
      horizontalLineTo(14f)
      close()
    }
  }

  val Stop: ImageVector by lazy {
    lucideIcon("Stop") {
      moveTo(5f, 5f)
      horizontalLineTo(19f)
      verticalLineTo(19f)
      horizontalLineTo(5f)
      close()
    }
  }

  val Pin: ImageVector by lazy {
    lucideIcon("Pin") {
      moveTo(12f, 17f)
      verticalLineTo(22f)
      moveTo(9f, 10.76f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7.89f, 12.55f)
      lineTo(6.11f, 13.45f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 5f, 15.24f)
      verticalLineTo(17f)
      horizontalLineTo(19f)
      verticalLineTo(15.24f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17.89f, 13.45f)
      lineTo(16.11f, 12.55f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 10.76f)
      verticalLineTo(5f)
      horizontalLineTo(16.5f)
      verticalLineTo(3f)
      horizontalLineTo(7.5f)
      verticalLineTo(5f)
      horizontalLineTo(9f)
      close()
    }
  }

  val ListLayout: ImageVector by lazy {
    lucideIcon("ListLayout") {
      moveTo(8f, 6f)
      horizontalLineTo(21f)
      moveTo(8f, 12f)
      horizontalLineTo(21f)
      moveTo(8f, 18f)
      horizontalLineTo(21f)
      moveTo(3f, 6f)
      horizontalLineTo(3.01f)
      moveTo(3f, 12f)
      horizontalLineTo(3.01f)
      moveTo(3f, 18f)
      horizontalLineTo(3.01f)
    }
  }

  val GridLayout: ImageVector by lazy {
    lucideIcon("GridLayout") {
      moveTo(3f, 3f)
      horizontalLineTo(10f)
      verticalLineTo(10f)
      horizontalLineTo(3f)
      close()
      moveTo(14f, 3f)
      horizontalLineTo(21f)
      verticalLineTo(10f)
      horizontalLineTo(14f)
      close()
      moveTo(14f, 14f)
      horizontalLineTo(21f)
      verticalLineTo(21f)
      horizontalLineTo(14f)
      close()
      moveTo(3f, 14f)
      horizontalLineTo(10f)
      verticalLineTo(21f)
      horizontalLineTo(3f)
      close()
    }
  }

  val Sort: ImageVector by lazy {
    lucideIcon("Sort") {
      moveTo(3f, 6f)
      horizontalLineTo(15f)
      moveTo(3f, 12f)
      horizontalLineTo(12f)
      moveTo(3f, 18f)
      horizontalLineTo(9f)
      moveTo(18f, 8f)
      verticalLineTo(19f)
      moveTo(15f, 16f)
      lineTo(18f, 19f)
      lineTo(21f, 16f)
    }
  }

  val Filter: ImageVector by lazy {
    lucideIcon("Filter") {
      moveTo(22f, 3f)
      horizontalLineTo(2f)
      lineTo(10f, 12.46f)
      verticalLineTo(19f)
      lineTo(14f, 21f)
      verticalLineTo(12.46f)
      close()
    }
  }

  val Refresh: ImageVector by lazy {
    lucideIcon("Refresh") {
      moveTo(21f, 12f)
      arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.45f, 18.96f)
      moveTo(3f, 12f)
      arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.55f, 5.04f)
      moveTo(21f, 3f)
      verticalLineTo(8f)
      horizontalLineTo(16f)
      moveTo(3f, 21f)
      verticalLineTo(16f)
      horizontalLineTo(8f)
    }
  }

  val Clock: ImageVector by lazy {
    lucideIcon("Clock") {
      moveTo(22f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
      moveTo(12f, 6f)
      verticalLineTo(12f)
      lineTo(16f, 14f)
    }
  }

  val Gauge: ImageVector by lazy {
    lucideIcon("Gauge") {
      moveTo(12f, 14f)
      lineTo(16f, 10f)
      moveTo(3.34f, 19f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20.66f, 19f)
    }
  }

  val Sliders: ImageVector by lazy {
    lucideIcon("Sliders") {
      moveTo(4f, 21f)
      verticalLineTo(14f)
      moveTo(4f, 10f)
      verticalLineTo(3f)
      moveTo(12f, 21f)
      verticalLineTo(12f)
      moveTo(12f, 8f)
      verticalLineTo(3f)
      moveTo(20f, 21f)
      verticalLineTo(16f)
      moveTo(20f, 12f)
      verticalLineTo(3f)
      moveTo(2f, 14f)
      horizontalLineTo(6f)
      moveTo(10f, 8f)
      horizontalLineTo(14f)
      moveTo(18f, 16f)
      horizontalLineTo(22f)
    }
  }

  val Folder: ImageVector by lazy {
    lucideIcon("Folder") {
      moveTo(20f, 20f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 22f, 18f)
      verticalLineTo(8f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20f, 6f)
      horizontalLineTo(12.1f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.4f, 5.1f)
      lineTo(9.6f, 3.9f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.9f, 3f)
      horizontalLineTo(4f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2f, 5f)
      verticalLineTo(18f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4f, 20f)
      close()
    }
  }

  val Activity: ImageVector by lazy {
    lucideIcon("Activity") {
      moveTo(22f, 12f)
      horizontalLineTo(18f)
      lineTo(15f, 21f)
      lineTo(9f, 3f)
      lineTo(6f, 12f)
      horizontalLineTo(2f)
    }
  }

  val Palette: ImageVector by lazy {
    lucideIcon("Palette") {
      moveTo(12f, 2f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2f, 12f)
      curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f)
      curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f)
      curveTo(14f, 19.5f, 13.8f, 19f, 13.5f, 18.6f)
      curveTo(13.2f, 18.3f, 13f, 17.9f, 13f, 17.4f)
      curveTo(13f, 16.3f, 13.9f, 15.4f, 15f, 15.4f)
      horizontalLineTo(17.3f)
      curveTo(19.9f, 15.4f, 22f, 13.3f, 22f, 10.7f)
      curveTo(22f, 5.9f, 17.5f, 2f, 12f, 2f)
      close()
      moveTo(7.5f, 10.5f)
      horizontalLineTo(7.51f)
      moveTo(10.5f, 7.5f)
      horizontalLineTo(10.51f)
      moveTo(15.5f, 7.5f)
      horizontalLineTo(15.51f)
      moveTo(17.5f, 11f)
      horizontalLineTo(17.51f)
    }
  }

  val Settings: ImageVector by lazy {
    lucideIcon("Settings") {
      moveTo(15f, 12f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9f, 12f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 12f)
      moveTo(12f, 2f)
      verticalLineTo(4f)
      moveTo(12f, 20f)
      verticalLineTo(22f)
      moveTo(4.93f, 4.93f)
      lineTo(6.34f, 6.34f)
      moveTo(17.66f, 17.66f)
      lineTo(19.07f, 19.07f)
      moveTo(2f, 12f)
      horizontalLineTo(4f)
      moveTo(20f, 12f)
      horizontalLineTo(22f)
      moveTo(4.93f, 19.07f)
      lineTo(6.34f, 17.66f)
      moveTo(17.66f, 6.34f)
      lineTo(19.07f, 4.93f)
    }
  }

  val Info: ImageVector by lazy {
    lucideIcon("Info") {
      moveTo(22f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
      moveTo(12f, 16f)
      verticalLineTo(12f)
      moveTo(12f, 8f)
      horizontalLineTo(12.01f)
    }
  }

  val Check: ImageVector by lazy {
    lucideIcon("Check") {
      moveTo(20f, 6f)
      lineTo(9f, 17f)
      lineTo(4f, 12f)
    }
  }

  val AlertCircle: ImageVector by lazy {
    lucideIcon("AlertCircle") {
      moveTo(22f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
      moveTo(12f, 8f)
      verticalLineTo(12f)
      moveTo(12f, 16f)
      horizontalLineTo(12.01f)
    }
  }

  val Close: ImageVector by lazy {
    lucideIcon("Close") {
      moveTo(18f, 6f)
      lineTo(6f, 18f)
      moveTo(6f, 6f)
      lineTo(18f, 18f)
    }
  }

  val FileArchive: ImageVector by lazy {
    lucideIcon("FileArchive") {
      moveTo(14f, 2f)
      horizontalLineTo(6f)
      curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
      verticalLineTo(20f)
      curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
      horizontalLineTo(18f)
      curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
      verticalLineTo(8f)
      close()
      moveTo(14f, 2f)
      verticalLineTo(8f)
      horizontalLineTo(20f)
      moveTo(10f, 12f)
      horizontalLineTo(12f)
      moveTo(10f, 15f)
      horizontalLineTo(12f)
      moveTo(10f, 18f)
      horizontalLineTo(12f)
    }
  }

  val FileVideo: ImageVector by lazy {
    lucideIcon("FileVideo") {
      moveTo(14f, 2f)
      horizontalLineTo(6f)
      curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
      verticalLineTo(20f)
      curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
      horizontalLineTo(18f)
      curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
      verticalLineTo(8f)
      close()
      moveTo(14f, 2f)
      verticalLineTo(8f)
      horizontalLineTo(20f)
      moveTo(10f, 12f)
      lineTo(15f, 15f)
      lineTo(10f, 18f)
      close()
    }
  }

  val FileText: ImageVector by lazy {
    lucideIcon("FileText") {
      moveTo(14f, 2f)
      horizontalLineTo(6f)
      curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
      verticalLineTo(20f)
      curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
      horizontalLineTo(18f)
      curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
      verticalLineTo(8f)
      close()
      moveTo(14f, 2f)
      verticalLineTo(8f)
      horizontalLineTo(20f)
      moveTo(8f, 13f)
      horizontalLineTo(16f)
      moveTo(8f, 17f)
      horizontalLineTo(13f)
    }
  }

  val FilePackage: ImageVector by lazy {
    lucideIcon("FilePackage") {
      moveTo(16.5f, 9.4f)
      lineTo(7.5f, 4.21f)
      moveTo(21f, 16f)
      verticalLineTo(8f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20f, 6.27f)
      lineTo(13f, 2.27f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 11f, 2.27f)
      lineTo(4f, 6.27f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3f, 8f)
      verticalLineTo(16f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4f, 17.73f)
      lineTo(11f, 21.73f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 13f, 21.73f)
      lineTo(20f, 17.73f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 21f, 16f)
      close()
      moveTo(3.27f, 6.96f)
      lineTo(12f, 12.01f)
      lineTo(20.73f, 6.96f)
      moveTo(12f, 22.08f)
      verticalLineTo(12f)
    }
  }

  val Link: ImageVector by lazy {
    lucideIcon("Link") {
      moveTo(10f, 13f)
      arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17.54f, 13.54f)
      lineTo(20.54f, 10.54f)
      arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 13.47f, 3.47f)
      lineTo(11.75f, 5.18f)
      moveTo(14f, 11f)
      arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6.46f, 10.46f)
      lineTo(3.46f, 13.46f)
      arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.53f, 20.53f)
      lineTo(12.24f, 18.82f)
    }
  }

  val Eye: ImageVector by lazy {
    lucideIcon("Eye") {
      moveTo(2f, 12f)
      reflectiveCurveTo(5f, 5f, 12f, 5f)
      reflectiveCurveTo(22f, 12f, 22f, 12f)
      reflectiveCurveTo(19f, 19f, 12f, 19f)
      reflectiveCurveTo(2f, 12f, 2f, 12f)
      close()
      moveTo(15f, 12f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9f, 12f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 12f)
    }
  }

  val Sun: ImageVector by lazy {
    lucideIcon("Sun") {
      moveTo(16f, 12f)
      arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8f, 12f)
      arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16f, 12f)
      moveTo(12f, 2f)
      verticalLineTo(4f)
      moveTo(12f, 20f)
      verticalLineTo(22f)
      moveTo(4.93f, 4.93f)
      lineTo(6.34f, 6.34f)
      moveTo(17.66f, 17.66f)
      lineTo(19.07f, 19.07f)
      moveTo(2f, 12f)
      horizontalLineTo(4f)
      moveTo(20f, 12f)
      horizontalLineTo(22f)
      moveTo(6.34f, 17.66f)
      lineTo(4.93f, 19.07f)
      moveTo(19.07f, 4.93f)
      lineTo(17.66f, 6.34f)
    }
  }

  val Moon: ImageVector by lazy {
    lucideIcon("Moon") {
      moveTo(21f, 12.79f)
      arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.21f, 3f)
      arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = false, 21f, 12.79f)
      close()
    }
  }

  val Layers: ImageVector by lazy {
    lucideIcon("Layers") {
      moveTo(12f, 2f)
      lineTo(2f, 7f)
      lineTo(12f, 12f)
      lineTo(22f, 7f)
      close()
      moveTo(2f, 12f)
      lineTo(12f, 17f)
      lineTo(22f, 12f)
      moveTo(2f, 17f)
      lineTo(12f, 22f)
      lineTo(22f, 17f)
    }
  }

  val Minus: ImageVector by lazy {
    lucideIcon("Minus") {
      moveTo(5f, 12f)
      horizontalLineTo(19f)
    }
  }

  val Magnet: ImageVector by lazy {
    lucideIcon("Magnet") {
      moveTo(6f, 15f)
      verticalLineTo(9f)
      arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 9f)
      verticalLineTo(15f)
      moveTo(6f, 15f)
      horizontalLineTo(9f)
      verticalLineTo(9f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 9f)
      verticalLineTo(15f)
      horizontalLineTo(18f)
      moveTo(6f, 12f)
      horizontalLineTo(9f)
      moveTo(15f, 12f)
      horizontalLineTo(18f)
    }
  }

  val LogOut: ImageVector by lazy {
    lucideIcon("LogOut") {
      moveTo(9f, 21f)
      horizontalLineTo(5f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 19f)
      verticalLineTo(5f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 3f)
      horizontalLineTo(9f)
      moveTo(16f, 17f)
      lineTo(21f, 12f)
      lineTo(16f, 7f)
      moveTo(21f, 12f)
      horizontalLineTo(9f)
    }
  }

  val Globe: ImageVector by lazy {
    lucideIcon("Globe") {
      moveTo(22f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
      moveTo(2f, 12f)
      horizontalLineTo(22f)
      moveTo(12f, 2f)
      arcTo(15.3f, 15.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 12f)
      arcTo(15.3f, 15.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 22f)
      arcTo(15.3f, 15.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8f, 12f)
      arcTo(15.3f, 15.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 2f)
    }
  }

  val Mail: ImageVector by lazy {
    lucideIcon("Mail") {
      moveTo(4f, 4f)
      horizontalLineTo(20f)
      curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f)
      verticalLineTo(18f)
      curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
      horizontalLineTo(4f)
      curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
      verticalLineTo(6f)
      curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f)
      close()
      moveTo(22f, 6f)
      lineTo(12f, 13f)
      lineTo(2f, 6f)
    }
  }

  val GripVertical: ImageVector by lazy {
    ImageVector.Builder(
        name = "GripVertical",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
      )
      .apply {
        fun dot(cx: Float, cy: Float) {
          path(
            fill = strokeColor,
            stroke = null,
            pathFillType = PathFillType.NonZero,
          ) {
            val r = 1.6f
            moveTo(cx + r, cy)
            arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
            arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
            close()
          }
        }
        dot(8.5f, 5f)
        dot(8.5f, 12f)
        dot(8.5f, 19f)
        dot(15.5f, 5f)
        dot(15.5f, 12f)
        dot(15.5f, 19f)
      }
      .build()
  }

  val Zap: ImageVector by lazy {
    lucideIcon("Zap") {
      moveTo(13f, 2f)
      lineTo(3f, 14f)
      horizontalLineTo(12f)
      lineTo(11f, 22f)
      lineTo(21f, 10f)
      horizontalLineTo(12f)
      close()
    }
  }

  val PlayAll: ImageVector by lazy {
    lucideIcon("PlayAll") {
      moveTo(4f, 5f)
      lineTo(12f, 12f)
      lineTo(4f, 19f)
      close()
      moveTo(13f, 5f)
      lineTo(21f, 12f)
      lineTo(13f, 19f)
      close()
    }
  }

  val StopAll: ImageVector by lazy {
    lucideIcon("StopAll") {
      moveTo(22f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
      arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
      moveTo(9f, 9f)
      horizontalLineTo(15f)
      verticalLineTo(15f)
      horizontalLineTo(9f)
      close()
    }
  }

  val RotateCcw: ImageVector by lazy {
    lucideIcon("RotateCcw") {
      moveTo(3f, 12f)
      arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 5.64f, 5.64f)
      lineTo(3f, 8f)
      moveTo(3f, 3f)
      verticalLineTo(8f)
      horizontalLineTo(8f)
    }
  }

  val TrashFiles: ImageVector by lazy {
    lucideIcon("TrashFiles") {
      moveTo(3f, 6f)
      horizontalLineTo(21f)
      moveTo(19f, 6f)
      verticalLineTo(20f)
      curveTo(19f, 21f, 18f, 22f, 17f, 22f)
      horizontalLineTo(7f)
      curveTo(6f, 22f, 5f, 21f, 5f, 20f)
      verticalLineTo(6f)
      moveTo(8f, 6f)
      verticalLineTo(4f)
      curveTo(8f, 3f, 9f, 2f, 10f, 2f)
      horizontalLineTo(14f)
      curveTo(15f, 2f, 16f, 3f, 16f, 4f)
      verticalLineTo(6f)
      moveTo(10f, 11f)
      lineTo(14f, 15f)
      moveTo(14f, 11f)
      lineTo(10f, 15f)
    }
  }

  val ShieldCheck: ImageVector by lazy {
    lucideIcon("ShieldCheck") {
      moveTo(12f, 22f)
      reflectiveCurveTo(20f, 18f, 20f, 12f)
      verticalLineTo(5f)
      lineTo(12f, 2f)
      lineTo(4f, 5f)
      verticalLineTo(12f)
      reflectiveCurveTo(4f, 18f, 12f, 22f)
      close()
      moveTo(9f, 12f)
      lineTo(11f, 14f)
      lineTo(15f, 10f)
    }
  }

  val EditTrackers: ImageVector by lazy {
    lucideIcon("EditTrackers") {
      moveTo(4f, 6f)
      horizontalLineTo(16f)
      moveTo(4f, 12f)
      horizontalLineTo(13f)
      moveTo(4f, 18f)
      horizontalLineTo(10f)
      moveTo(15f, 19f)
      lineTo(20.5f, 13.5f)
      lineTo(18.5f, 11.5f)
      lineTo(13f, 17f)
      verticalLineTo(19f)
      close()
    }
  }

  val MoveToTop: ImageVector by lazy {
    lucideIcon("MoveToTop") {
      moveTo(5f, 4f)
      horizontalLineTo(19f)
      moveTo(12f, 20f)
      verticalLineTo(8f)
      moveTo(7f, 13f)
      lineTo(12f, 8f)
      lineTo(17f, 13f)
    }
  }

  val MoveToBottom: ImageVector by lazy {
    lucideIcon("MoveToBottom") {
      moveTo(5f, 20f)
      horizontalLineTo(19f)
      moveTo(12f, 4f)
      verticalLineTo(16f)
      moveTo(7f, 11f)
      lineTo(12f, 16f)
      lineTo(17f, 11f)
    }
  }

  val EyeOff: ImageVector by lazy {
    lucideIcon("EyeOff") {
      moveTo(17.94f, 17.94f)
      arcTo(10.07f, 10.07f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 19f)
      curveTo(5f, 19f, 2f, 12f, 2f, 12f)
      arcTo(18.45f, 18.45f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.06f, 6.94f)
      moveTo(9.9f, 4.24f)
      arcTo(9.12f, 9.12f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 4f)
      curveTo(19f, 4f, 22f, 12f, 22f, 12f)
      arcTo(18.5f, 18.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.84f, 15.17f)
      moveTo(14.12f, 14.12f)
      arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.88f, 9.88f)
      moveTo(2f, 2f)
      lineTo(22f, 22f)
    }
  }

  val Lock: ImageVector by lazy {
    lucideIcon("Lock") {
      moveTo(5f, 11f)
      horizontalLineTo(19f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 21f, 13f)
      verticalLineTo(20f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 22f)
      horizontalLineTo(5f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 20f)
      verticalLineTo(13f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 11f)
      close()
      moveTo(7f, 11f)
      verticalLineTo(7f)
      arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 7f)
      verticalLineTo(11f)
    }
  }

  val AlertTriangle: ImageVector by lazy {
    lucideIcon("AlertTriangle") {
      moveTo(10.29f, 3.86f)
      lineTo(1.82f, 18f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.53f, 21f)
      horizontalLineTo(20.47f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 22.18f, 18f)
      lineTo(13.71f, 3.86f)
      arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.29f, 3.86f)
      close()
      moveTo(12f, 9f)
      verticalLineTo(13f)
      moveTo(12f, 17f)
      horizontalLineTo(12.01f)
    }
  }
}
