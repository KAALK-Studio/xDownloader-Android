package com.example

import android.content.Context
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.telemetry.AndroidResourceMonitor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MIES Fetch", appName)
  }

  @Test
  fun `vazirmatn font weights load and include Persian glyphs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fontIds =
      listOf(
        R.font.vazirmatn_regular,
        R.font.vazirmatn_medium,
        R.font.vazirmatn_semibold,
        R.font.vazirmatn_bold,
      )
    val persianSampleCodePoints = listOf(0x0627, 0x067E, 0x0686, 0x0698, 0x06AF, 0x06A9, 0x06CC, 0x06F5)

    fontIds.forEach { resId ->
      assertNotNull(ResourcesCompat.getFont(context, resId))
      val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
      assertTrue("Font $resId should be full bilingual TTF (>80KB)", bytes.size > 80_000)
      val covered = parseTtfCmapCodePoints(bytes)
      persianSampleCodePoints.forEach { cp ->
        assertTrue(
          "Font $resId missing Persian codepoint U+${cp.toString(16)}",
          cp in covered,
        )
      }
    }
  }

  @Test
  fun `resource monitor pre-seeds 60 slots and backfills idle gap before gpu spike`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val monitor = AndroidResourceMonitor()

    val snap1 = monitor.sample(context, nowMsOverride = 1_000L)
    assertEquals(60, snap1.gpuHistory.size)
    assertEquals(0f, snap1.gpuHistory.last().appFraction, 0.0001f)

    // Jump 3 seconds forward (missed 5 half-second ticks) then record GPU render work
    monitor.recordFrameGpuNanos(100_000_000L) // 100ms in the latest 500ms window -> 20%
    val snap2 = monitor.sample(context, nowMsOverride = 4_000L)
    assertEquals(60, snap2.gpuHistory.size)
    // t - 0.5s slot must be 0f so chart rises from t - 0.5s, never bridging across the 3s gap
    assertEquals(0f, snap2.gpuHistory[58].appFraction, 0.0001f)
    assertTrue(snap2.gpuHistory[59].appFraction > 0.15f)
  }

  private fun parseTtfCmapCodePoints(ttf: ByteArray): Set<Int> {
    val buf = ByteBuffer.wrap(ttf).order(ByteOrder.BIG_ENDIAN)
    val numTables = buf.getShort(4).toInt() and 0xFFFF
    var cmapOffset = -1
    for (i in 0 until numTables) {
      val off = 12 + i * 16
      val tag = String(ttf, off, 4, Charsets.US_ASCII)
      if (tag == "cmap") {
        cmapOffset = buf.getInt(off + 8)
        break
      }
    }
    if (cmapOffset < 0) return emptySet()

    val subtables = buf.getShort(cmapOffset + 2).toInt() and 0xFFFF
    val out = HashSet<Int>()
    for (i in 0 until subtables) {
      val subOff = cmapOffset + buf.getInt(cmapOffset + 4 + i * 8 + 4)
      val format = buf.getShort(subOff).toInt() and 0xFFFF
      if (format == 4) {
        val segCount = (buf.getShort(subOff + 6).toInt() and 0xFFFF) / 2
        val endOffset = subOff + 14
        val startOffset = endOffset + segCount * 2 + 2
        for (s in 0 until segCount) {
          val start = buf.getShort(startOffset + s * 2).toInt() and 0xFFFF
          val end = buf.getShort(endOffset + s * 2).toInt() and 0xFFFF
          if (start <= 0x06FF && end >= 0x0600) {
            for (cp in maxOf(start, 0x0600)..minOf(end, 0x06FF)) {
              out.add(cp)
            }
          }
        }
      }
    }
    return out
  }
}
