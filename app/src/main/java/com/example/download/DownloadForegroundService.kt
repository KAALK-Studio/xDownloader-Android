package com.example.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.formatTransferRate
import com.example.ui.model.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {
  private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
  private var tickerJob: Job? = null
  private var isInForeground = false

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    isRunning = true
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    isRunning = true
    val isStopRequest = intent?.action == ACTION_STOP

    // On Android 8+ (especially 12-16), any pending startForegroundService() must call
    // startForeground() inside onStartCommand even if ACTION_STOP arrived immediately after.
    if (!isInForeground) {
      val initial = buildNotification(activeCount = 1, dlBps = 0L, ulBps = 0L)
      val startedFg =
        runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
          } else {
            startForeground(NOTIFICATION_ID, initial)
          }
          true
        }.getOrDefault(false)
      if (!startedFg) {
        isRunning = false
        stopSelf()
        return START_NOT_STICKY
      }
      isInForeground = true
    }

    if (isStopRequest) {
      tickerJob?.cancel()
      isRunning = false
      isInForeground = false
      runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
      stopSelf()
      return START_NOT_STICKY
    }

    if (tickerJob == null || tickerJob?.isActive != true) {
      tickerJob =
        serviceScope.launch {
          val engine = DownloadEngine.getInstance(applicationContext)
          val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
          while (isActive) {
            try {
              val tasks = engine.repository.getAllTasks()
              val active =
                tasks.count {
                  it.task.status == DownloadStatus.DOWNLOADING || it.task.isSeeding
                }
              if (active == 0) {
                isRunning = false
                isInForeground = false
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf()
                break
              }
              val snap = engine.speedSnapshot.value
              runCatching {
                nm?.notify(
                  NOTIFICATION_ID,
                  buildNotification(active, snap.totalDownloadBps, snap.totalUploadBps),
                )
              }
            } catch (ce: CancellationException) {
              throw ce
            } catch (_: Throwable) {
              // Keep ticker resilient on transient DB/notification errors
            }
            delay(1000L)
          }
        }
    }
    return START_STICKY
  }

  override fun onDestroy() {
    isRunning = false
    isInForeground = false
    tickerJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          "Active Transfers",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "Shows progress and transfer speeds for active downloads and torrents"
          setShowBadge(false)
        }
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      runCatching { nm?.createNotificationChannel(channel) }
    }
  }

  private fun buildNotification(activeCount: Int, dlBps: Long, ulBps: Long): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val text =
      if (ulBps > 0L) {
        "$activeCount active · ↓ ${formatTransferRate(dlBps)} · ↑ ${formatTransferRate(ulBps)}"
      } else {
        "$activeCount active · ↓ ${formatTransferRate(dlBps)}"
      }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_download)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(text)
      .setContentIntent(openAppIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .build()
  }

  companion object {
    const val ACTION_START = "com.example.download.ACTION_START"
    const val ACTION_STOP = "com.example.download.ACTION_STOP"
    private const val CHANNEL_ID = "iget_transfers"
    private const val NOTIFICATION_ID = 4102
    @Volatile var isRunning: Boolean = false
  }
}
