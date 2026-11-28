package com.example.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

object DownloadStorageHelper {
  fun stagingRoot(context: Context): File =
    File(context.filesDir, "download_staging").apply { mkdirs() }

  fun taskStagingDir(context: Context, taskId: String): File =
    File(stagingRoot(context), sanitizeSegment(taskId)).apply { mkdirs() }

  fun torrentsDir(context: Context): File =
    File(context.filesDir, "torrents").apply { mkdirs() }

  fun stagedTorrentsDir(context: Context): File =
    File(context.filesDir, "staged_torrents").apply { mkdirs() }

  fun stagedTorrentFile(context: Context, stagingKey: String): File =
    File(stagedTorrentsDir(context), "${sanitizeSegment(stagingKey)}.torrent")

  fun magnetPreviewTempDir(context: Context): File =
    File(context.cacheDir, "magnet_meta").apply { mkdirs() }

  fun cleanupStagedTorrents(context: Context, keepPaths: Set<String> = emptySet()) {
    runCatching {
      val dir = stagedTorrentsDir(context)
      dir.listFiles()?.forEach { file ->
        if (file.absolutePath !in keepPaths) {
          file.delete()
        }
      }
    }
  }

  fun torrentFileForTask(context: Context, taskId: String): File =
    File(torrentsDir(context), "${sanitizeSegment(taskId)}.torrent")

  fun resumeFileForTask(context: Context, taskId: String): File =
    File(torrentsDir(context), "${sanitizeSegment(taskId)}.resume")

  fun partFileForTask(context: Context, taskId: String, fileName: String): File {
    val cleanName = sanitizeFileName(fileName)
    return File(taskStagingDir(context, taskId), "$cleanName.part")
  }

