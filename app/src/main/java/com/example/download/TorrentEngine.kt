package com.example.download

import android.content.Context
import com.example.data.DownloadRepository
import com.example.data.DownloadTaskEntity
import com.example.data.StringListJson
import com.example.data.TorrentFileEntity
import com.example.ui.model.DownloadStatus
import com.frostwire.jlibtorrent.AddTorrentParams
import com.frostwire.jlibtorrent.AlertListener
import com.frostwire.jlibtorrent.AnnounceEntry
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionHandle
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.SessionParams
import com.frostwire.jlibtorrent.SettingsPack
import com.frostwire.jlibtorrent.Sha1Hash
import com.frostwire.jlibtorrent.TorrentFlags
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.TorrentStatus
import com.frostwire.jlibtorrent.Vectors
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.swig.error_code
import com.frostwire.jlibtorrent.swig.libtorrent
import com.frostwire.jlibtorrent.swig.settings_pack
import com.frostwire.jlibtorrent.alerts.MetadataReceivedAlert
import com.frostwire.jlibtorrent.alerts.SaveResumeDataAlert
import com.frostwire.jlibtorrent.alerts.TorrentErrorAlert
import com.frostwire.jlibtorrent.alerts.TorrentFinishedAlert
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

data class TorrentLiveStats(
  val downloadedBytes: Long,
  val totalBytes: Long,
  val downloadBps: Long,
  val uploadBps: Long,
  val peers: Int,
  val seeds: Int,
  val isSeeding: Boolean,
  val isFinished: Boolean,
  val isChecking: Boolean,
  val hasMetadata: Boolean,
  val stateNote: String?,
)

