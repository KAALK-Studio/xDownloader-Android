package com.example.download

import android.os.SystemClock
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay

/**
 * Shared token-bucket rate limiter for multi-segment HTTP transfers.
 * Supports smooth live adjustments and 0 = unlimited.
 */
class TokenBucketRateLimiter {
  private val limitBytesPerSec = AtomicLong(0L)
  private val lock = Any()
  private var availableTokens: Double = 0.0
  private var lastRefillNs: Long = System.nanoTime()

  fun setLimitBytesPerSec(bytesPerSec: Long) {
    synchronized(lock) {
      val clamped = bytesPerSec.coerceAtLeast(0L)
      limitBytesPerSec.set(clamped)
      if (clamped > 0L) {
        availableTokens = availableTokens.coerceAtMost(clamped.toDouble())
      }
      lastRefillNs = System.nanoTime()
    }
  }

  suspend fun acquire(bytes: Int) {
    if (bytes <= 0) return
    while (true) {
      val rate = limitBytesPerSec.get()
      if (rate <= 0L) return

      var sleepMs = 0L
      synchronized(lock) {
        val currentRate = limitBytesPerSec.get()
        if (currentRate <= 0L) return
        val now = System.nanoTime()
        val elapsedSec = ((now - lastRefillNs).coerceAtLeast(0L)) / 1_000_000_000.0
        lastRefillNs = now
        val maxBucket = (currentRate.toDouble() * 0.5).coerceAtLeast(16_384.0)
        availableTokens = (availableTokens + elapsedSec * currentRate.toDouble()).coerceAtMost(maxBucket)

        if (availableTokens >= bytes) {
          availableTokens -= bytes
          return
        } else {
          val deficit = bytes - availableTokens
          availableTokens = 0.0
          sleepMs = ((deficit / currentRate.toDouble()) * 1000.0).toLong().coerceIn(5L, 250L)
        }
      }
      delay(sleepMs)
    }
  }
}

/**
 * Computes smoothed rolling bytes/sec over ~1.5s window.
 */
class RollingSpeedMeter {
  private data class Sample(val timeMs: Long, val bytes: Long)

  private val window = ArrayDeque<Sample>()
  private val lock = Any()

  fun record(bytes: Long) {
    if (bytes <= 0L) return
    val now = SystemClock.elapsedRealtime()
    synchronized(lock) {
      window.addLast(Sample(now, bytes))
      pruneLocked(now)
    }
  }

  fun currentBytesPerSec(): Long {
    val now = SystemClock.elapsedRealtime()
    synchronized(lock) {
      pruneLocked(now)
      if (window.isEmpty()) return 0L
      val totalBytes = window.sumOf { it.bytes }
      val spanMs = (now - window.first().timeMs).coerceAtLeast(500L)
      return ((totalBytes * 1000.0) / spanMs.toDouble()).toLong().coerceAtLeast(0L)
    }
  }

  fun reset() {
    synchronized(lock) { window.clear() }
  }

  private fun pruneLocked(nowMs: Long) {
    val cutoff = nowMs - 1500L
    while (window.isNotEmpty() && window.first().timeMs < cutoff) {
      window.removeFirst()
    }
  }
}
