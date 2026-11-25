package com.example.ui.telemetry

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.HardwarePropertiesManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max

@Immutable
data class ResourcePoint(
  val appFraction: Float,
  val systemFraction: Float?,
)

@Immutable
data class ResourceTelemetrySnapshot(
  val sampleCount: Int = 0,
  // RAM
  val appRamBytes: Long = 0L,
  val systemUsedRamBytes: Long = 0L,
  val totalRamBytes: Long = 1L,
  val availableRamBytes: Long = 0L,
  val ramHistory: List<ResourcePoint> = emptyList(),
  // CPU
  val appCpuPercent: Float = 0f,
  val systemCpuPercent: Float? = null,
  val cpuSourceLabel: String = "Process CPU",
  val cpuCores: Int = 1,
  val cpuHistory: List<ResourcePoint> = emptyList(),
  // GPU
  val appGpuPercent: Float = 0f,
  val systemGpuPercent: Float? = null,
  val gpuSourceLabel: String = "FrameMetrics",
  val gpuHistory: List<ResourcePoint> = emptyList(),
  // Network
  val appNetBytesPerSec: Long = 0L,
  val sysNetBytesPerSec: Long = 0L,
  val netPeakScaleBps: Long = 1_048_576L,
  val networkTransportLabel: String = "Offline",
  val netHistory: List<ResourcePoint> = emptyList(),
  // Storage / Disk
  val appDiskIoBytesPerSec: Long = 0L,
  val sysDiskIoBytesPerSec: Long? = null,
  val diskIoSourceLabel: String = "/proc/self/io",
  val appStorageFootprintBytes: Long = 0L,
  val usedStorageBytes: Long = 0L,
  val totalStorageBytes: Long = 1L,
  val freeStorageBytes: Long = 0L,
  val storageHistory: List<ResourcePoint> = emptyList(),
  // Battery
  val batteryLevelPercent: Int = 0,
  val batteryStatusLabel: String = "Unknown",
  val batteryCurrentMa: Double? = null,
  val batteryPowerWatts: Double? = null,
  val batteryVoltageMv: Int = 0,
  val batteryTempCelsius: Float = 0f,
  val batteryHistory: List<ResourcePoint> = emptyList(),
)

/**
 * Real Android telemetry collector sampling every 500ms without fake/simulated fallbacks.
 * Combines Process.getElapsedCpuTime, ActivityManager, Window FrameMetrics, TrafficStats,
 * StatFs, /proc/self/io, BatteryManager, and read-only kernel sysfs probes when permitted.
 */
class AndroidResourceMonitor {
  private val maxHistory = 60 // 30 seconds at 500ms/sample

  private val accumulatedGpuNs = AtomicLong(0L)

  private var prevWallMs: Long = 0L
  private var prevAppCpuMs: Long = 0L
  private var prevProcStat: Pair<Long, Long>? = null

  private var prevAppNetBytes: Long? = null
  private var prevSysNetBytes: Long? = null
  private var observedPeakNetBps: Long = 262_144L // 256 KB/s baseline

  private var prevAppIoBytes: Long? = null
  private var prevSysDiskBytes: Long? = null
  private var observedPeakDiskBps: Long = 524_288L // 512 KB/s baseline

  private var observedPeakBatteryMa: Double = 1500.0

  private val ramHistory = ArrayDeque<ResourcePoint>(maxHistory)
  private val cpuHistory = ArrayDeque<ResourcePoint>(maxHistory)
  private val gpuHistory = ArrayDeque<ResourcePoint>(maxHistory)
  private val netHistory = ArrayDeque<ResourcePoint>(maxHistory)
  private val storageHistory = ArrayDeque<ResourcePoint>(maxHistory)
  private val batteryHistory = ArrayDeque<ResourcePoint>(maxHistory)

  private var cachedAppStorageBytes: Long = 0L
  private var lastStorageScanCount: Int = -1