class TorrentEngine(
  private val context: Context,
  private val repository: DownloadRepository,
  private val scope: CoroutineScope,
  private val onTorrentFinishedCallback: suspend (taskId: String, totalBytes: Long, exportedUris: List<String>) -> Unit,
  private val onTorrentErrorCallback: suspend (taskId: String, message: String) -> Unit,
) {
  private val sessionManager = SessionManager()
  private val startedLock = Any()
  @Volatile private var sessionStarted = false

  // Maps taskId <-> lowercase hex infoHash
  private val taskToHash = ConcurrentHashMap<String, String>()
  private val hashToTask = ConcurrentHashMap<String, String>()
  private val exportedCompletedIds = ConcurrentHashMap.newKeySet<String>()

  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()

  private val alertListener =
    object : AlertListener {
      override fun types(): IntArray =
        intArrayOf(
          AlertType.ADD_TORRENT.swig(),
          AlertType.METADATA_RECEIVED.swig(),
          AlertType.TORRENT_FINISHED.swig(),
          AlertType.TORRENT_ERROR.swig(),
          AlertType.SAVE_RESUME_DATA.swig(),
        )

      override fun alert(alert: Alert<*>) {
        when (alert) {
          is AddTorrentAlert -> onAddTorrentAlert(alert)
          is MetadataReceivedAlert -> onMetadataReceived(alert)
          is TorrentFinishedAlert -> onTorrentFinished(alert)
          is TorrentErrorAlert -> onTorrentError(alert)
          is SaveResumeDataAlert -> onSaveResumeData(alert)
        }
      }
    }

  fun ensureStarted() {
    if (sessionStarted) return
    synchronized(startedLock) {
      if (sessionStarted) return
      val pack =
        SettingsPack().apply {
          setEnableDht(true)
          setEnableLsd(true)
          setBoolean(settings_pack.bool_types.enable_upnp.swigValue(), true)
          setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(), true)
          setBoolean(settings_pack.bool_types.enable_incoming_utp.swigValue(), true)
          setBoolean(settings_pack.bool_types.enable_outgoing_utp.swigValue(), true)
          setBoolean(settings_pack.bool_types.announce_to_all_trackers.swigValue(), true)
          setBoolean(settings_pack.bool_types.announce_to_all_tiers.swigValue(), true)
          allowMultipleConnectionsPerPid(true)
          setDhtBootstrapNodes(
            "router.bittorrent.com:6881,dht.transmissionbt.com:6881,router.utorrent.com:6881,dht.libtorrent.org:25401",
          )
        }
      sessionManager.addListener(alertListener)
      sessionManager.start(SessionParams(pack))
      sessionStarted = true
    }
  }

  fun stopSession() {
    synchronized(startedLock) {
      if (!sessionStarted) return
      runCatching {
        sessionManager.removeListener(alertListener)
        sessionManager.stop()
      }
      sessionStarted = false
      taskToHash.clear()
      hashToTask.clear()
    }
  }

  fun applyRateLimits(downloadBps: Long, uploadBps: Long) {
    if (!sessionStarted) return
    val dl = downloadBps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val ul = uploadBps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    runCatching {
      sessionManager.downloadRateLimit(dl)
      sessionManager.uploadRateLimit(ul)
    }
  }

  /**
   * Immediately inspects a .torrent content:// URI when the user picks it or adds it,
   * storing a local .torrent copy and extracting real file list + trackers into Room.
   */
  suspend fun prepareTorrentTaskFromSource(
    task: DownloadTaskEntity,
  ): DownloadTaskEntity {
    val localTorrentFile = DownloadStorageHelper.torrentFileForTask(context, task.id)
    val bytes: ByteArray? =
      when {
        localTorrentFile.exists() -> runCatching { localTorrentFile.readBytes() }.getOrNull()
        task.sourceUrl.startsWith("content://") || task.sourceUrl.startsWith("file://") ->
          DownloadStorageHelper.readBytesFromUriOrFile(context, task.sourceUrl)
        task.sourceUrl.startsWith("http://", ignoreCase = true) ||
          task.sourceUrl.startsWith("https://", ignoreCase = true) -> {
          runCatching {
            val req = Request.Builder().url(task.sourceUrl).build()
            httpClient.newCall(req).execute().use { resp ->
              if (resp.isSuccessful) resp.body?.bytes() else null
            }
          }.getOrNull()
        }
        else -> null
      }

    if (bytes != null && bytes.isNotEmpty()) {
      localTorrentFile.parentFile?.mkdirs()
      localTorrentFile.writeBytes(bytes)
      val ti = runCatching { TorrentInfo.bdecode(bytes) }.getOrNull()
      if (ti != null) {
        return saveTorrentInfoToRoom(task, ti, localTorrentFile.absolutePath)
      }
    }

    if (task.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
      val hash = extractMagnetInfoHash(task.sourceUrl)
      val trackers = extractMagnetTrackers(task.sourceUrl)
      return task.copy(
        infoHash = hash ?: task.infoHash,
        trackersJson = if (trackers.isNotEmpty()) StringListJson.encode(trackers) else task.trackersJson,
      )
    }

    return task
  }

  suspend fun startOrResume(task: DownloadTaskEntity, startPaused: Boolean = false) {
    ensureStarted()
    val existingHandle = findHandle(task)
    if (existingHandle != null && existingHandle.isValid) {
      applyFilePrioritiesFromDb(task.id, existingHandle)
      if (startPaused) {
        existingHandle.unsetFlags(TorrentFlags.AUTO_MANAGED)
        existingHandle.pause()
      } else {
        existingHandle.setFlags(TorrentFlags.AUTO_MANAGED)
        existingHandle.resume()
      }
      return
    }

    val saveDir = DownloadStorageHelper.taskStagingDir(context, task.id)
    val resumeFile = DownloadStorageHelper.resumeFileForTask(context, task.id)

    var workingTask = task
    if (!workingTask.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
      workingTask = prepareTorrentTaskFromSource(workingTask)
      repository.upsertTask(workingTask)
    }

    val torrentFile =
      workingTask.torrentFilePath?.let { File(it) }?.takeIf { it.exists() }
        ?: DownloadStorageHelper.torrentFileForTask(context, workingTask.id).takeIf { it.exists() }

    val params: AddTorrentParams =
      if (torrentFile != null) {
        val ti = TorrentInfo(torrentFile)
        val resumed =
          if (resumeFile.exists()) {
            runCatching {
              val ec = error_code()
              val swigParams =
                libtorrent.read_resume_data_ex(
                  Vectors.bytes2byte_vector(resumeFile.readBytes()),
                  ec,
                )
              if (ec.value() == 0) AddTorrentParams(swigParams).also { it.torrentInfo(ti) } else null
            }.getOrNull()
          } else {
            null
          }
        val p = resumed ?: AddTorrentParams.createInstance().also { it.torrentInfo(ti) }
        val hashHex = ti.infoHashV1().toHex().lowercase()
        registerHash(workingTask.id, hashHex)
        p
      } else if (workingTask.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
        val parsed =
          runCatching { AddTorrentParams.parseMagnetUri(workingTask.sourceUrl) }
            .onFailure { err ->
              onTorrentErrorCallback(workingTask.id, err.message ?: "Invalid magnet URI")
            }
            .getOrNull() ?: return
        val hashHex = parsed.infoHashes.best.toHex().lowercase()
        if (hashHex.isNotEmpty()) registerHash(workingTask.id, hashHex)
        parsed
      } else {
        onTorrentErrorCallback(workingTask.id, "Unable to read .torrent source")
        return
      }

    params.savePath(saveDir.absolutePath)

    val customTrackers = StringListJson.decode(workingTask.trackersJson)
    if (customTrackers.isNotEmpty()) {
      params.trackers(customTrackers)
    }

    val dbFiles = repository.getTorrentFiles(workingTask.id)
    if (dbFiles.isNotEmpty()) {
      val priorities =
        Array(dbFiles.size) { idx ->
          if (dbFiles[idx].selected) Priority.NORMAL else Priority.IGNORE
        }
      params.filePriorities(priorities)
    }

    if (startPaused) {
      params.flags(params.flags().and_(TorrentFlags.AUTO_MANAGED.inv()).or_(TorrentFlags.PAUSED))
    } else {
      params.flags(params.flags().or_(TorrentFlags.AUTO_MANAGED).and_(TorrentFlags.PAUSED.inv()))
    }

    SessionHandle(sessionManager.swig()).asyncAddTorrent(params)
  }

  fun pause(taskId: String) {
    val handle = findHandleByTaskId(taskId) ?: return
    if (handle.isValid) {
      handle.unsetFlags(TorrentFlags.AUTO_MANAGED)
      handle.pause()
      handle.saveResumeData()
    }
  }

  fun stop(taskId: String) {
    val handle = findHandleByTaskId(taskId) ?: return
    if (handle.isValid) {
      handle.unsetFlags(TorrentFlags.AUTO_MANAGED)
      handle.pause()
      handle.saveResumeData()
    }
  }

  fun forceRecheck(taskId: String) {
    ensureStarted()
    val handle = findHandleByTaskId(taskId) ?: return
    if (handle.isValid) {
      handle.forceRecheck()
      handle.resume()
    }
  }

  fun updateTrackers(taskId: String, trackers: List<String>) {
    val handle = findHandleByTaskId(taskId) ?: return
    if (handle.isValid) {
      val entries = trackers.map { AnnounceEntry(it) }
      handle.replaceTrackers(entries)
      handle.forceReannounce()
    }
  }

  fun updateFileSelection(taskId: String, files: List<TorrentFileEntity>) {
    val handle = findHandleByTaskId(taskId) ?: return
    if (!handle.isValid) return
    val info = handle.torrentFile() ?: return
    val count = info.files().numFiles()
    if (count <= 0) return
    val selectedByIndex = files.associate { it.fileIndex to it.selected }
    val priorities =
      Array(count) { idx ->
        if (selectedByIndex[idx] != false) Priority.NORMAL else Priority.IGNORE
      }
    handle.prioritizeFiles(priorities)
  }

  fun remove(taskId: String, deleteFiles: Boolean) {
    val handle = findHandleByTaskId(taskId)
    val hash = taskToHash.remove(taskId)
    if (hash != null) hashToTask.remove(hash)
    exportedCompletedIds.remove(taskId)
    if (handle != null && handle.isValid) {
      runCatching {
        if (deleteFiles) {
          sessionManager.remove(handle, com.frostwire.jlibtorrent.SessionHandle.DELETE_FILES)
        } else {
          sessionManager.remove(handle)
        }
      }
    }
  }

  fun queryLiveStats(task: DownloadTaskEntity): TorrentLiveStats? {
    val handle = findHandle(task) ?: return null
    if (!handle.isValid) return null
    val status = handle.status()
    val state = status.state()
    val checking =
      state == TorrentStatus.State.CHECKING_FILES ||
        state == TorrentStatus.State.CHECKING_RESUME_DATA
    val totalWanted = status.totalWanted().coerceAtLeast(0L)
    val totalWantedDone = status.totalWantedDone().coerceIn(0L, totalWanted.coerceAtLeast(Long.MAX_VALUE))
    val note =
      when {
        !status.hasMetadata() -> "Resolving metadata (DHT/peers)..."
        checking -> "Checking pieces (${(status.progress() * 100f).toInt()}%)"
        status.errorCode().value() != 0 -> status.errorCode().message()
        else -> null
      }

    // Also update per-file downloaded progress periodically if metadata is present
    return TorrentLiveStats(
      downloadedBytes = totalWantedDone,
      totalBytes = totalWanted,
      downloadBps = status.downloadPayloadRate().toLong().coerceAtLeast(0L),
      uploadBps = status.uploadPayloadRate().toLong().coerceAtLeast(0L),
      peers = status.numPeers(),
      seeds = status.numSeeds(),
      isSeeding = status.isSeeding,
      isFinished = status.isFinished,
      isChecking = checking,
      hasMetadata = status.hasMetadata(),
      stateNote = note,
    )
  }

  private fun applyFilePrioritiesFromDb(taskId: String, handle: TorrentHandle) {
    scope.launch(Dispatchers.IO) {
      val files = repository.getTorrentFiles(taskId)
      if (files.isNotEmpty() && handle.isValid) {
        updateFileSelection(taskId, files)
      }
    }
  }

  private fun onAddTorrentAlert(alert: AddTorrentAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    scope.launch(Dispatchers.IO) {
      applyFilePrioritiesFromDb(taskId, handle)
    }
  }

  private fun onMetadataReceived(alert: MetadataReceivedAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    val ti = handle.torrentFile() ?: return
    scope.launch(Dispatchers.IO) {
      val task = repository.getTask(taskId) ?: return@launch
      val torrentFile = DownloadStorageHelper.torrentFileForTask(context, taskId)
      runCatching {
        torrentFile.parentFile?.mkdirs()
        torrentFile.writeBytes(ti.bencode())
      }
      val updated = saveTorrentInfoToRoom(task, ti, torrentFile.absolutePath)
      repository.upsertTask(updated)
      handle.saveResumeData()
    }
  }

  private fun onTorrentFinished(alert: TorrentFinishedAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    if (!exportedCompletedIds.add(taskId)) return
    handle.saveResumeData()

    scope.launch(Dispatchers.IO) {
      val task = repository.getTask(taskId) ?: return@launch
      val stagingDir = DownloadStorageHelper.taskStagingDir(context, taskId)
      val dbFiles = repository.getTorrentFiles(taskId)
      val exported = mutableListOf<String>()

      val ti = handle.torrentFile()
      if (ti != null && ti.files().numFiles() > 0) {
        val fs = ti.files()
        for (i in 0 until fs.numFiles()) {
          val selected = dbFiles.firstOrNull { it.fileIndex == i }?.selected ?: true
          if (!selected) continue
          val relPath = fs.filePath(i)
          val localFile = File(stagingDir, relPath)
          if (localFile.exists() && localFile.isFile) {
            val outUri =
              DownloadStorageHelper.exportCompletedFile(
                context = context,
                sourceFile = localFile,
                relativeSubPath = relPath,
                savePathDisplay = task.savePath,
                saveTreeUri = task.saveTreeUri,
              )
            if (outUri != null) exported.add(outUri)
          }
        }
      }

      val status = handle.status()
      onTorrentFinishedCallback(taskId, status.totalWanted().coerceAtLeast(task.totalBytes), exported)
    }
  }

  private fun onTorrentError(alert: TorrentErrorAlert) {
    val handle = alert.handle()
    val hashHex = if (handle.isValid) handle.infoHash().toHex().lowercase() else return
    val taskId = hashToTask[hashHex] ?: return
    val msg = alert.error()?.message() ?: "Torrent transfer error"
    scope.launch(Dispatchers.IO) {
      onTorrentErrorCallback(taskId, msg)
    }
  }

  private fun onSaveResumeData(alert: SaveResumeDataAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    val params = alert.params() ?: return
    runCatching {
      val bytes = AddTorrentParams.writeResumeData(params).bencode()
      if (bytes != null && bytes.isNotEmpty()) {
        val resumeFile = DownloadStorageHelper.resumeFileForTask(context, taskId)
        resumeFile.parentFile?.mkdirs()
        resumeFile.writeBytes(bytes)
      }
    }
  }

  private suspend fun saveTorrentInfoToRoom(
    task: DownloadTaskEntity,
    ti: TorrentInfo,
    torrentFilePath: String,
  ): DownloadTaskEntity {
    val hashHex = ti.infoHashV1().toHex().lowercase()
    registerHash(task.id, hashHex)

    val fs = ti.files()
    val numFiles = fs.numFiles()
    val existingSelections = repository.getTorrentFiles(task.id).associate { it.fileIndex to it.selected }
    val entities =
      (0 until numFiles).map { idx ->
        TorrentFileEntity(
          taskId = task.id,
          fileIndex = idx,
          relativePath = fs.filePath(idx).replace('\\', '/'),
          sizeBytes = fs.fileSize(idx),
          downloadedBytes = 0L,
          selected = existingSelections[idx] ?: true,
        )
      }
    repository.replaceTorrentFiles(task.id, entities)

    val existingTrackers = StringListJson.decode(task.trackersJson)
    val metaTrackers = ti.trackers().mapNotNull { it.url()?.takeIf(String::isNotBlank) }
    val mergedTrackers =
      (existingTrackers + metaTrackers)
        .distinct()
        .ifEmpty { listOf("udp://tracker.opentrackr.org:1337/announce") }

    val selectedTotal = entities.filter { it.selected }.sumOf { it.sizeBytes }
    return task.copy(
      fileName = ti.name().takeIf { !it.isNullOrBlank() } ?: task.fileName,
      infoHash = hashHex,
      torrentFilePath = torrentFilePath,
      totalBytes = if (selectedTotal > 0L) selectedTotal else ti.totalSize(),
      trackersJson = StringListJson.encode(mergedTrackers),
      statusNote = null,
    )
  }

  private fun findHandle(task: DownloadTaskEntity): TorrentHandle? {
    val knownHash = taskToHash[task.id] ?: task.infoHash?.lowercase()
    if (!knownHash.isNullOrBlank() && sessionStarted) {
      val h = runCatching { sessionManager.find(Sha1Hash(knownHash)) }.getOrNull()
      if (h != null && h.isValid) {
        registerHash(task.id, knownHash)
        return h
      }
    }
    return null
  }

  private fun findHandleByTaskId(taskId: String): TorrentHandle? {
    val hash = taskToHash[taskId] ?: return null
    if (!sessionStarted) return null
    return runCatching { sessionManager.find(Sha1Hash(hash)) }.getOrNull()?.takeIf { it.isValid }
  }

  private fun registerHash(taskId: String, hashHex: String) {
    val clean = hashHex.lowercase()
    taskToHash[taskId] = clean
    hashToTask[clean] = taskId
  }

  private fun extractMagnetInfoHash(magnet: String): String? {
    val match = Regex("""urn:btih:([a-fA-F0-9]{40}|[A-Za-z2-7]{32})""").find(magnet)
    return match?.groupValues?.getOrNull(1)?.lowercase()
  }

  private fun extractMagnetTrackers(magnet: String): List<String> {
    val parts = magnet.split('&')
    return parts
      .filter { it.startsWith("tr=", ignoreCase = true) }
      .mapNotNull { raw ->
        runCatching { java.net.URLDecoder.decode(raw.substringAfter('='), "UTF-8") }.getOrNull()
      }
      .filter { it.isNotBlank() }
      .distinct()
  }
}