  /**
   * Exports a completed local file to either:
   * 1) Persisted SAF OpenDocumentTree URI (saveTreeUri),
   * 2) MediaStore.Downloads (API 29+) under Downloads/<subfolder>, or
   * 3) App external Downloads folder fallback (API 26-28 without broad storage permissions).
   * Returns the exported URI string (or file:// URI) for tracking and future Delete + Files.
   */
  fun exportCompletedFile(
    context: Context,
    sourceFile: File,
    relativeSubPath: String,
    savePathDisplay: String,
    saveTreeUri: String?,
  ): String? {
    if (!sourceFile.exists() || !sourceFile.isFile) return null
    val normalizedRel = relativeSubPath.trim('/').replace('\\', '/')
    val fileName = sanitizeFileName(normalizedRel.substringAfterLast('/').ifEmpty { sourceFile.name })
    val parentRel = normalizedRel.substringBeforeLast('/', "").trim('/')
    val mimeType = guessMimeType(fileName)

    if (!saveTreeUri.isNullOrBlank()) {
      val safUri =
        exportToSafTree(
          context = context,
          sourceFile = sourceFile,
          treeUri = Uri.parse(saveTreeUri),
          subFolders = parentRel.split('/').filter { it.isNotEmpty() },
          fileName = fileName,
          mimeType = mimeType,
        )
      if (safUri != null) return safUri.toString()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val baseRel = resolveMediaStoreDownloadsPath(savePathDisplay)
      val fullRel = if (parentRel.isEmpty()) baseRel else "$baseRel/$parentRel"
      val values =
        ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, fileName)
          put(MediaStore.Downloads.MIME_TYPE, mimeType)
          put(MediaStore.Downloads.RELATIVE_PATH, fullRel)
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
      val resolver = context.contentResolver
      val uri =
        runCatching { resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) }
          .getOrNull()
      if (uri != null) {
        val copied =
          runCatching {
            resolver.openOutputStream(uri)?.use { out ->
              FileInputStream(sourceFile).use { input -> input.copyTo(out, bufferSize = 65536) }
            } != null
          }.getOrDefault(false)
        if (copied) {
          val doneValues = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
          runCatching { resolver.update(uri, doneValues, null, null) }
          return uri.toString()
        } else {
          runCatching { resolver.delete(uri, null, null) }
        }
      }
    }

    val extBase =
      context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: File(context.filesDir, "Downloads")
    val subFolder = resolveSubfolderName(savePathDisplay)
    val targetDir =
      listOf(subFolder, parentRel)
        .filter { it.isNotEmpty() }
        .fold(extBase) { acc, seg -> File(acc, sanitizeSegment(seg)) }
        .apply { mkdirs() }
    val dest = uniqueFile(targetDir, fileName)
    return runCatching {
      FileInputStream(sourceFile).use { input ->
        dest.outputStream().use { out -> input.copyTo(out, bufferSize = 65536) }
      }
      Uri.fromFile(dest).toString()
    }.getOrNull()
  }

  fun deleteTaskFiles(context: Context, taskId: String, exportedUris: List<String>) {
    exportedUris.forEach { rawUri ->
      runCatching {
        val uri = Uri.parse(rawUri)
        when (uri.scheme) {
          "content" -> {
            if (!DocumentsContract.deleteDocument(context.contentResolver, uri)) {
              context.contentResolver.delete(uri, null, null)
            }
          }
          "file" -> {
            uri.path?.let { File(it).deleteRecursively() }
          }
        }
      }
    }
    runCatching { taskStagingDir(context, taskId).deleteRecursively() }
    runCatching { torrentFileForTask(context, taskId).delete() }
    runCatching { resumeFileForTask(context, taskId).delete() }
  }

  fun deleteStagingAndTorrentMetaOnly(context: Context, taskId: String) {
    runCatching { taskStagingDir(context, taskId).deleteRecursively() }
    runCatching { torrentFileForTask(context, taskId).delete() }
    runCatching { resumeFileForTask(context, taskId).delete() }
  }

  fun readBytesFromUriOrFile(
    context: Context,
    rawSource: String,
    maxBytes: Long = 16L * 1024L * 1024L,
  ): ByteArray? =
    runCatching {
      val uri = Uri.parse(rawSource)
      val input: InputStream? =
        when (uri.scheme) {
          "content", "file" -> context.contentResolver.openInputStream(uri)
          else -> File(rawSource).takeIf { it.exists() && it.isFile }?.inputStream()
        }
      input?.use { stream ->
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16_384)
        var total = 0L
        while (true) {
          val read = stream.read(buf)
          if (read <= 0) break
          total += read
          if (total > maxBytes) return@runCatching null
          out.write(buf, 0, read)
        }
        out.toByteArray()
      }
    }.getOrNull()

  fun resolveUriDisplayName(context: Context, uri: Uri): String? =
    runCatching {
      context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else null
        }
    }.getOrNull()

  private fun exportToSafTree(
    context: Context,
    sourceFile: File,
    treeUri: Uri,
    subFolders: List<String>,
    fileName: String,
    mimeType: String,
  ): Uri? {
    return runCatching {
      val resolver = context.contentResolver
      var parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
      for (folder in subFolders) {
        val clean = sanitizeSegment(folder)
        val existing = findChildDocument(context, treeUri, parentDocId, clean)
        val createdDir =
          existing
            ?: DocumentsContract.createDocument(
              resolver,
              DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId),
              DocumentsContract.Document.MIME_TYPE_DIR,
              clean,
            )?.let { DocumentsContract.getDocumentId(it) }
            ?: return@runCatching null
        parentDocId = createdDir
      }
      val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
      findChildDocument(context, treeUri, parentDocId, fileName)?.let { oldDocId ->
        runCatching {
          DocumentsContract.deleteDocument(
            resolver,
            DocumentsContract.buildDocumentUriUsingTree(treeUri, oldDocId),
          )
        }
      }
      val createdUri =
        DocumentsContract.createDocument(resolver, parentUri, mimeType, fileName) ?: return null
      resolver.openOutputStream(createdUri)?.use { out ->
        FileInputStream(sourceFile).use { input -> input.copyTo(out, bufferSize = 65536) }
      }
      createdUri
    }.getOrNull()
  }

  private fun findChildDocument(
    context: Context,
    treeUri: Uri,
    parentDocId: String,
    displayName: String,
  ): String? {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      )
    return runCatching {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
        while (c.moveToNext()) {
          if (c.getString(1) == displayName) return c.getString(0)
        }
        null
      }
    }.getOrNull()
  }

  private fun resolveMediaStoreDownloadsPath(savePath: String): String {
    val cleaned = savePath.trim().replace('\\', '/').trim('/')
    val withoutPrefix =
      when {
        cleaned.startsWith("Downloads/", ignoreCase = true) -> cleaned.substring("Downloads/".length)
        cleaned.equals("Downloads", ignoreCase = true) -> ""
        cleaned.startsWith("Download/", ignoreCase = true) -> cleaned.substring("Download/".length)
        cleaned.equals("Download", ignoreCase = true) -> ""
        else -> cleaned
      }
    val safeSegments =
      withoutPrefix
        .split('/')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "." && it != ".." }
        .map { sanitizeSegment(it) }
    return if (safeSegments.isEmpty()) Environment.DIRECTORY_DOWNLOADS
    else "${Environment.DIRECTORY_DOWNLOADS}/${safeSegments.joinToString("/")}"
  }

  private fun resolveSubfolderName(savePath: String): String {
    val cleaned = savePath.trim().replace('\\', '/').trim('/')
    return when {
      cleaned.startsWith("Downloads/", ignoreCase = true) -> cleaned.substring("Downloads/".length)
      cleaned.equals("Downloads", ignoreCase = true) -> ""
      else -> cleaned
    }
  }

  private fun uniqueFile(dir: File, name: String): File {
    val candidate = File(dir, name)
    if (!candidate.exists()) return candidate
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.substring(0, dot) else name
    val ext = if (dot > 0) name.substring(dot) else ""
    var counter = 1
    while (true) {
      val next = File(dir, "$stem ($counter)$ext")
      if (!next.exists()) return next
      counter++
    }
  }

  fun sanitizeFileName(raw: String): String {
    val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim()
    return cleaned.ifEmpty { "download.bin" }.take(180)
  }

  private fun sanitizeSegment(raw: String): String =
    raw.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().ifEmpty { "item" }

  private fun guessMimeType(fileName: String): String {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
  }
}