  init {
    repeat(maxHistory) {
      ramHistory.addLast(ResourcePoint(0f, null))
      cpuHistory.addLast(ResourcePoint(0f, null))
      gpuHistory.addLast(ResourcePoint(0f, null))
      netHistory.addLast(ResourcePoint(0f, null))
      storageHistory.addLast(ResourcePoint(0f, null))
      batteryHistory.addLast(ResourcePoint(0f, null))
    }
  }

  fun recordFrameGpuNanos(ns: Long) {
    if (ns > 0L) {
      accumulatedGpuNs.addAndGet(ns)
    }
  }

  fun resetPendingGpuWindow() {
    accumulatedGpuNs.set(0L)
  }

  fun sample(context: Context, nowMsOverride: Long? = null): ResourceTelemetrySnapshot {
    val nowMs = nowMsOverride ?: SystemClock.elapsedRealtime()
    val rawDtMs = if (prevWallMs > 0L) (nowMs - prevWallMs).coerceAtLeast(1L) else 0L
    val dtMs = rawDtMs
    val dtSec = dtMs / 1000.0
    prevWallMs = nowMs

    if (dtMs > 1250L) {
      val missedTicks = ((dtMs / 500L) - 1L).toInt().coerceIn(0, maxHistory - 1)
      repeat(missedTicks) {
        appendPoint(ramHistory, ramHistory.lastOrNull() ?: ResourcePoint(0f, null))
        appendPoint(cpuHistory, ResourcePoint(0f, null))
        appendPoint(gpuHistory, ResourcePoint(0f, null))
        appendPoint(netHistory, ResourcePoint(0f, null))
        appendPoint(storageHistory, ResourcePoint(0f, null))
        appendPoint(batteryHistory, ResourcePoint(0f, null))
      }
    }

    // 1. RAM (App PSS + System Total/Used via ActivityManager)
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    val totalRam = memInfo.totalMem.coerceAtLeast(1L)
    val availRam = memInfo.availMem.coerceIn(0L, totalRam)
    val sysUsedRam = (totalRam - availRam).coerceAtLeast(0L)
    val pssKb =
      runCatching { am.getProcessMemoryInfo(intArrayOf(Process.myPid())).firstOrNull()?.totalPss }
        .getOrNull() ?: Debug.getPss().toInt()
    val appRam = (pssKb.toLong().coerceAtLeast(0L) * 1024L).coerceAtMost(sysUsedRam)

    val appRamFrac = (appRam.toDouble() / totalRam.toDouble()).toFloat().coerceIn(0f, 1f)
    val sysRamFrac =
      (sysUsedRam.toDouble() / totalRam.toDouble()).toFloat().coerceIn(appRamFrac, 1f)
    appendPoint(ramHistory, ResourcePoint(appRamFrac, sysRamFrac))

    // 2. CPU (App via Process.getElapsedCpuTime + System via /proc/stat -> cpufreq -> /proc/loadavg)
    val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val appCpuMs = Process.getElapsedCpuTime()
    val appCpuFrac =
      if (dtMs > 0L && prevAppCpuMs > 0L) {
        ((appCpuMs - prevAppCpuMs).toDouble() / (dtMs.toDouble() * cores.toDouble()))
          .toFloat()
          .coerceIn(0f, 1f)
      } else {
        0f
      }
    prevAppCpuMs = appCpuMs

    val (sysCpuRaw, cpuSource) = readSystemCpuFraction(context, cores)
    val sysCpuFrac = sysCpuRaw?.let { max(it, appCpuFrac).coerceIn(0f, 1f) }
    appendPoint(cpuHistory, ResourcePoint(appCpuFrac, sysCpuFrac))

    // 3. GPU (App via FrameMetrics API 24+ + System via Adreno/Mali/devfreq sysfs)
    val gpuNs = accumulatedGpuNs.getAndSet(0L)
    val gpuWindowMs = if (dtMs > 1250L) 500L else dtMs
    val appGpuFrac =
      if (gpuWindowMs > 0L) {
        (gpuNs.toDouble() / (gpuWindowMs.toDouble() * 1_000_000.0)).toFloat().coerceIn(0f, 1f)
      } else {
        0f
      }
    val (sysGpuRaw, gpuSource) = readSystemGpuFraction()
    val sysGpuFrac = sysGpuRaw?.let { max(it, appGpuFrac).coerceIn(0f, 1f) }
    appendPoint(gpuHistory, ResourcePoint(appGpuFrac, sysGpuFrac))

    // 4. Network (TrafficStats UID & Total + ConnectivityManager link capacity)
    val uid = Process.myUid()
    val uidRx = TrafficStats.getUidRxBytes(uid)
    val uidTx = TrafficStats.getUidTxBytes(uid)
    val totalRx = TrafficStats.getTotalRxBytes()
    val totalTx = TrafficStats.getTotalTxBytes()

    val appNetTotal =
      if (uidRx != TrafficStats.UNSUPPORTED.toLong() && uidTx != TrafficStats.UNSUPPORTED.toLong()) {
        uidRx + uidTx
      } else {
        null
      }
    val sysNetTotal =
      if (totalRx != TrafficStats.UNSUPPORTED.toLong() && totalTx != TrafficStats.UNSUPPORTED.toLong()) {
        totalRx + totalTx
      } else {
        null
      }

    val appNetBps =
      if (dtSec > 0.0 && appNetTotal != null && prevAppNetBytes != null) {
        ((appNetTotal - prevAppNetBytes!!).coerceAtLeast(0L) / dtSec).toLong()
      } else {
        0L
      }
    val sysNetBps =
      if (dtSec > 0.0 && sysNetTotal != null && prevSysNetBytes != null) {
        max(((sysNetTotal - prevSysNetBytes!!).coerceAtLeast(0L) / dtSec).toLong(), appNetBps)
      } else {
        appNetBps
      }
    prevAppNetBytes = appNetTotal
    prevSysNetBytes = sysNetTotal

    val (transportLabel, linkCapBps) = readNetworkCapabilities(context)
    observedPeakNetBps = max(observedPeakNetBps, sysNetBps)
    val netScaleBps = max(linkCapBps ?: 0L, observedPeakNetBps).coerceAtLeast(262_144L)
    val appNetFrac = (appNetBps.toDouble() / netScaleBps.toDouble()).toFloat().coerceIn(0f, 1f)
    val sysNetFrac =
      (sysNetBps.toDouble() / netScaleBps.toDouble()).toFloat().coerceIn(appNetFrac, 1f)
    appendPoint(netHistory, ResourcePoint(appNetFrac, sysNetFrac))

    // 5. Storage / Disk (StatFs space + /proc/self/io App I/O + /proc/diskstats System I/O)
    val statFs = StatFs(Environment.getDataDirectory().path)
    val totalStorage = statFs.totalBytes.coerceAtLeast(1L)
    val freeStorage = statFs.availableBytes.coerceIn(0L, totalStorage)
    val usedStorage = (totalStorage - freeStorage).coerceAtLeast(0L)

    val nextCount = ramHistory.size
    if (lastStorageScanCount < 0 || nextCount % 10 == 0) {
      cachedAppStorageBytes = computeAppDirSize(context.filesDir) + computeAppDirSize(context.cacheDir)
      lastStorageScanCount = nextCount
    }

    val appIoTotal = readSelfIoBytes()
    val appDiskBps =
      if (dtSec > 0.0 && appIoTotal != null && prevAppIoBytes != null) {
        ((appIoTotal - prevAppIoBytes!!).coerceAtLeast(0L) / dtSec).toLong()
      } else {
        0L
      }
    prevAppIoBytes = appIoTotal

    val sysDiskTotal = readSystemDiskIoBytes()
    val sysDiskBps: Long? =
      if (sysDiskTotal != null) {
        val bps =
          if (dtSec > 0.0 && prevSysDiskBytes != null) {
            max(((sysDiskTotal - prevSysDiskBytes!!).coerceAtLeast(0L) / dtSec).toLong(), appDiskBps)
          } else {
            appDiskBps
          }
        prevSysDiskBytes = sysDiskTotal
        bps
      } else {
        null
      }

    observedPeakDiskBps = max(observedPeakDiskBps, max(appDiskBps, sysDiskBps ?: 0L))
    val diskScaleBps = observedPeakDiskBps.coerceAtLeast(524_288L)
    val appDiskFrac = (appDiskBps.toDouble() / diskScaleBps.toDouble()).toFloat().coerceIn(0f, 1f)
    val sysDiskFrac =
      sysDiskBps?.let { (it.toDouble() / diskScaleBps.toDouble()).toFloat().coerceIn(appDiskFrac, 1f) }
    appendPoint(storageHistory, ResourcePoint(appDiskFrac, sysDiskFrac))

    // 6. Battery & Power (BatteryManager + ACTION_BATTERY_CHANGED)
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val batteryIntent =
      runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        .getOrNull()
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
    val levelPct =
      if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100)
      else bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)

    val statusInt =
      batteryIntent?.getIntExtra(
        BatteryManager.EXTRA_STATUS,
        BatteryManager.BATTERY_STATUS_UNKNOWN,
      ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
    val batteryStatusLabel =
      when (statusInt) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        else -> "Unknown"
      }

    val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)?.coerceAtLeast(0) ?: 0
    val tempRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    val tempC = tempRaw / 10f

    val rawUa = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
    val currentMa: Double? =
      if (rawUa != Long.MIN_VALUE && rawUa != 0L) abs(rawUa) / 1000.0 else null
    val watts: Double? =
      if (currentMa != null && voltageMv > 0) (currentMa / 1000.0) * (voltageMv / 1000.0) else null

    val batteryGraphFrac =
      if (currentMa != null) {
        observedPeakBatteryMa = max(observedPeakBatteryMa, currentMa)
        (currentMa / observedPeakBatteryMa).toFloat().coerceIn(0f, 1f)
      } else {
        (levelPct / 100f).coerceIn(0f, 1f)
      }
    // Per-app live mA/W requires system-only BATTERY_STATS; report honest system draw without faking app rail
    appendPoint(batteryHistory, ResourcePoint(appFraction = 0f, systemFraction = batteryGraphFrac))

    return ResourceTelemetrySnapshot(
      sampleCount = ramHistory.size,
      appRamBytes = appRam,
      systemUsedRamBytes = sysUsedRam,
      totalRamBytes = totalRam,
      availableRamBytes = availRam,
      ramHistory = ramHistory.toList(),
      appCpuPercent = appCpuFrac * 100f,
      systemCpuPercent = sysCpuFrac?.times(100f),
      cpuSourceLabel = cpuSource,
      cpuCores = cores,
      cpuHistory = cpuHistory.toList(),
      appGpuPercent = appGpuFrac * 100f,
      systemGpuPercent = sysGpuFrac?.times(100f),
      gpuSourceLabel = gpuSource,
      gpuHistory = gpuHistory.toList(),
      appNetBytesPerSec = appNetBps,
      sysNetBytesPerSec = sysNetBps,
      netPeakScaleBps = netScaleBps,
      networkTransportLabel = transportLabel,
      netHistory = netHistory.toList(),
      appDiskIoBytesPerSec = appDiskBps,
      sysDiskIoBytesPerSec = sysDiskBps,
      diskIoSourceLabel = if (sysDiskBps != null) "/proc/diskstats" else "App I/O only (Sys restricted)",
      appStorageFootprintBytes = cachedAppStorageBytes,
      usedStorageBytes = usedStorage,
      totalStorageBytes = totalStorage,
      freeStorageBytes = freeStorage,
      storageHistory = storageHistory.toList(),
      batteryLevelPercent = levelPct,
      batteryStatusLabel = batteryStatusLabel,
      batteryCurrentMa = currentMa,
      batteryPowerWatts = watts,
      batteryVoltageMv = voltageMv,
      batteryTempCelsius = tempC,
      batteryHistory = batteryHistory.toList(),
    )
  }

  private fun appendPoint(queue: ArrayDeque<ResourcePoint>, point: ResourcePoint) {
    if (queue.size >= maxHistory) {
      queue.removeFirst()
    }
    queue.addLast(point)
  }

  private fun readSystemCpuFraction(context: Context, cores: Int): Pair<Float?, String> {
    // 1) /proc/stat (exact idle/active jiffies when readable)
    val procStat =
      runCatching {
        val line = File("/proc/stat").useLines { lines -> lines.firstOrNull { it.startsWith("cpu ") } }
        val parts = line?.trim()?.split(Regex("\\s+"))?.drop(1)?.mapNotNull { it.toLongOrNull() }
        if (parts != null && parts.size >= 4) {
          val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
          val total = parts.sum()
          total to idle
        } else {
          null
        }
      }.getOrNull()

    if (procStat != null) {
      val prev = prevProcStat
      prevProcStat = procStat
      if (prev != null) {
        val dTotal = (procStat.first - prev.first).coerceAtLeast(0L)
        val dIdle = (procStat.second - prev.second).coerceAtLeast(0L)
        if (dTotal > 0L) {
          val busy = (dTotal - dIdle).coerceAtLeast(0L).toDouble() / dTotal.toDouble()
          return busy.toFloat().coerceIn(0f, 1f) to "/proc/stat"
        }
      }
      return 0f to "/proc/stat"
    }

    // 2) cpufreq scaling ratio across CPU cores/policies (readable on many Android 8-16 devices)
    val freqRatio = readCpuFreqUtilizationRatio(cores)
    if (freqRatio != null) {
      return freqRatio to "cpufreq scaling"
    }

    // 3) /proc/loadavg 1-minute load normalized by CPU cores
    val loadFrac =
      runCatching {
        val text = File("/proc/loadavg").readText().trim()
        val load1 = text.substringBefore(' ').toFloatOrNull()
        load1?.let { (it / cores.toFloat()).coerceIn(0f, 1f) }
      }.getOrNull()
    if (loadFrac != null) {
      return loadFrac to "/proc/loadavg"
    }

    // 4) HardwarePropertiesManager (privileged devices)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      val hwFrac =
        runCatching {
          val hpm =
            context.getSystemService(Context.HARDWARE_PROPERTIES_SERVICE) as? HardwarePropertiesManager
          val usages = hpm?.cpuUsages
          if (usages != null && usages.isNotEmpty()) {
            val sumFrac =
              usages.mapNotNull { info ->
                if (info.total > 0L) info.active.toDouble() / info.total.toDouble() else null
              }
            if (sumFrac.isNotEmpty()) sumFrac.average().toFloat().coerceIn(0f, 1f) else null
          } else {
            null
          }
        }.getOrNull()
      if (hwFrac != null) {
        return hwFrac to "HardwareProperties"
      }
    }

    return null to "Sys blocked (SELinux)"
  }

  private fun readCpuFreqUtilizationRatio(cores: Int): Float? {
    val ratios = mutableListOf<Float>()
    for (i in 0 until cores) {
      val base = "/sys/devices/system/cpu/cpu$i/cpufreq"
      val cur = readLongFile("$base/scaling_cur_freq")
      val max = readLongFile("$base/cpuinfo_max_freq") ?: readLongFile("$base/scaling_max_freq")
      if (cur != null && max != null && max > 0L) {
        ratios.add((cur.toDouble() / max.toDouble()).toFloat().coerceIn(0f, 1f))
      }
    }
    if (ratios.isNotEmpty()) return ratios.average().toFloat()

    // Fallback to cpufreq/policy*
    val policies = File("/sys/devices/system/cpu/cpufreq").listFiles()?.filter { it.name.startsWith("policy") }.orEmpty()
    policies.forEach { policy ->
      val cur = readLongFile("${policy.path}/scaling_cur_freq")
      val max = readLongFile("${policy.path}/cpuinfo_max_freq") ?: readLongFile("${policy.path}/scaling_max_freq")
      if (cur != null && max != null && max > 0L) {
        ratios.add((cur.toDouble() / max.toDouble()).toFloat().coerceIn(0f, 1f))
      }
    }
    return if (ratios.isNotEmpty()) ratios.average().toFloat() else null
  }

  private fun readSystemGpuFraction(): Pair<Float?, String> {
    // 1) Qualcomm Adreno gpubusy ("<busy> <total>")
    runCatching {
      val file = File("/sys/class/kgsl/kgsl-3d0/gpubusy")
      if (file.canRead()) {
        val parts = file.readText().trim().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
        if (parts.size >= 2 && parts[1] > 0L) {
          return (parts[0].toDouble() / parts[1].toDouble()).toFloat().coerceIn(0f, 1f) to "Adreno kgsl"
        }
      }
    }

    // 2) Adreno gpu_busy_percentage ("24 %")
    runCatching {
      val file = File("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage")
      if (file.canRead()) {
        val num = file.readText().replace("%", "").trim().toFloatOrNull()
        if (num != null) return (num / 100f).coerceIn(0f, 1f) to "Adreno kgsl"
      }
    }

    // 3) ARM Mali utilization & generic kernel gpu_busy
    runCatching {
      val file = File("/sys/class/misc/mali0/device/utilization")
      if (file.canRead()) {
        val num = file.readText().trim().toFloatOrNull()
        if (num != null) return (num / 100f).coerceIn(0f, 1f) to "Mali sysfs"
      }
    }
    runCatching {
      val file = File("/sys/kernel/gpu/gpu_busy")
      if (file.canRead()) {
        val num = file.readText().replace("%", "").trim().toFloatOrNull()
        if (num != null) return (num / 100f).coerceIn(0f, 1f) to "kernel gpu_busy"
      }
    }

    // 4) Generic devfreq GPU node
    runCatching {
      val devfreq = File("/sys/class/devfreq")
      if (devfreq.exists() && devfreq.canRead()) {
        val gpuDir =
          devfreq.listFiles()?.firstOrNull {
            val n = it.name.lowercase()
            n.contains("gpu") || n.contains("kgsl") || n.contains("mali")
          }
        if (gpuDir != null) {
          val loadFile = File(gpuDir, "load")
          if (loadFile.canRead()) {
            val pct = loadFile.readText().trim().substringBefore('@').toFloatOrNull()
            if (pct != null) return (pct / 100f).coerceIn(0f, 1f) to "devfreq GPU"
          }
          val cur = readLongFile("${gpuDir.path}/cur_freq")
          val max = readLongFile("${gpuDir.path}/max_freq")
          if (cur != null && max != null && max > 0L) {
            return (cur.toDouble() / max.toDouble()).toFloat().coerceIn(0f, 1f) to "devfreq freq"
          }
        }
      }
    }

    return null to "Sys blocked (SELinux)"
  }

  private fun readNetworkCapabilities(context: Context): Pair<String, Long?> {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
      val active = cm.activeNetwork ?: return "Disconnected" to null
      val caps = cm.getNetworkCapabilities(active) ?: return "Connected" to null
      val label =
        when {
          caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
          caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
          caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
          caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
          else -> "Network"
        }
      val maxKbps = max(caps.linkDownstreamBandwidthKbps, caps.linkUpstreamBandwidthKbps)
      val capBps = if (maxKbps > 0) (maxKbps.toLong() * 1000L) / 8L else null
      label to capBps
    }.getOrDefault("Network" to null)
  }

  private fun readSelfIoBytes(): Long? =
    runCatching {
      val lines = File("/proc/self/io").readLines()
      var rchar = 0L
      var wchar = 0L
      var readBytes = 0L
      var writeBytes = 0L
      lines.forEach { line ->
        val value = line.substringAfter(':').trim().toLongOrNull() ?: 0L
        when {
          line.startsWith("rchar:") -> rchar = value
          line.startsWith("wchar:") -> wchar = value
          line.startsWith("read_bytes:") -> readBytes = value
          line.startsWith("write_bytes:") -> writeBytes = value
        }
      }
      val blockTotal = readBytes + writeBytes
      if (blockTotal > 0L) blockTotal else (rchar + wchar)
    }.getOrNull()

  private fun readSystemDiskIoBytes(): Long? =
    runCatching {
      val lines = File("/proc/diskstats").readLines()
      var totalSectors = 0L
      lines.forEach { line ->
        val cols = line.trim().split(Regex("\\s+"))
        if (cols.size >= 10) {
          val dev = cols[2]
          val isMainBlock =
            dev.startsWith("sd") && dev.length == 3 ||
              dev.startsWith("mmcblk") && !dev.contains("p") ||
              dev.startsWith("nvme") && !dev.contains("p") ||
              dev.startsWith("vd") && dev.length == 3
          if (isMainBlock) {
            val sectorsRead = cols[5].toLongOrNull() ?: 0L
            val sectorsWritten = cols[9].toLongOrNull() ?: 0L
            totalSectors += sectorsRead + sectorsWritten
          }
        }
      }
      if (totalSectors > 0L) totalSectors * 512L else null
    }.getOrNull()

  private fun readLongFile(path: String): Long? =
    runCatching {
      val f = File(path)
      if (f.canRead()) f.readText().trim().toLongOrNull() else null
    }.getOrNull()

  private fun computeAppDirSize(dir: File?, depth: Int = 0): Long {
    if (dir == null || !dir.exists() || depth > 3) return 0L
    val children = dir.listFiles() ?: return 0L
    var sum = 0L
    for (child in children) {
      sum += if (child.isDirectory) computeAppDirSize(child, depth + 1) else child.length()
    }
    return sum
  }
}

