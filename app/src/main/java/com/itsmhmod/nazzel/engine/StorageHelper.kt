package com.itsmhmod.nazzel.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class SavedPublicFile(
    val uriString: String,
    val displayPath: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val fileName: String
)

object StorageHelper {

    fun sanitizeFileName(raw: String, fallback: String = "nazzel_media"): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
            .take(100)
        return cleaned.ifBlank { fallback }
    }

    /**
     * Strips #hashtags (Arabic & English) and noisy trailing separators from social titles
     * while preserving meaningful text. Falls back to original trimmed string if empty.
     */
    fun stripHashtagsAndNoise(raw: String): String {
        val stripped = raw
            .replace(Regex("#[\\p{L}\\p{N}_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('|', '-', '·', '•', '_', ' ')
        return stripped.ifBlank { raw.trim() }
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "flac" -> "audio/flac"
            "opus" -> "audio/opus"
            "wav" -> "audio/wav"
            "gif" -> "image/gif"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "srt", "vtt", "txt" -> "text/plain"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        }
    }

    /**
     * Saves media into the appropriate public MediaStore collection so videos & covers appear
     * IMMEDIATELY in Samsung Gallery, WhatsApp, and Music players:
     * - Video files -> Movies/Nazzel (MediaStore.Video)
     * - Audio files -> Music/Nazzel (MediaStore.Audio)
     * - Image files -> Pictures/Nazzel (MediaStore.Images)
     * - Other files -> Downloads/Nazzel (MediaStore.Downloads)
     */
    fun saveToPublicDownloads(
        context: Context,
        sourceFile: File,
        desiredFileName: String? = null,
        subfolder: String? = null
    ): SavedPublicFile {
        val safeName = sanitizeFileName(desiredFileName ?: sourceFile.name)
        val mime = guessMimeType(safeName)
        val safeSub = subfolder?.let { sanitizeFileName(it, "Playlist") }?.takeIf { it.isNotBlank() }

        val (baseEnvDir, collectionUri) = when {
            mime.startsWith("video/") -> Environment.DIRECTORY_MOVIES to MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            mime.startsWith("audio/") -> Environment.DIRECTORY_MUSIC to MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            mime.startsWith("image/") -> Environment.DIRECTORY_PICTURES to MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            else -> Environment.DIRECTORY_DOWNLOADS to if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relPath = buildString {
                append(baseEnvDir)
                append("/Nazzel")
                if (safeSub != null) {
                    append("/")
                    append(safeSub)
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collectionUri, values)
                ?: throw IllegalStateException("Failed to create MediaStore entry for $safeName")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: throw IllegalStateException("Failed to open output stream for $safeName")

                val done = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)

                return SavedPublicFile(
                    uriString = uri.toString(),
                    displayPath = "$relPath/$safeName",
                    fileSizeBytes = sourceFile.length(),
                    mimeType = mime,
                    fileName = safeName
                )
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            val subPath = if (safeSub != null) "Nazzel/$safeSub" else "Nazzel"
            val publicDir = File(Environment.getExternalStoragePublicDirectory(baseEnvDir), subPath)
            val target = runCatching {
                if (!publicDir.exists()) publicDir.mkdirs()
                val dest = uniqueFile(publicDir, safeName)
                sourceFile.copyTo(dest, overwrite = true)
                dest
            }.getOrElse {
                val appExtBase = context.getExternalFilesDir(baseEnvDir) ?: context.filesDir
                val fallbackDir = File(appExtBase, subPath).apply { mkdirs() }
                val dest = uniqueFile(fallbackDir, safeName)
                sourceFile.copyTo(dest, overwrite = true)
                dest
            }
            android.media.MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mime), null)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            return SavedPublicFile(
                uriString = uri.toString(),
                displayPath = target.absolutePath,
                fileSizeBytes = target.length(),
                mimeType = mime,
                fileName = target.name
            )
        }
    }

    fun saveTextToPublicDownloads(
        context: Context,
        content: String,
        fileName: String,
        subfolder: String? = "Transcripts"
    ): SavedPublicFile {
        val tmp = File(context.cacheDir, "nazzel_txt_${System.currentTimeMillis()}_${sanitizeFileName(fileName)}")
        tmp.writeText(content, Charsets.UTF_8)
        return try {
            saveToPublicDownloads(context, tmp, fileName, subfolder)
        } finally {
            tmp.delete()
        }
    }

    /**
     * Copies a user-picked content:// URI into a pure-ASCII internal cache file so native tools never fail on Unicode paths.
     */
    fun copyUriToWorkFile(context: Context, uri: Uri, prefix: String = "studio_in"): File {
        val originalName = queryDisplayName(context, uri) ?: "${prefix}_${System.currentTimeMillis()}.mp4"
        val ext = originalName.substringAfterLast('.', "mp4")
            .filter { it.isLetterOrDigit() }
            .take(8)
            .ifBlank { "mp4" }
        val workDir = File(context.cacheDir, "studio_work").apply { mkdirs() }
        val outFile = File(workDir, "${prefix}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: throw IllegalStateException("Cannot read selected file")
        return outFile
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    fun uriExists(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun openMediaUri(context: Context, uriString: String, mimeType: String): Boolean {
        if (!uriExists(context, uriString)) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun shareMediaUri(context: Context, uriString: String, mimeType: String, title: String): Boolean {
        if (!uriExists(context, uriString)) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "—"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format("%.2f GB", bytes / gb)
            bytes >= mb -> String.format("%.1f MB", bytes / mb)
            bytes >= kb -> String.format("%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatDuration(seconds: Double?): String {
        if (seconds == null || seconds <= 0.0 || !seconds.isFinite()) return "0:00"
        val total = seconds.toLong()
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }

    fun calculateTempCacheBytes(context: Context): Long {
        val targets = listOf("studio_work", "studio_out", "studio_merge")
        var total = 0L
        context.cacheDir.listFiles()?.forEach { f ->
            if (f.name in targets || f.name.startsWith("dl_") || f.name.startsWith("sub_") || f.name.startsWith("cover_")) {
                total += f.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        }
        return total
    }

    fun clearTempCache(context: Context): Long {
        val before = calculateTempCacheBytes(context)
        val targets = listOf("studio_work", "studio_out", "studio_merge")
        context.cacheDir.listFiles()?.forEach { f ->
            if (f.name in targets || f.name.startsWith("dl_") || f.name.startsWith("sub_") || f.name.startsWith("cover_")) {
                f.deleteRecursively()
            }
        }
        return before
    }

    fun getAvailableStorageBytes(context: Context): Long {
        return runCatching {
            val stat = android.os.StatFs(context.cacheDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(Long.MAX_VALUE)
    }

    /**
     * Checks whether the device has enough free space to safely buffer + copy a media file.
     * Requires at least 2x estimated file size + 50 MB buffer, or at least [minBufferBytes] when size is unknown.
     */
    fun hasEnoughSpaceForDownload(
        availableBytes: Long,
        estimatedFileBytes: Long? = null,
        minBufferBytes: Long = 120L * 1024L * 1024L
    ): Boolean {
        if (availableBytes <= 0L) return false
        val required = if (estimatedFileBytes != null && estimatedFileBytes > 0L) {
            (estimatedFileBytes * 2L) + (50L * 1024L * 1024L)
        } else {
            minBufferBytes
        }
        return availableBytes >= required
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var i = 1
        while (candidate.exists()) {
            val next = if (ext.isNotEmpty()) "${base}_($i).$ext" else "${base}_($i)"
            candidate = File(dir, next)
            i++
        }
        return candidate
    }
}
