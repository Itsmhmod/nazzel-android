package com.itsmhmod.nazzel.engine

import android.content.Context
import android.net.Uri
import com.itsmhmod.nazzel.data.FfprobeResult
import com.itsmhmod.nazzel.data.FfprobeStreamInfo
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
import kotlin.math.roundToInt

/**
 * 100% Offline FFmpeg 7.1.1 & FFprobe Media Tools Studio.
 * - Uses yuv420p + faststart so every MP4 plays reliably in WhatsApp, Telegram, Instagram & Samsung Gallery.
 * - Probes audio streams before applying atempo filters so silent videos never crash.
 * - Lossless merge (-c copy) with automatic re-encode fallback when clips have mismatched codecs.
 */
class FfmpegStudioService(
    private val appContext: Context,
    private val engineManager: EngineManager
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val timeRegex = Regex("^\\d{1,2}:\\d{2}(?::\\d{2})?$")

    suspend fun probeUri(uri: Uri): FfprobeResult = withContext(Dispatchers.IO) {
        if (!engineManager.initialize()) {
            throw IllegalStateException("Engine failed to initialize")
        }
        val workFile = StorageHelper.copyUriToWorkFile(appContext, uri, "probe")
        val displayName = StorageHelper.queryDisplayName(appContext, uri) ?: workFile.name
        try {
            probeFile(workFile, displayName)
        } finally {
            workFile.delete()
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
                throw IllegalStateException(stderr.trim().takeLast(240).ifBlank { "FFprobe failed (exit $code)" })
            }

            val root = json.parseToJsonElement(stdout).jsonObject
            val fmt = root["format"] as? JsonObject
            val streams = (root["streams"] as? JsonArray).orEmpty().mapNotNull { elem ->
                val s = elem as? JsonObject ?: return@mapNotNull null
                FfprobeStreamInfo(
                    index = s["index"]?.jsonPrimitive?.intOrNull ?: 0,
                    codecType = s["codec_type"]?.jsonPrimitive?.contentOrNull ?: "unknown",
                    codecName = s["codec_name"]?.jsonPrimitive?.contentOrNull ?: "unknown",
                    width = s["width"]?.jsonPrimitive?.intOrNull,
                    height = s["height"]?.jsonPrimitive?.intOrNull,
                    bitRate = s["bit_rate"]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                    sampleRate = s["sample_rate"]?.jsonPrimitive?.contentOrNull,
                    channels = s["channels"]?.jsonPrimitive?.intOrNull
                )
            }

            FfprobeResult(
                fileName = displayName,
                formatName = fmt?.get("format_name")?.jsonPrimitive?.contentOrNull ?: "unknown",
                durationSec = fmt?.get("duration")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull(),
                sizeBytes = fmt?.get("size")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: file.length(),
                bitRate = fmt?.get("bit_rate")?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                streams = streams
            )
        }

data class StudioRunResult(
    val savedFile: SavedPublicFile,
    val originalSizeBytes: Long
)

    suspend fun runOperation(
        inputUri: Uri,
        operation: StudioOperation,
        targetSizeMb: Double = 16.0,
        startTime: String = "",
        endTime: String = "",
        onProgress: (progress: Float, status: String) -> Unit = { _, _ -> }
    ): StudioRunResult = withContext(Dispatchers.IO) {
        if (!engineManager.initialize()) {
            throw IllegalStateException("Engine failed to initialize")
        }

        onProgress(-1f, "Preparing file...")
        val inputFile = StorageHelper.copyUriToWorkFile(appContext, inputUri, "studio")
        val originalBytes = inputFile.length()
        val origName = (StorageHelper.queryDisplayName(appContext, inputUri) ?: "media")
            .substringBeforeLast('.')
        val outDir = File(appContext.cacheDir, "studio_out").apply { mkdirs() }
        var outFile: File? = null

        try {
            val probe = runCatching { probeFile(inputFile) }.getOrNull()
            val hasAudio = probe?.streams?.any { it.codecType == "audio" } ?: true
            val totalDurationSec = probe?.durationSec ?: 0.0

            var ext = ".mp4"
            var suffix = "_converted"
            val encodeArgs = mutableListOf<String>()

            when (operation) {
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
                    suffix = "_${targetMb.roundToInt()}mb"
                    val durationSec = max(1.0, totalDurationSec.takeIf { it > 0.0 } ?: 60.0)
                    val audioKbps = if (!hasAudio) 0 else if (targetMb <= 10.0) 64 else 96
                    val totalKbps = (targetMb * 8192.0 * 0.90) / durationSec
                    val videoKbps = max(120, (totalKbps - audioKbps).toInt())
                    onProgress(0.02f, "Target ${targetMb.roundToInt()} MB → ${videoKbps}kbps")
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
                    encodeArgs += listOf("-vf", "fps=12,scale=480:-1:flags=lanczos")
                }
                StudioOperation.MUTE -> {
                    ext = ".mp4"
                    suffix = "_muted"
                    encodeArgs += listOf("-c:v", "copy", "-an", "-movflags", "+faststart")
                }
                StudioOperation.SPEED_1_5X -> {
                    ext = ".mp4"
                    suffix = "_1.5x"
                    encodeArgs += listOf(
                        "-filter:v", "setpts=PTS/1.5",
                        "-c:v", "libx264", "-preset", "veryfast",
                        "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                    )
                    if (hasAudio) {
                        encodeArgs += listOf("-filter:a", "atempo=1.5", "-c:a", "aac")
                    } else {
                        encodeArgs += "-an"
                    }
                }
                StudioOperation.SPEED_2X -> {
                    ext = ".mp4"
                    suffix = "_2.0x"
                    encodeArgs += listOf(
                        "-filter:v", "setpts=PTS/2.0",
                        "-c:v", "libx264", "-preset", "veryfast",
                        "-pix_fmt", "yuv420p", "-movflags", "+faststart"
                    )
                    if (hasAudio) {
                        encodeArgs += listOf("-filter:a", "atempo=2.0", "-c:a", "aac")
                    } else {
                        encodeArgs += "-an"
                    }
                }
            }

            val finalName = "${StorageHelper.sanitizeFileName(origName)}${suffix}_${System.currentTimeMillis() % 10000}$ext"
            // Write to a pure-ASCII temp file first so Arabic/Unicode paths never fail inside native encoders
            outFile = File(outDir, "studio_tmp_${System.currentTimeMillis()}$ext")

            val args = mutableListOf("-y", "-i", inputFile.absolutePath)
            if (startTime.trim().isNotEmpty() && timeRegex.matches(startTime.trim())) {
                args += listOf("-ss", startTime.trim())
            }
            if (endTime.trim().isNotEmpty() && timeRegex.matches(endTime.trim())) {
                args += listOf("-to", endTime.trim())
            }
            args += encodeArgs
            args += outFile.absolutePath

            runFfmpeg(args, totalDurationSec) { pct, st -> onProgress(pct, st) }

            onProgress(0.98f, "Saving...")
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
        onStatus: (String) -> Unit = {}
    ): SavedPublicFile = withContext(Dispatchers.IO) {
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
        val outFile = File(outDir, finalName)

        try {
            inputUris.forEachIndexed { idx, uri ->
                onStatus("Preparing clip ${idx + 1}/${inputUris.size}...")
                copied.add(StorageHelper.copyUriToWorkFile(appContext, uri, "merge_$idx"))
            }

            val concatContent = copied.joinToString("\n") { f ->
                val escaped = f.absolutePath.replace("'", "'\\''")
                "file '$escaped'"
            }
            listFile.writeText(concatContent, Charsets.UTF_8)

            onStatus("Merging clips...")
            val losslessOk = runCatching {
                runFfmpeg(
                    listOf("-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath, "-c", "copy", "-movflags", "+faststart", outFile.absolutePath),
                    0.0
                ) { _, st -> onStatus(st) }
                true
            }.getOrDefault(false)

            if (!losslessOk || !outFile.exists() || outFile.length() == 0L) {
                onStatus("Normalizing & merging...")
                runFfmpeg(
                    listOf(
                        "-y", "-f", "concat", "-safe", "0", "-i", listFile.absolutePath,
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
                        "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k",
                        "-movflags", "+faststart", outFile.absolutePath
                    ),
                    0.0
                ) { _, st -> onStatus(st) }
            }

            StorageHelper.saveToPublicDownloads(
                context = appContext,
                sourceFile = outFile,
                desiredFileName = finalName,
                subfolder = "Studio"
            )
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
                throw IllegalStateException(tail.ifBlank { "Processing exited with code $code" })
            }
        } finally {
            if (activeProcess === proc) activeProcess = null
        }
    }
}