/**
 * Attaches Window.OnFrameMetricsAvailableListener (API 24+) while [active] is true so
 * App GPU + Render command issue time is measured directly from hardware frame timings.
 */
@Composable
fun BindAppFrameMetrics(monitor: AndroidResourceMonitor, active: Boolean) {
  val context = LocalContext.current
  DisposableEffect(context, active) {
    val window: Window? = (context as? Activity)?.window
    if (!active || window == null) {
      monitor.resetPendingGpuWindow()
      onDispose {}
    } else {
      val thread = HandlerThread("mies-frame-metrics").apply { start() }
      val handler = Handler(thread.looper)
      val listener =
        Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
          val gpuDurNs =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              frameMetrics.getMetric(FrameMetrics.GPU_DURATION)
            } else {
              -1L
            }
          val syncNs = frameMetrics.getMetric(FrameMetrics.SYNC_DURATION).coerceAtLeast(0L)
          val issueNs = frameMetrics.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION).coerceAtLeast(0L)
          val swapNs = frameMetrics.getMetric(FrameMetrics.SWAP_BUFFERS_DURATION).coerceAtLeast(0L)
          val pipelineNs =
            if (gpuDurNs > 0L) max(gpuDurNs, syncNs + issueNs)
            else syncNs + issueNs + swapNs
          monitor.recordFrameGpuNanos(pipelineNs)
        }
      window.addOnFrameMetricsAvailableListener(listener, handler)
      onDispose {
        runCatching { window.removeOnFrameMetricsAvailableListener(listener) }
        monitor.resetPendingGpuWindow()
        thread.quitSafely()
      }
    }
  }
}

fun formatTelemetryBytes(bytes: Long): String {
  val b = bytes.coerceAtLeast(0L)
  return when {
    b >= 1_073_741_824L -> "%.1f GB".format(b / 1_073_741_824.0)
    b >= 1_048_576L -> "%.1f MB".format(b / 1_048_576.0)
    b >= 1_024L -> "%.0f KB".format(b / 1_024.0)
    else -> "$b B"
  }
}

fun formatTelemetryRate(bytesPerSec: Long): String = "${formatTelemetryBytes(bytesPerSec)}/s"
