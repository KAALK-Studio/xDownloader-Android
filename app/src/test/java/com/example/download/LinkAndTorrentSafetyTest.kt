package com.example.download

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.AppSettingsEntity
import com.example.data.DownloadTaskEntity
import com.example.ui.DownloadManagerViewModel
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LinkAndTorrentSafetyTest {

  @Test
  fun extractMagnetInfoHash_normalizesHexAndBase32To40CharHex() {
    // 20 bytes: 0x00, 0x01, ..., 0x13
    // Hex: 000102030405060708090a0b0c0d0e0f10111213
    // Base32: AAAQEAYEAUDAOCAJBIFQYDIOB4IBCEQT
    val hexMagnet =
      "magnet:?xt=urn:btih:000102030405060708090A0B0C0D0E0F10111213&dn=Sample+Hex"
    val base32Magnet =
      "magnet:?xt=urn:btih:AAAQEAYEAUDAOCAJBIFQYDIOB4IBCEQT&dn=Sample+Base32"

    val parsedHex = TorrentEngine.extractMagnetInfoHash(hexMagnet)
    val parsedBase32 = TorrentEngine.extractMagnetInfoHash(base32Magnet)

    assertEquals("000102030405060708090a0b0c0d0e0f10111213", parsedHex)
    assertEquals(parsedHex, parsedBase32)
    assertEquals(40, parsedBase32?.length)
  }

  @Test
  fun base32ToHex_rejectsInvalidLengthOrCharacters() {
    assertNull(TorrentEngine.base32ToHex("TOO_SHORT"))
    assertNull(TorrentEngine.base32ToHex("11111111111111111111111111111111")) // '1' invalid in Base32
  }

  @Test
  fun parseMixedLinks_andDetectSourceType_handleBatchMixedInputs() {
    val raw =
      """
      https://example.org/files/archive.tar.zst,
      http://mirror.example.org/distro.torrent?token=abc;
      magnet:?xt=urn:btih:AAAQEAYEAUDAOCAJBIFQYDIOB4IBCEQT&dn=Linux
      magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&tr=udp%3A%2F%2Ftracker.opentrackr.org%3A1337
      content://com.android.providers.downloads/document/42
      not-a-valid-link
      """.trimIndent()

    val links = DownloadManagerViewModel.parseMixedLinks(raw)
    assertEquals(5, links.size)
    assertEquals(DownloadSourceType.HTTP, DownloadManagerViewModel.detectSourceType(links[0]))
    assertEquals(DownloadSourceType.TORRENT, DownloadManagerViewModel.detectSourceType(links[1]))
    assertEquals(DownloadSourceType.MAGNET, DownloadManagerViewModel.detectSourceType(links[2]))
    assertEquals(DownloadSourceType.MAGNET, DownloadManagerViewModel.detectSourceType(links[3]))
    assertEquals(DownloadSourceType.TORRENT, DownloadManagerViewModel.detectSourceType(links[4]))
  }

  @Test
  fun addTasks_batchMagnets_andInvalidLinks_doNotCrashOrDuplicate() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = DownloadEngine.getInstance(context)
    engine.repository.saveSettings(AppSettingsEntity(maxConcurrent = 2, autoStartQueue = false))

    val magnetId1 = UUID.randomUUID().toString()
    val magnetId2 = UUID.randomUUID().toString()
    val torrentId = UUID.randomUUID().toString()
    val badHttpId = UUID.randomUUID().toString()

    val tasks =
      listOf(
        DownloadTaskEntity(
          id = magnetId1,
          sortOrder = 0,
          fileName = "Sample Hex",
          sourceHost = "Magnet / DHT Swarm",
          sourceUrl = "magnet:?xt=urn:btih:000102030405060708090a0b0c0d0e0f10111213&dn=Sample+Hex",
          sourceType = DownloadSourceType.MAGNET,
          status = DownloadStatus.QUEUED,
          savePath = "Downloads/xDownloader",
          downloadedBytes = 0L,
          totalBytes = 0L,
        ),
        DownloadTaskEntity(
          id = magnetId2,
          sortOrder = 1,
          fileName = "Sample Base32",
          sourceHost = "Magnet / DHT Swarm",
          sourceUrl = "magnet:?xt=urn:btih:AAAQEAYEAUDAOCAJBIFQYDIOB4IBCEQT&dn=Sample+Base32",
          sourceType = DownloadSourceType.MAGNET,
          status = DownloadStatus.QUEUED,
          savePath = "Downloads/xDownloader",
          downloadedBytes = 0L,
          totalBytes = 0L,
        ),
        DownloadTaskEntity(
          id = torrentId,
          sortOrder = 2,
          fileName = "missing.torrent",
          sourceHost = "Local .torrent file",
          sourceUrl = "content://invalid/missing.torrent",
          sourceType = DownloadSourceType.TORRENT,
          status = DownloadStatus.QUEUED,
          savePath = "Downloads/xDownloader",
          downloadedBytes = 0L,
          totalBytes = 0L,
        ),
        DownloadTaskEntity(
          id = badHttpId,
          sortOrder = 3,
          fileName = "bad.bin",
          sourceHost = "bad",
          sourceUrl = "http://[::1",
          sourceType = DownloadSourceType.HTTP,
          status = DownloadStatus.QUEUED,
          savePath = "Downloads/xDownloader",
          downloadedBytes = 0L,
          totalBytes = 0L,
        ),
      )

    engine.addTasks(tasks, startImmediately = false)

    val saved = engine.repository.getAllTasks().map { it.task }.associateBy { it.id }
    assertNotNull(saved[magnetId1])
    assertNotNull(saved[magnetId2])
    assertNotNull(saved[torrentId])
    assertNotNull(saved[badHttpId])
    assertEquals("000102030405060708090a0b0c0d0e0f10111213", saved[magnetId2]?.infoHash)
    assertTrue(AppDatabase.getInstance(context).isOpen || saved.size >= 4)

    // Clean up tasks created by test
    engine.removeTasks(tasks.map { it.id }.toSet(), deleteFiles = true)
  }
}
