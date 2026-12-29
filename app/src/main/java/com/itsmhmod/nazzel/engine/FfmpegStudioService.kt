package com.itsmhmod.nazzel.engine

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.itsmhmod.nazzel.data.FfprobeResult
import com.itsmhmod.nazzel.data.FfprobeStreamInfo
import com.itsmhmod.nazzel.data.QuickMediaMeta
import com.itsmhmod.nazzel.data.StudioOperation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% Offline Media Tools Studio service.
 * - Zero-copy instant inspection via Android MediaExtractor & MediaMetadataRetriever (< 50ms, no gigabyte cache copies).
 * - Accurate trim-aware Target MB & progress math, audio-only protection, GIF 15s auto-cap, and Quick Cut mode.
 * - Lossless video merge with automatic filter_complex resolution/audio normalization fallback for mixed clips.
 */
class FfmpegStudioService(
    private val appContext: Context,
    private val engineManager: EngineManager
) {
    private val json = Json { ignoreUnknownKeys = true }

    data class StudioRunResult(
        val savedFile: SavedPublicFile,
        val originalSizeBytes: Long
    )

    /**
     * Parses flexible user timestamps: "90", "1:05", "01:05", "1:02:30" into seconds.
     */
    fun parseUserTimeToSeconds(raw: String): Double? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        val parts = t.split(":")
        return when (parts.size) {
            1 -> parts[0].toDoubleOrNull()?.takeIf { it >= 0.0 }
            2 -> {
                val m = parts[0].toLongOrNull() ?: return null
                val s = parts[1].toDoubleOrNull() ?: return null
                if (m < 0 || s < 0.0 || s >= 60.0) return null
                m * 60.0 + s
            }
            3 -> {
                val h = parts[0].toLongOrNull() ?: return null
                val m = parts[1].toLongOrNull() ?: return null
                val s = parts[2].toDoubleOrNull() ?: return null
                if (h < 0 || m < 0 || m >= 60 || s < 0.0 || s >= 60.0) return null
                h * 3600.0 + m * 60.0 + s
            }
            else -> null
        }
    }

    private fun formatSecondsForFfmpeg(sec: Double): String {
        val total = sec.coerceAtLeast(0.0)
        val h = (total / 3600).toInt()
        val m = ((total % 3600) / 60).toInt()
        val s = total % 60.0
        return String.format(java.util.Locale.US, "%02d:%02d:%05.2f", h, m, s)
    }

    private fun queryFileSizeBytes(uri: Uri): Long {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) c.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    /**
     * Zero-copy instant metadata peek directly on a content:// Uri (< 50ms).
     */
    suspend fun quickInspectUri(uri: Uri): QuickMediaMeta = withContext(Dispatchers.IO) {
        val displayName = StorageHelper.queryDisplayName(appContext, uri) ?: "Selected Media"
        val sizeBytes = queryFileSizeBytes(uri)
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(appContext, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" ||
                (w != null && h != null && w > 0 && h > 0)
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            QuickMediaMeta(
                displayName = displayName,
                sizeBytes = sizeBytes,
                durationSec = durMs?.let { it / 1000.0 },
                width = w,
                height = h,
                hasVideo = hasVideo,
                hasAudio = hasAudio
            )
        } catch (_: Exception) {
            val ext = displayName.substringAfterLast('.', "").lowercase()
            val audioExts = setOf("mp3", "m4a", "wav", "flac", "opus", "ogg", "aac")
            QuickMediaMeta(
                displayName = displayName,
                sizeBytes = sizeBytes,
                durationSec = null,
                hasVideo = ext !in audioExts,
                hasAudio = true
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Inspects a media file instantly using Android MediaExtractor + MediaMetadataRetriever (zero copy!).
     * Falls back to ffprobe only for containers unsupported by Android's native extractor.
     */
    suspend fun probeUri(uri: Uri): FfprobeResult = withContext(Dispatchers.IO) {
        val displayName = StorageHelper.queryDisplayName(appContext, uri) ?: "media"
        val fastResult = runCatching { fastNativeProbeUri(uri, displayName) }.getOrNull()
        if (fastResult != null && fastResult.streams.isNotEmpty()) {
            return@withContext fastResult
        }

        // Fallback to ffprobe for exotic containers
        if (!engineManager.initialize()) {
            throw IllegalStateException("Engine failed to initialize")
        }
        val workFile = StorageHelper.copyUriToWorkFile(appContext, uri, "probe")
        try {
            probeFile(workFile, displayName)
        } finally {
            workFile.delete()
        }
    }

    private fun cleanContainerName(displayName: String, rawFormat: String? = null): String {
        val ext = displayName.substringAfterLast('.', "").uppercase()
        if (ext in setOf("MP4", "M4V", "MOV", "MKV", "WEBM", "MP3", "M4A", "WAV", "FLAC", "OPUS", "OGG", "AAC", "AVI", "3GP", "GIF")) {
            return ext
        }
        val raw = rawFormat?.lowercase().orEmpty()
        return when {
            raw.contains("mp4") -> "MP4"
            raw.contains("matroska") -> "MKV"
            raw.contains("webm") -> "WebM"
            raw.contains("mp3") -> "MP3"
            raw.contains("flac") -> "FLAC"
            raw.contains("ogg") -> "OGG"
            raw.contains("wav") -> "WAV"
            else -> ext.ifBlank { rawFormat?.substringBefore(',')?.uppercase() ?: "MEDIA" }
        }
    }

    private fun mimeToCodecName(mime: String): String = when (mime.lowercase()) {
        "video/avc" -> "h264"
        "video/hevc" -> "h265"
        "video/x-vnd.on2.vp9" -> "vp9"
        "video/x-vnd.on2.vp8" -> "vp8"
        "video/av01" -> "av1"
        "video/mp4v-es" -> "mpeg4"
        "audio/mp4a-latm" -> "aac"
        "audio/mpeg" -> "mp3"
        "audio/opus" -> "opus"
        "audio/vorbis" -> "vorbis"
        "audio/flac" -> "flac"
        "audio/raw" -> "pcm"
        else -> mime.substringAfter('/')
    }

    private fun isWhatsAppFriendly(formatName: String, streams: List<FfprobeStreamInfo>): Boolean {
        val video = streams.firstOrNull { it.codecType == "video" }
        val audio = streams.firstOrNull { it.codecType == "audio" }
        if (video == null) {
            return audio?.codecName?.lowercase() in setOf("aac", "mp3", "opus")
        }
        val vCodec = video.codecName.lowercase()
        val aCodec = audio?.codecName?.lowercase()
        val okContainer = formatName.uppercase() in setOf("MP4", "M4V", "MOV", "3GP")
        val okVideo = vCodec in setOf("h264", "avc", "avc1")
        val okAudio = aCodec == null || aCodec in setOf("aac", "mp3", "mp4a")
        return okContainer && okVideo && okAudio
    }

    private fun fastNativeProbeUri(uri: Uri, displayName: String): FfprobeResult {
        val sizeBytes = queryFileSizeBytes(uri).takeIf { it > 0L }
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            retriever.setDataSource(appContext, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val durationSec = durMs?.let { it / 1000.0 }
            val overallBitRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0

            extractor.setDataSource(appContext, uri, null)
            val streams = mutableListOf<FfprobeStreamInfo>()
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                val type = when {
                    mime.startsWith("video/") -> "video"
                    mime.startsWith("audio/") -> "audio"
                    mime.startsWith("text/") || mime.contains("subtitle") -> "subtitle"
                    else -> "other"
                }
                var w = if (fmt.containsKey(MediaFormat.KEY_WIDTH)) fmt.getInteger(MediaFormat.KEY_WIDTH) else null
                var h = if (fmt.containsKey(MediaFormat.KEY_HEIGHT)) fmt.getInteger(MediaFormat.KEY_HEIGHT) else null
                if (type == "video" && (rotation == 90 || rotation == 270) && w != null && h != null) {
                    val tmp = w
                    w = h
                    h = tmp
                }
                val fps = if (fmt.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                    runCatching { fmt.getInteger(MediaFormat.KEY_FRAME_RATE) }.getOrElse {
                        runCatching { fmt.getFloat(MediaFormat.KEY_FRAME_RATE).roundToInt() }.getOrNull()
                    }
                } else null
                val br = if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                    runCatching { fmt.getInteger(MediaFormat.KEY_BIT_RATE).toLong() }.getOrNull()
                } else null
                val sr = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    runCatching { fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).toString() }.getOrNull()
                } else null
                val ch = if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    runCatching { fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }.getOrNull()
                } else null

                streams += FfprobeStreamInfo(
                    index = i,
                    codecType = type,
                    codecName = mimeToCodecName(mime),
                    width = w,
                    height = h,
                    fps = fps,
                    bitRate = br,
                    sampleRate = sr,
                    channels = ch
                )
            }

            val formatName = cleanContainerName(displayName)
            val computedBitRate = overallBitRate ?: if (sizeBytes != null && durationSec != null && durationSec > 0.5) {
                ((sizeBytes * 8.0) / durationSec).toLong()
            } else null

            return FfprobeResult(
                fileName = displayName,
                formatName = formatName,
                durationSec = durationSec,
                sizeBytes = sizeBytes,
                bitRate = computedBitRate,
                streams = streams,
                isWhatsAppCompatible = isWhatsAppFriendly(formatName, streams),
                hasVideoStream = streams.any { it.codecType == "video" }
            )
        } finally {
            runCatching { retriever.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun probeFile(file: File, displayName: String = file.name): FfprobeResult =
        withContext(Dispatchers.IO) {
            val args = listOf(
                "-v", "quiet",
                "-print_format", "json",
                "-show_format",
                "-show_streams",
                file.absolutePath
            )
            val pb = engineManager.createNativeProcessBuilder("libffprobe.so", args)
            val proc = pb.start()
            val stdout = proc.inputStream.bufferedReader().use { it.readText() }
            val stderr = proc.errorStream.bufferedReader().use { it.readText() }
            val code = proc.waitFor()
            if (code != 0 || stdout.isBlank()) {
                throw IllegalStateException(stderr.trim().takeLast(240).ifBlank { "Probe failed (exit $code)" })
            }

            val root = json.parseToJsonElement(stdout).jsonObject
            val fmt = root["format"] as? JsonObject
            val streams = (root["streams"] as? JsonArray).orEmpty().mapNotNull { elem ->
                val s = elem as? JsonObject ?: return@mapNotNull null
                val rawFps = s["avg_frame_rate"]?.jsonPrimitive?.contentOrNull
                    ?: s["r_frame_rate"]?.jsonPrimitive?.contentOrNull
                val fps = parseFractionFps(rawFps)
                FfprobeStreamInfo(
                    index = s["index"]?.jsonPrimitive?.intOrNull ?: 0,
                    codecType = s["codec_type"]?.jsonPrimitive?.contentOrNull ?: "unknown",
                    codecName = s["codec_name"]?.jsonPrimitive?.contentOrNull ?: "unknown",
                    width = s["width"]?.jsonPrimitive?.intOrNull,
                    height = s["height"]?.jsonPrimitive?.intOrNull,
                    fps = fps,
                    bitRate = s["bit_rate"]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                    sampleRate = s["sample_rate"]?.jsonPrimitive?.contentOrNull,
                    channels = s["channels"]?.jsonPrimitive?.intOrNull
                )
            }

            val formatName = cleanContainerName(displayName, fmt?.get("format_name")?.jsonPrimitive?.contentOrNull)
            FfprobeResult(
                fileName = displayName,
                formatName = formatName,
                durationSec = fmt?.get("duration")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull(),
                sizeBytes = fmt?.get("size")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: file.length(),
                bitRate = fmt?.get("bit_rate")?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                streams = streams,
                isWhatsAppCompatible = isWhatsAppFriendly(formatName, streams),
                hasVideoStream = streams.any { it.codecType == "video" }
            )
        }

    private fun parseFractionFps(raw: String?): Int? {
        if (raw.isNullOrBlank() || raw == "0/0") return null
        val parts = raw.split("/")
        return if (parts.size == 2) {
            val num = parts[0].toDoubleOrNull() ?: return null
            val den = parts[1].toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
            (num / den).roundToInt().takeIf { it in 1..240 }
        } else {
            raw.toDoubleOrNull()?.roundToInt()?.takeIf { it in 1..240 }
        }
    }

    suspend fun runOperation(
        inputUri: Uri,
        operation: StudioOperation,
        targetSizeMb: Double = 16.0,
        startTime: String = "",
        endTime: String = "",
        isArabic: Boolean = true,
        onProgress: (progress: Float, status: String) -> Unit = { _, _ -> }
    ): StudioRunResult = withContext(Dispatchers.IO) {
        if (!engineManager.initialize()) {
            throw IllegalStateException("Engine failed to initialize")
        }

        // Validate trim inputs BEFORE copying the file
        val trimmedStart = startTime.trim()
        val trimmedEnd = endTime.trim()
        val startSec = if (trimmedStart.isNotEmpty()) {
            parseUserTimeToSeconds(trimmedStart) ?: throw IllegalArgumentException("Invalid trim range")
        } else null
        val endSec = if (trimmedEnd.isNotEmpty()) {
            parseUserTimeToSeconds(trimmedEnd) ?: throw IllegalArgumentException("Invalid trim range")
        } else null
        if (startSec != null && endSec != null && endSec <= startSec) {
            throw IllegalArgumentException("End time must be greater than start time")
        }

        onProgress(-1f, if (isArabic) "جاري تجهيز الملف..." else "Preparing file...")
        val inputFile = StorageHelper.copyUriToWorkFile(appContext, inputUri, "studio")
        val originalBytes = inputFile.length()
        val fullDisplayName = StorageHelper.queryDisplayName(appContext, inputUri) ?: "media.mp4"
        val origName = fullDisplayName.substringBeforeLast('.')
        val origExt = fullDisplayName.substringAfterLast('.', "mp4").lowercase().ifBlank { "mp4" }
        val outDir = File(appContext.cacheDir, "studio_out").apply { mkdirs() }
        var outFile: File? = null

        try {
            val probe = runCatching { probeFile(inputFile, fullDisplayName) }.getOrNull()
            val hasVideo = probe?.streams?.any { it.codecType == "video" } ?: true
            val hasAudio = probe?.streams?.any { it.codecType == "audio" } ?: true
            val totalDurationSec = probe?.durationSec ?: 0.0

            if (!hasVideo && operation.requiresVideo) {
                throw IllegalArgumentException("Cannot run video operation on audio-only file")
            }

            // Compute exact effective duration when trimming
            val hasTrim = startSec != null || endSec != null
            val effStart = startSec ?: 0.0
            val effEnd = when {
                endSec != null && totalDurationSec > 0.0 -> min(endSec, totalDurationSec)
                endSec != null -> endSec
                totalDurationSec > 0.0 -> totalDurationSec
                else -> 0.0
            }
            var effectiveDurationSec = if (effEnd > effStart) effEnd - effStart else totalDurationSec

            var ext = ".mp4"
            var suffix = "_converted"
            var speedFactor = 1.0
            var autoCapDurationSec: Double? = null
            val encodeArgs = mutableListOf<String>()

            when (operation) {
                StudioOperation.TRIM_ONLY -> {
                    ext = if (!hasVideo) ".$origExt" else ".mp4"
                    suffix = "_cut"
                    encodeArgs += listOf("-c", "copy")
                    if (hasVideo) encodeArgs += listOf("-movflags", "+faststart")
                }
                StudioOperation.TO_MP3 -> {
                    ext = ".mp3"
                    suffix = "_audio"
                    encodeArgs += listOf("-vn", "-codec:a", "libmp3lame", "-qscale:a", "2")
                }
                StudioOperation.TO_MP4 -> {
                    ext = ".mp4"
                    suffix = "_mp4"
                    encodeArgs += listOf(
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "22",
                        "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                    )
                    if (hasAudio) encodeArgs += listOf("-c:a", "aac", "-b:a", "128k") else encodeArgs += "-an"
                }
                StudioOperation.COMPRESS -> {
                    ext = ".mp4"
                    suffix = "_compressed"
                    encodeArgs += listOf(
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "28",
                        "-vf", "scale='min(1280,iw)':-2",
                        "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                    )
                    if (hasAudio) encodeArgs += listOf("-c:a", "aac", "-b:a", "128k") else encodeArgs += "-an"
                }
                StudioOperation.TARGET_SIZE -> {
                    ext = ".mp4"
                    val targetMb = targetSizeMb.coerceIn(1.0, 2000.0)
                    if (!hasTrim && originalBytes > 0L && originalBytes <= (targetMb * 1024.0 * 1024.0 * 0.98).toLong()) {
                        throw IllegalArgumentException("File is already smaller than target size")
                    }
                    suffix = "_${targetMb.roundToInt()}mb"
                    val durationSec = max(1.0, effectiveDurationSec.takeIf { it > 0.0 } ?: 60.0)
                    val audioKbps = if (!hasAudio) 0 else if (targetMb <= 10.0) 64 else 96
                    val totalKbps = (targetMb * 8192.0 * 0.90) / durationSec
                    val videoKbps = max(120, (totalKbps - audioKbps).toInt())
                    onProgress(
                        0.02f,
                        if (isArabic) "جاري الضغط إلى ${targetMb.roundToInt()} ميجابايت..." else "Compressing to ${targetMb.roundToInt()} MB..."
                    )
                    encodeArgs += listOf(
                        "-c:v", "libx264", "-preset", "veryfast",
                        "-b:v", "${videoKbps}k",
                        "-maxrate", "${videoKbps}k",
                        "-bufsize", "${videoKbps * 2}k",
                        "-vf", "scale='min(1280,iw)':-2",
                        "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                    )
                    if (hasAudio) encodeArgs += listOf("-c:a", "aac", "-b:a", "${audioKbps}k") else encodeArgs += "-an"
                }
                StudioOperation.TO_GIF -> {
                    ext = ".gif"
                    suffix = "_clip"
                    if (!hasTrim && totalDurationSec > 20.0) {
                        autoCapDurationSec = 15.0
                        effectiveDurationSec = 15.0
                    }
                    encodeArgs += listOf("-vf", "fps=12,scale=480:-1:flags=lanczos")
                }
                StudioOperation.MUTE -> {
                    ext = ".mp4"
                    suffix = "_muted"
                    encodeArgs += listOf("-c:v", "copy", "-an", "-movflags", "+faststart")
                }
                StudioOperation.SPEED_1_5X -> {
                    speedFactor = 1.5
                    suffix = "_1.5x"
                    if (hasVideo) {
                        ext = ".mp4"
                        encodeArgs += listOf(
                            "-filter:v", "setpts=PTS/1.5",
                            "-c:v", "libx264", "-preset", "veryfast",
                            "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                        )
                        if (hasAudio) encodeArgs += listOf("-filter:a", "atempo=1.5", "-c:a", "aac")
                        else encodeArgs += "-an"
                    } else {
                        ext = ".mp3"
                        encodeArgs += listOf("-vn", "-filter:a", "atempo=1.5", "-codec:a", "libmp3lame", "-qscale:a", "2")
                    }
                }
                StudioOperation.SPEED_2X -> {
                    speedFactor = 2.0
                    suffix = "_2x"
                    if (hasVideo) {
                        ext = ".mp4"
                        encodeArgs += listOf(
                            "-filter:v", "setpts=PTS/2.0",
                            "-c:v", "libx264", "-preset", "veryfast",
                            "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                        )
                        if (hasAudio) encodeArgs += listOf("-filter:a", "atempo=2.0", "-c:a", "aac")
                        else encodeArgs += "-an"
                    } else {
                        ext = ".mp3"
                        encodeArgs += listOf("-vn", "-filter:a", "atempo=2.0", "-codec:a", "libmp3lame", "-qscale:a", "2")
                    }
                }
            }

            val finalName = "${StorageHelper.sanitizeFileName(origName)}${suffix}_${System.currentTimeMillis() % 10000}$ext"
            outFile = File(outDir, "studio_tmp_${System.currentTimeMillis()}$ext")

            val args = mutableListOf("-y")
            if (startSec != null) {
                args += listOf("-ss", formatSecondsForFfmpeg(startSec))
            }
            args += listOf("-i", inputFile.absolutePath)
            if (endSec != null) {
                val clipLen = (endSec - (startSec ?: 0.0)).coerceAtLeast(0.5)
                args += listOf("-t", formatSecondsForFfmpeg(clipLen))
            } else if (autoCapDurationSec != null) {
                args += listOf("-t", formatSecondsForFfmpeg(autoCapDurationSec))
            }
            args += encodeArgs
            args += outFile.absolutePath

            val expectedOutputSec = (effectiveDurationSec / speedFactor).coerceAtLeast(0.0)
            runFfmpeg(args, expectedOutputSec) { pct, st -> onProgress(pct, st) }

            onProgress(0.98f, if (isArabic) "جاري الحفظ في المعرض..." else "Saving...")
            val saved = StorageHelper.saveToPublicDownloads(
                context = appContext,
                sourceFile = outFile,
                desiredFileName = finalName,
                subfolder = "Studio"
            )
            StudioRunResult(savedFile = saved, originalSizeBytes = originalBytes)
        } finally {
            inputFile.delete()
            outFile?.delete()
        }
    }

    suspend fun mergeVideos(
        inputUris: List<Uri>,
        isArabic: Boolean = true,
        onProgress: (progress: Float, status: String) -> Unit = { _, _ -> }
    ): StudioRunResult = withContext(Dispatchers.IO) {
        if (inputUris.size < 2) {
            throw IllegalArgumentException("Select at least 2 videos to merge")
        }
        if (!engineManager.initialize()) {
            throw IllegalStateException("Media service failed to initialize")
        }

        val copied = mutableListOf<File>()
        val outDir = File(appContext.cacheDir, "studio_merge").apply { mkdirs() }
        val listFile = File(outDir, "concat_${System.currentTimeMillis()}.txt")
        val finalName = "nazzel_merged_${System.currentTimeMillis() % 100000}.mp4"
        val outFile = File(outDir, "merge_tmp_${System.currentTimeMillis()}.mp4")

        try {
            var totalDurationSec = 0.0
            var totalOriginalBytes = 0L
            inputUris.forEachIndexed { idx, uri ->
                onProgress(
                    -1f,
                    if (isArabic) "تجهيز المقطع ${idx + 1} من ${inputUris.size}..." else "Preparing clip ${idx + 1}/${inputUris.size}..."
                )
                val meta = quickInspectUri(uri)
                totalDurationSec += meta.durationSec ?: 0.0
                val f = StorageHelper.copyUriToWorkFile(appContext, uri, "merge_$idx")
                totalOriginalBytes += f.length()
                copied.add(f)
            }

            val concatContent = copied.joinToString("\n") { f ->
                val escaped = f.absolutePath.replace("'", "'\\''")
                "file '$escaped'"
            }
            listFile.writeText(concatContent, Charsets.UTF_8)

            onProgress(0.02f, if (isArabic) "جاري دمج المقاطع..." else "Merging clips...")
            val losslessOk = runCatching {
                runFfmpeg(
                    listOf("-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath, "-c", "copy", "-movflags", "+faststart", outFile.absolutePath),
                    totalDurationSec
                ) { pct, st -> onProgress(pct, st) }
                true
            }.getOrDefault(false)

            if (!losslessOk || !outFile.exists() || outFile.length() == 0L) {
                onProgress(0.02f, if (isArabic) "توحيد الأبعاد والجودة والدمج..." else "Normalizing & merging clips...")
                val probes = copied.map { runCatching { probeFile(it) }.getOrNull() }
                val firstVid = probes.firstOrNull()?.streams?.firstOrNull { it.codecType == "video" }
                val rawW = (firstVid?.width ?: 1280).coerceIn(320, 1280)
                val rawH = (firstVid?.height ?: 720).coerceIn(320, 1280)
                val targetW = rawW - (rawW % 2)
                val targetH = rawH - (rawH % 2)
                val anyHasAudio = probes.any { p -> p?.streams?.any { it.codecType == "audio" } == true }

                val args = mutableListOf("-y")
                copied.forEach { f ->
                    args += listOf("-i", f.absolutePath)
                }

                val filterParts = mutableListOf<String>()
                val concatInputs = StringBuilder()
                copied.indices.forEach { idx ->
                    val clipHasAudio = probes[idx]?.streams?.any { it.codecType == "audio" } == true
                    val clipDur = (probes[idx]?.durationSec ?: 1.0).coerceAtLeast(0.5)
                    filterParts += "[$idx:v]scale=$targetW:$targetH:force_original_aspect_ratio=decrease,pad=$targetW:$targetH:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=30,format=yuv420p[v$idx]"
                    if (anyHasAudio) {
                        if (clipHasAudio) {
                            filterParts += "[$idx:a]aformat=sample_rates=44100:channel_layouts=stereo[a$idx]"
                        } else {
                            filterParts += "anullsrc=channel_layout=stereo:sample_rate=44100:d=$clipDur[a$idx]"
                        }
                        concatInputs.append("[v$idx][a$idx]")
                    } else {
                        concatInputs.append("[v$idx]")
                    }
                }

                val filterGraph = if (anyHasAudio) {
                    filterParts.joinToString(";") + ";${concatInputs}concat=n=${copied.size}:v=1:a=1[v][a]"
                } else {
                    filterParts.joinToString(";") + ";${concatInputs}concat=n=${copied.size}:v=1:a=0[v]"
                }

                args += listOf("-filter_complex", filterGraph, "-map", "[v]")
                if (anyHasAudio) args += listOf("-map", "[a]")
                args += listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p")
                if (anyHasAudio) args += listOf("-c:a", "aac", "-b:a", "128k") else args += "-an"
                args += listOf("-movflags", "+faststart", outFile.absolutePath)

                runFfmpeg(args, totalDurationSec) { pct, st -> onProgress(pct, st) }
            }

            onProgress(0.98f, if (isArabic) "جاري الحفظ في المعرض..." else "Saving...")
            val saved = StorageHelper.saveToPublicDownloads(
                context = appContext,
                sourceFile = outFile,
                desiredFileName = finalName,
                subfolder = "Studio"
            )
            StudioRunResult(savedFile = saved, originalSizeBytes = totalOriginalBytes)
        } finally {
            copied.forEach { it.delete() }
            listFile.delete()
            outFile.delete()
        }
    }

    @Volatile
    private var activeProcess: Process? = null

    fun cancelActiveProcess() {
        runCatching {
            activeProcess?.destroyForcibly()
            activeProcess = null
        }
    }

    private fun parseFfmpegTimeSeconds(timeStr: String): Double? {
        val parts = timeStr.split(":")
        if (parts.size != 3) return null
        val h = parts[0].toDoubleOrNull() ?: return null
        val m = parts[1].toDoubleOrNull() ?: return null
        val s = parts[2].toDoubleOrNull() ?: return null
        return h * 3600.0 + m * 60.0 + s
    }

    private fun runFfmpeg(
        args: List<String>,
        totalDurationSec: Double,
        onProgress: (Float, String) -> Unit
    ) {
        val pb = engineManager.createNativeProcessBuilder("libffmpeg.so", args).apply {
            redirectErrorStream(true)
        }
        val proc = pb.start()
        activeProcess = proc
        val lastLines = ArrayDeque<String>(25)
        try {
            BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    if (lastLines.size >= 25) lastLines.removeFirst()
                    lastLines.addLast(line)
                    if (line.contains("time=") || line.contains("frame=")) {
                        val timePart = line.substringAfter("time=", "").substringBefore(" ")
                        val speedPart = line.substringAfter("speed=", "").trim().substringBefore(" ")
                        if (timePart.isNotBlank()) {
                            val elapsed = parseFfmpegTimeSeconds(timePart)
                            val pct = if (elapsed != null && totalDurationSec > 0.5) {
                                (elapsed / totalDurationSec).toFloat().coerceIn(0.01f, 0.99f)
                            } else -1f
                            val label = if (speedPart.isNotBlank()) "$timePart · $speedPart" else timePart
                            onProgress(pct, label)
                        }
                    }
                    line = reader.readLine()
                }
            }
            val code = proc.waitFor()
            if (code != 0) {
                val tail = lastLines.takeLast(6).joinToString("\n")
                DiagnosticLogger.logError("STUDIO/FFMPEG", "exit=$code args=${args.take(12).joinToString(" ")} :: ${tail.take(280)}")
                throw IllegalStateException(tail.ifBlank { "Processing exited with code $code" })
            }
        } finally {
            if (activeProcess === proc) activeProcess = null
        }
    }
}
