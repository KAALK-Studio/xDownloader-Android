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
import com.example.ui.model.AppLanguage
import com.example.ui.model.DownloadStatus
import com.example.ui.model.EnglishStrings
import com.example.ui.model.MiesStrings
import com.example.ui.model.PersianStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {
  private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
  private val serviceScope =
    CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
  private var tickerJob: Job? = null
  private var isInForeground = false

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    isRunning = true
    createNotificationChannel(EnglishStrings)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    isRunning = true
    val action = intent?.action

    // On Android 8+ (especially 12-16), startForeground() must run promptly on initial start
    // even if a stop/exit action follows immediately.
    if (!isInForeground) {
      val initial =
        buildNotification(
          activeCount = 0,
          pausedCount = 0,
          dlBps = 0L,
          ulBps = 0L,
          strings = EnglishStrings,
        )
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

    val engine = DownloadEngine.getInstance(applicationContext)
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    when (action) {
      ACTION_STOP -> {
        stopForegroundAndSelf()
        return START_NOT_STICKY
      }
      ACTION_EXIT -> {
        tickerJob?.cancel()
        serviceScope.launch(NonCancellable) {
          engine.shutdownAndExitInternal()
          stopForegroundAndSelf()
        }
        return START_NOT_STICKY
      }
      ACTION_START_ALL -> {
        serviceScope.launch {
          engine.startAllEligible()
          refreshNotificationOnce(engine, nm)
        }
      }
      ACTION_STOP_ALL -> {
        serviceScope.launch {
          engine.stopAllActive()
          refreshNotificationOnce(engine, nm)
        }
      }
      ACTION_REPOST,
      ACTION_START,
      null -> {
        serviceScope.launch { refreshNotificationOnce(engine, nm) }
      }
    }

    if (tickerJob == null || tickerJob?.isActive != true) {
      tickerJob =
        serviceScope.launch {
          while (isActive) {
            try {
              if (!engine.shouldKeepForegroundServiceAlive()) {
                stopForegroundAndSelf()
                break
              }
              refreshNotificationOnce(engine, nm)
            } catch (ce: CancellationException) {
              throw ce
            } catch (_: Throwable) {
              // Keep ticker resilient on transient DB/notification errors
            }
            delay(1000L)
          }
        }
    }
    return START_NOT_STICKY
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    super.onTaskRemoved(rootIntent)
    serviceScope.launch {
      val engine = DownloadEngine.getInstance(applicationContext)
      engine.onAppTaskRemoved()
      if (!engine.shouldKeepForegroundServiceAlive()) {
        stopForegroundAndSelf()
      }
    }
  }

  override fun onDestroy() {
    isRunning = false
    isInForeground = false
    tickerJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun stopForegroundAndSelf() {
    tickerJob?.cancel()
    isRunning = false
    isInForeground = false
    runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    runCatching { nm?.cancel(NOTIFICATION_ID) }
    stopSelf()
  }

  private suspend fun refreshNotificationOnce(
    engine: DownloadEngine,
    nm: NotificationManager?,
  ) {
    if (engine.isShuttingDown) return
    val settings = engine.repository.getSettings()
    val strings =
      if (settings.language == AppLanguage.PERSIAN) PersianStrings else EnglishStrings
    createNotificationChannel(strings)

    val tasks = engine.repository.getAllTasks()
    val active =
      tasks.count { it.task.status == DownloadStatus.DOWNLOADING || it.task.isSeeding }
    val paused = tasks.count { it.task.status == DownloadStatus.PAUSED }
    val snap = engine.speedSnapshot.value
    val notification =
      buildNotification(
        activeCount = active,
        pausedCount = paused,
        dlBps = snap.totalDownloadBps,
        ulBps = snap.totalUploadBps,
        strings = strings,
      )
    runCatching { nm?.notify(NOTIFICATION_ID, notification) }
  }

  private fun createNotificationChannel(strings: MiesStrings) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          strings.notifChannelName,
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = strings.notifChannelDesc
          setShowBadge(false)
        }
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      runCatching { nm?.createNotificationChannel(channel) }
    }
  }

  private fun serviceActionPendingIntent(requestCode: Int, action: String): PendingIntent {
    val intent =
      Intent(this, DownloadForegroundService::class.java).apply { this.action = action }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun buildNotification(
    activeCount: Int,
    pausedCount: Int,
    dlBps: Long,
    ulBps: Long,
    strings: MiesStrings,
  ): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        REQ_OPEN_APP,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val startAllIntent = serviceActionPendingIntent(REQ_START_ALL, ACTION_START_ALL)
    val stopAllIntent = serviceActionPendingIntent(REQ_STOP_ALL, ACTION_STOP_ALL)
    val exitIntent = serviceActionPendingIntent(REQ_EXIT, ACTION_EXIT)
    val repostIntent = serviceActionPendingIntent(REQ_REPOST, ACTION_REPOST)

    val text =
      when {
        activeCount > 0 && ulBps > 0L ->
          "$activeCount ${strings.notifActiveSuffix} · ↓ ${formatTransferRate(dlBps)} · ↑ ${formatTransferRate(ulBps)}"
        activeCount > 0 ->
          "$activeCount ${strings.notifActiveSuffix} · ↓ ${formatTransferRate(dlBps)}"
        pausedCount > 0 ->
          "${strings.notifReadyIdle} · $pausedCount ${strings.notifPausedSuffix}"
        else -> "${strings.notifReadyIdle} · 0 ${strings.notifActiveSuffix}"
      }

    val notification =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_download)
        .setContentTitle(strings.appName)
        .setContentText(text)
        .setContentIntent(openAppIntent)
        .setDeleteIntent(repostIntent)
        .setOngoing(true)
        .setAutoCancel(false)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .addAction(0, strings.startAll, startAllIntent)
        .addAction(0, strings.stopAll, stopAllIntent)
        .addAction(0, strings.exit, exitIntent)
        .build()

    notification.flags =
      notification.flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
    return notification
  }

  companion object {
    const val ACTION_START = "com.example.download.ACTION_START"
    const val ACTION_STOP = "com.example.download.ACTION_STOP"
    const val ACTION_START_ALL = "com.example.download.ACTION_START_ALL"
    const val ACTION_STOP_ALL = "com.example.download.ACTION_STOP_ALL"
    const val ACTION_EXIT = "com.example.download.ACTION_EXIT"
    const val ACTION_REPOST = "com.example.download.ACTION_REPOST"
    private const val CHANNEL_ID = "xdownloader_transfers"
    private const val NOTIFICATION_ID = 4102
    private const val REQ_OPEN_APP = 0
    private const val REQ_START_ALL = 1
    private const val REQ_STOP_ALL = 2
    private const val REQ_EXIT = 3
    private const val REQ_REPOST = 4
    @Volatile var isRunning: Boolean = false
  }
}
