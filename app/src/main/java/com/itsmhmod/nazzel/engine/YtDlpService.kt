package com.itsmhmod.nazzel.engine

import android.content.Context
import com.itsmhmod.nazzel.data.DownloadRequestConfig
import com.itsmhmod.nazzel.data.MediaFormatOption
import com.itsmhmod.nazzel.data.MediaInfo
import com.itsmhmod.nazzel.data.ParsedProgress
import com.itsmhmod.nazzel.data.PlaylistCalcResult
import com.itsmhmod.nazzel.data.PlaylistEntry
import com.itsmhmod.nazzel.data.TranscriptResult
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.ceil

class YtDlpService(
    private val appContext: Context,
    private val engineManager: EngineManager
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val metadataCache = LinkedHashMap<String, Pair<Long, MediaInfo>>(16, 0.75f, true)
    private val cacheLock = Any()

    @Volatile
    private var lastAutoHealMs: Long = 0L

    private fun shouldAutoHealError(msg: String?): Boolean {
        val lower = msg.orEmpty().lowercase()
        if (lower.isBlank()) return false
        // Do NOT waste time updating for login walls, deleted videos, network drops, or invalid URLs
        if (lower.contains("login") ||
            lower.contains("private") ||
            lower.contains("instagram:story") ||
            lower.contains("unsupported url") ||
            lower.contains("video unavailable") ||
            lower.contains("http error 404") ||
            lower.contains("timed out") ||
            lower.contains("unable to download webpage") ||
            lower.contains("name or service not known")
        ) {
            return false
        }
        return lower.contains("unable to extract") ||
            lower.contains("webpage video data") ||
            lower.contains("signature") ||
            lower.contains("nsig") ||
            lower.contains("http error 403") ||
            lower.contains("extractor")
    }

    private suspend fun trySilentAutoHeal(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastAutoHealMs < 15 * 60 * 1000L) return false
        lastAutoHealMs = now
        return runCatching {
            engineManager.updateYtDlp(useNightly = true)
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L // 10 minutes
        private val SPEED_RE = Regex("""at\s+([0-9.]+[KMGTP]?i?B/s)""")
        private val SIZE_RE = Regex("""of\s+~?\s*([0-9.]+[KMGTP]?i?B)""")
        private val ETA_RE = Regex("""ETA\s+([0-9:]+)""")

        fun extractCleanError(raw: String?): String {
            if (raw.isNullOrBlank()) return "Operation failed"
            val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
            val errorLine = lines.lastOrNull { it.startsWith("ERROR:", ignoreCase = true) }
            if (errorLine != null) return errorLine.take(260)
            val nonWarning = lines.filterNot {
                it.startsWith("WARNING:", ignoreCase = true) ||
                    it.contains("older than 90 days", ignoreCase = true) ||
                    it.contains("yt-dlp --update", ignoreCase = true)
            }
            return (nonWarning.lastOrNull() ?: lines.lastOrNull() ?: "Operation failed").take(260)
        }

        fun parseProgressLine(progress: Float, etaSec: Long, line: String): ParsedProgress {
            val isPost = line.contains("[Merger]", true) ||
                line.contains("[ExtractAudio]", true) ||
                line.contains("[EmbedSubtitle]", true) ||
                line.contains("[SponsorBlock]", true) ||
                line.contains("[Metadata]", true) ||
                line.contains("[EmbedThumbnail]", true) ||
                line.contains("[Fixup", true)

            val speed = SPEED_RE.find(line)?.groupValues?.getOrNull(1).orEmpty()
            val size = SIZE_RE.find(line)?.groupValues?.getOrNull(1).orEmpty()
            val eta = ETA_RE.find(line)?.groupValues?.getOrNull(1)
                ?: if (etaSec > 0) StorageHelper.formatDuration(etaSec.toDouble()) else ""

            return ParsedProgress(
                percent = if (progress in 0f..100f) progress else -1f,
                speedText = speed,
                totalSizeText = size,
                etaText = eta,
                isPostProcessing = isPost
            )
        }

        fun isTikTokUrl(url: String): Boolean =
            url.contains("tiktok.com", ignoreCase = true)

        fun isYouTubeUrl(url: String): Boolean =
            url.contains("youtube.com", ignoreCase = true) ||
                url.contains("youtu.be", ignoreCase = true)

        fun isYouTubeBotError(msg: String?): Boolean {
            val lower = msg.orEmpty().lowercase()
            return lower.contains("not a bot") ||
                lower.contains("sign in to confirm") ||
                lower.contains("po token") ||
                lower.contains("http error 403") ||
                lower.contains("nsig")
        }

        private val URL_RE = Regex("https?://\\S+")

        fun extractUrls(rawText: String): List<String> {
            if (rawText.isBlank()) return emptyList()
            return URL_RE.findAll(rawText)
                .map { it.value.trimEnd('.', ',', ')', ']', '"', '\'', '>', ';') }
                .filter { it.length > 10 }
                .distinct()
                .toList()
        }

        fun buildVideoFormatSelector(url: String, maxHeight: Int?, preferH264: Boolean): String {
            if (isTikTokUrl(url)) {
                return "best[format_note!*=watermark]/bestvideo+bestaudio/best"
            }
            return if (preferH264) {
                if (maxHeight != null) {
                    "bestvideo[height<=$maxHeight][vcodec^=avc1]+bestaudio[acodec^=mp4a]/" +
                        "bestvideo[height<=$maxHeight][vcodec^=avc1]+bestaudio/" +
                        "bestvideo[height<=$maxHeight]+bestaudio/best[height<=$maxHeight]/best"
                } else {
                    "bestvideo[vcodec^=avc1]+bestaudio[acodec^=mp4a]/" +
                        "bestvideo[vcodec^=avc1]+bestaudio/bestvideo+bestaudio/best"
                }
            } else {
                if (maxHeight != null) {
                    "bestvideo[height<=$maxHeight]+bestaudio/best[height<=$maxHeight]/best"
                } else {
                    "bestvideo+bestaudio/best"
                }
            }
        }
    }

    private fun prepareCookiesFile(cookiesContent: String): File? {
        if (cookiesContent.isBlank()) return null
        val file = File(appContext.cacheDir, "nazzel_cookies.txt")
        file.writeText(cookiesContent.trim(), Charsets.UTF_8)
        return file
    }

    suspend fun analyzeUrl(url: String, cookiesContent: String = "", forceRefresh: Boolean = false): MediaInfo =
        withContext(Dispatchers.IO) {
            val cleanUrl = url.trim()
            if (!forceRefresh) {
                synchronized(cacheLock) {
                    val cached = metadataCache[cleanUrl]
                    if (cached != null && (System.currentTimeMillis() - cached.first) < CACHE_TTL_MS) {
                        return@withContext cached.second
                    }
                }
            }

            if (!engineManager.initialize()) {
                throw IllegalStateException("Media service failed to initialize")
            }

            val ytdlpCacheDir = File(appContext.cacheDir, "ytdlp_cache").apply { mkdirs() }

            fun buildReq(tikTokFallback: Boolean, ytClientFallback: Boolean): YoutubeDLRequest = YoutubeDLRequest(cleanUrl).apply {
                addOption("--dump-single-json")
                addOption("--flat-playlist")
                addOption("--no-warnings")
                addOption("--skip-download")
                addOption("--no-check-certificates")
                addOption("--cache-dir", ytdlpCacheDir.absolutePath)
                addOption("--socket-timeout", "18")
                if (tikTokFallback) {
                    addOption("--extractor-args", "tiktok:api_hostname=api22-normal-c-useast2a.tiktokv.com")
                }
                if (ytClientFallback) {
                    addOption("--extractor-args", "youtube:player_client=android_vr,tv,web")
                }
                prepareCookiesFile(cookiesContent)?.let {
                    addOption("--cookies", it.absolutePath)
                }
            }

            val resp = try {
                YoutubeDL.getInstance().execute(buildReq(tikTokFallback = false, ytClientFallback = false))
            } catch (firstErr: Exception) {
                if (isYouTubeUrl(cleanUrl) && isYouTubeBotError(firstErr.message)) {
                    try {
                        YoutubeDL.getInstance().execute(buildReq(tikTokFallback = false, ytClientFallback = true))
                    } catch (secondErr: Exception) {
                        if (trySilentAutoHeal()) {
                            try {
                                YoutubeDL.getInstance().execute(buildReq(tikTokFallback = false, ytClientFallback = true))
                            } catch (thirdErr: Exception) {
                                throw IllegalStateException(extractCleanError(thirdErr.message ?: secondErr.message))
                            }
                        } else {
                            throw IllegalStateException(extractCleanError(secondErr.message ?: firstErr.message))
                        }
                    }
                } else if (isTikTokUrl(cleanUrl)) {
                    try {
                        YoutubeDL.getInstance().execute(buildReq(tikTokFallback = true, ytClientFallback = false))
                    } catch (secondErr: Exception) {
                        if (shouldAutoHealError(secondErr.message) && trySilentAutoHeal()) {
                            try {
                                YoutubeDL.getInstance().execute(buildReq(tikTokFallback = false, ytClientFallback = false))
                            } catch (thirdErr: Exception) {
                                throw IllegalStateException(extractCleanError(thirdErr.message ?: secondErr.message))
                            }
                        } else {
                            throw IllegalStateException(extractCleanError(secondErr.message ?: firstErr.message))
                        }
                    }
                } else if (shouldAutoHealError(firstErr.message) && trySilentAutoHeal()) {
                    try {
                        YoutubeDL.getInstance().execute(buildReq(tikTokFallback = false, ytClientFallback = false))
                    } catch (retryErr: Exception) {
                        throw IllegalStateException(extractCleanError(retryErr.message ?: firstErr.message))
                    }
                } else {
                    throw IllegalStateException(extractCleanError(firstErr.message))
                }
            }

            val rawOut = resp.out?.trim().orEmpty()
            val jsonLine = rawOut.lineSequence()
                .map { it.trim() }
                .lastOrNull { it.startsWith("{") && it.endsWith("}") }
                ?: throw IllegalStateException(extractCleanError(resp.err))

            val root = json.parseToJsonElement(jsonLine).jsonObject
            val info = parseMediaInfo(cleanUrl, root)
            synchronized(cacheLock) {
                metadataCache[cleanUrl] = System.currentTimeMillis() to info
                if (metadataCache.size > 24) {
                    metadataCache.keys.firstOrNull()?.let { metadataCache.remove(it) }
                }
            }
            info
        }

    private fun parseMediaInfo(sourceUrl: String, root: JsonObject): MediaInfo {
        val type = root["_type"]?.jsonPrimitive?.contentOrNull
        val entriesJson = root["entries"] as? JsonArray
        val isPlaylist = type == "playlist" || (entriesJson != null && entriesJson.isNotEmpty())

        val title = root["title"]?.jsonPrimitive?.contentOrNull ?: "Untitled Media"
        val id = root["id"]?.jsonPrimitive?.contentOrNull ?: System.currentTimeMillis().toString()
        val uploader = root["uploader"]?.jsonPrimitive?.contentOrNull
            ?: root["channel"]?.jsonPrimitive?.contentOrNull
            ?: root["extractor_key"]?.jsonPrimitive?.contentOrNull
            ?: ""
        val extractor = root["extractor_key"]?.jsonPrimitive?.contentOrNull
            ?: root["extractor"]?.jsonPrimitive?.contentOrNull
            ?: "Web"
        val duration = root["duration"]?.jsonPrimitive?.doubleOrNull
        val thumbnail = extractBestThumbnail(root)

        if (isPlaylist && entriesJson != null) {
            val entries = entriesJson.mapIndexedNotNull { idx, elem ->
                val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
                val entryId = obj["id"]?.jsonPrimitive?.contentOrNull ?: "${idx + 1}"
                val entryTitle = obj["title"]?.jsonPrimitive?.contentOrNull ?: "Video ${idx + 1}"
                val rawEntryUrl = obj["url"]?.jsonPrimitive?.contentOrNull
                    ?: obj["webpage_url"]?.jsonPrimitive?.contentOrNull
                val entryUrl = when {
                    rawEntryUrl.isNullOrBlank() -> sourceUrl
                    rawEntryUrl.startsWith("http://") || rawEntryUrl.startsWith("https://") -> rawEntryUrl
                    extractor.contains("youtube", ignoreCase = true) -> "https://www.youtube.com/watch?v=$rawEntryUrl"
                    else -> rawEntryUrl
                }
                val entryDuration = obj["duration"]?.jsonPrimitive?.doubleOrNull
                val entryThumb = extractBestThumbnail(obj)
                PlaylistEntry(
                    index = idx + 1,
                    id = entryId,
                    title = entryTitle,
                    url = entryUrl,
                    durationSec = entryDuration,
                    thumbnail = entryThumb,
                    selected = true
                )
            }
            val totalDur = entries.mapNotNull { it.durationSec }.sum().takeIf { it > 0.0 }
            val playlistThumb = thumbnail ?: entries.firstOrNull { !it.thumbnail.isNullOrBlank() }?.thumbnail
            return MediaInfo(
                url = sourceUrl,
                id = id,
                title = title,
                uploader = uploader,
                durationSec = totalDur ?: duration,
                thumbnail = playlistThumb,
                extractor = extractor,
                isPlaylist = true,
                formats = emptyList(),
                playlistEntries = entries
            )
        }

        val rawFormats = (root["formats"] as? JsonArray).orEmpty()
        val bestAudioSize = rawFormats.mapNotNull { it as? JsonObject }
            .filter {
                val vc = it["vcodec"]?.jsonPrimitive?.contentOrNull
                val ac = it["acodec"]?.jsonPrimitive?.contentOrNull
                (vc == null || vc == "none") && ac != null && ac != "none"
            }
            .maxOfOrNull {
                it["filesize"]?.jsonPrimitive?.longOrNull
                    ?: it["filesize_approx"]?.jsonPrimitive?.longOrNull
                    ?: 0L
            } ?: 0L

        val videoByHeight = LinkedHashMap<Int, MediaFormatOption>()
        val audioOptions = mutableListOf<MediaFormatOption>()

        for (elem in rawFormats) {
            val f = elem as? JsonObject ?: continue
            val fid = f["format_id"]?.jsonPrimitive?.contentOrNull ?: continue
            val ext = f["ext"]?.jsonPrimitive?.contentOrNull ?: "mp4"
            val vcodec = f["vcodec"]?.jsonPrimitive?.contentOrNull
            val acodec = f["acodec"]?.jsonPrimitive?.contentOrNull
            val height = f["height"]?.jsonPrimitive?.intOrNull
            val fps = f["fps"]?.jsonPrimitive?.doubleOrNull?.toInt()
            val rawSize = f["filesize"]?.jsonPrimitive?.longOrNull
                ?: f["filesize_approx"]?.jsonPrimitive?.longOrNull

            val hasVideo = vcodec != null && vcodec != "none" && height != null && height >= 144
            val hasAudio = acodec != null && acodec != "none"

            if (hasVideo) {
                val h = height!!
                val estimatedTotal = when {
                    rawSize == null -> null
                    hasAudio -> rawSize
                    bestAudioSize > 0 -> rawSize + bestAudioSize
                    else -> rawSize
                }
                val fpsLabel = if (fps != null && fps >= 48) " ${fps}fps" else ""
                val option = MediaFormatOption(
                    formatId = fid,
                    label = "${h}p$fpsLabel · ${ext.uppercase()}",
                    ext = ext,
                    height = h,
                    fps = fps,
                    filesizeBytes = estimatedTotal,
                    vcodec = vcodec,
                    acodec = acodec,
                    isAudioOnly = false
                )
                val existing = videoByHeight[h]
                val isAvc = vcodec?.startsWith("avc1", ignoreCase = true) == true
                val existingAvc = existing?.vcodec?.startsWith("avc1", ignoreCase = true) == true
                val preferNew = existing == null ||
                    (isAvc && !existingAvc) ||
                    (isAvc == existingAvc && ext == "mp4" && existing.ext != "mp4") ||
                    (isAvc == existingAvc && (fps ?: 0) > (existing.fps ?: 0))
                if (preferNew) {
                    videoByHeight[h] = option
                }
            } else if (hasAudio) {
                val abr = f["abr"]?.jsonPrimitive?.doubleOrNull?.toInt()
                val abrLabel = if (abr != null && abr > 0) "${abr}kbps" else "Audio"
                audioOptions.add(
                    MediaFormatOption(
                        formatId = fid,
                        label = "$abrLabel · ${ext.uppercase()}",
                        ext = ext,
                        height = null,
                        fps = null,
                        filesizeBytes = rawSize,
                        vcodec = null,
                        acodec = acodec,
                        isAudioOnly = true
                    )
                )
            }
        }

        val sortedVideo = videoByHeight.values.sortedByDescending { it.height ?: 0 }
        val topAudio = audioOptions
            .distinctBy { it.ext }
            .sortedByDescending { it.filesizeBytes ?: 0L }
            .take(3)

        val subs = LinkedHashSet<String>()
        (root["subtitles"] as? JsonObject)?.keys?.let { subs.addAll(it) }
        (root["automatic_captions"] as? JsonObject)?.keys?.let { subs.addAll(it.take(8)) }

        return MediaInfo(
            url = sourceUrl,
            id = id,
            title = title,
            uploader = uploader,
            durationSec = duration,
            thumbnail = thumbnail,
            extractor = extractor,
            isPlaylist = false,
            formats = sortedVideo + topAudio,
            playlistEntries = emptyList(),
            subtitleLanguages = subs.toList()
        )
    }

    private fun extractBestThumbnail(obj: JsonObject): String? {
        val thumbs = obj["thumbnails"] as? JsonArray
        if (thumbs != null && thumbs.isNotEmpty()) {
            val best = thumbs.mapNotNull { it as? JsonObject }
                .maxByOrNull { t ->
                    val w = t["width"]?.jsonPrimitive?.intOrNull ?: 0
                    val h = t["height"]?.jsonPrimitive?.intOrNull ?: 0
                    val pref = t["preference"]?.jsonPrimitive?.intOrNull ?: 0
                    (w.toLong() * h.toLong()) + pref * 10_000L
                }
            val url = best?.get("url")?.jsonPrimitive?.contentOrNull
            if (!url.isNullOrBlank()) return url
        }
        return obj["thumbnail"]?.jsonPrimitive?.contentOrNull
    }

    suspend fun download(
        config: DownloadRequestConfig,
        processId: String,
        cookiesContent: String = "",
        onProgress: (ParsedProgress, String) -> Unit
    ): List<SavedPublicFile> = withContext(Dispatchers.IO) {
        if (!engineManager.initialize()) {
            throw IllegalStateException("Media service failed to initialize")
        }

        val availBytes = StorageHelper.getAvailableStorageBytes(appContext)
        if (!StorageHelper.hasEnoughSpaceForDownload(availBytes)) {
            throw IllegalStateException(
                "ERROR: Insufficient storage space (available ${StorageHelper.formatBytes(availBytes)})"
            )
        }

        val workDir = File(appContext.cacheDir, "dl_$processId").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        try {
            val prefix = config.filenamePrefix?.let { StorageHelper.sanitizeFileName(it) }
                ?.takeIf { it.isNotBlank() }
                ?.let { "$it - " } ?: ""

            val ytdlpCacheDir = File(appContext.cacheDir, "ytdlp_cache").apply { mkdirs() }

            fun buildDownloadReq(
                tikTokFallback: Boolean,
                ytClientFallback: Boolean,
                forceBestFormat: Boolean
            ): YoutubeDLRequest =
                YoutubeDLRequest(config.url.trim()).apply {
                    addOption("--no-playlist")
                    addOption("--no-mtime")
                    addOption("--no-warnings")
                    addOption("--newline")
                    addOption("--continue")
                    addOption("--concurrent-fragments", "4")
                    addOption("--retries", "3")
                    addOption("--fragment-retries", "3")
                    addOption("--no-check-certificates")
                    addOption("--cache-dir", ytdlpCacheDir.absolutePath)
                    // Always download to a short pure-ASCII filename inside writable workDir
                    // so Arabic diacritics / long captions / emojis NEVER trigger Errno 2 or Errno 36!
                    addOption("-P", workDir.absolutePath)
                    addOption("-o", "nazzel_%(autonumber)s.%(ext)s")
                    addOption("--write-info-json")

                    if (tikTokFallback) {
                        addOption("--extractor-args", "tiktok:api_hostname=api22-normal-c-useast2a.tiktokv.com")
                    }
                    if (ytClientFallback) {
                        addOption("--extractor-args", "youtube:player_client=android_vr,tv,web")
                    }

                    val specific = config.specificFormatId
                    if (forceBestFormat) {
                        if (config.qualityPreset.isAudio || config.specificFormatIsAudioOnly) {
                            addOption("-x")
                            addOption("--audio-format", config.qualityPreset.audioExt ?: "mp3")
                            addOption("--audio-quality", "0")
                        } else {
                            addOption("-f", "bestvideo+bestaudio/best")
                            addOption("--merge-output-format", "mp4")
                        }
                    } else if (!specific.isNullOrBlank()) {
                        if (config.specificFormatIsAudioOnly) {
                            addOption("-f", specific)
                            addOption("--add-metadata")
                        } else {
                            val audioMerge = if (config.preferH264Compat) {
                                "$specific+bestaudio[acodec^=mp4a]/$specific+bestaudio/$specific/best"
                            } else {
                                "$specific+bestaudio/$specific/best"
                            }
                            addOption("-f", audioMerge)
                            addOption("--merge-output-format", "mp4")
                        }
                    } else if (config.qualityPreset.isAudio) {
                        val audioExt = config.qualityPreset.audioExt ?: "mp3"
                        addOption("-x")
                        addOption("--audio-format", audioExt)
                        addOption("--audio-quality", "0")
                        addOption("--add-metadata")
                        if (audioExt == "mp3" || audioExt == "m4a" || audioExt == "flac") {
                            addOption("--embed-thumbnail")
                            addOption("--convert-thumbnails", "jpg")
                            addOption("--ppa", "ThumbnailsConvertor+ffmpeg_o:-c:v mjpeg -vf crop='min(iw,ih)':'min(iw,ih)'")
                        }
                    } else {
                        val selector = buildVideoFormatSelector(
                            url = config.url,
                            maxHeight = config.qualityPreset.maxHeight,
                            preferH264 = config.preferH264Compat
                        )
                        addOption("-f", selector)
                        addOption("--merge-output-format", "mp4")
                    }

                    // Online Clip Trim (--download-sections "*start-end")
                    val clipStart = config.clipStart?.trim().orEmpty()
                    val clipEnd = config.clipEnd?.trim().orEmpty()
                    val timeRe = Regex("^\\d{1,2}:\\d{2}(?::\\d{2})?$")
                    if ((clipStart.isNotEmpty() && timeRe.matches(clipStart)) || (clipEnd.isNotEmpty() && timeRe.matches(clipEnd))) {
                        val s = if (clipStart.isNotEmpty() && timeRe.matches(clipStart)) clipStart else "0:00"
                        val e = if (clipEnd.isNotEmpty() && timeRe.matches(clipEnd)) clipEnd else "inf"
                        addOption("--download-sections", "*$s-$e")
                        addOption("--force-keyframes-at-cuts")
                    }

                    if (config.sponsorBlock) {
                        addOption("--sponsorblock-remove", "sponsor,selfpromo,interaction")
                    }
                    if (config.embedSubtitles && !config.qualityPreset.isAudio && !config.specificFormatIsAudioOnly) {
                        addOption("--write-subs")
                        addOption("--write-auto-subs")
                        addOption("--sub-langs", config.subtitleLangs)
                        addOption("--embed-subs")
                    }
                    if (config.splitChapters) {
                        addOption("--split-chapters")
                    }
                    prepareCookiesFile(cookiesContent)?.let {
                        addOption("--cookies", it.absolutePath)
                    }
                }

            fun runAttempt(tikTokFallback: Boolean, ytClientFallback: Boolean, forceBestFormat: Boolean) {
                workDir.listFiles()?.forEach { it.deleteRecursively() }
                YoutubeDL.getInstance().execute(
                    buildDownloadReq(tikTokFallback, ytClientFallback, forceBestFormat),
                    processId
                ) { progress, etaInSeconds, line ->
                    onProgress(parseProgressLine(progress, etaInSeconds, line), line)
                }
            }

            try {
                runAttempt(tikTokFallback = false, ytClientFallback = false, forceBestFormat = false)
            } catch (firstErr: Exception) {
                val msg = firstErr.message.orEmpty()
                val lower = msg.lowercase()
                when {
                    lower.contains("canceled") || lower.contains("cancelled") || lower.contains("destroyed") -> throw firstErr
                    lower.contains("requested format is not available") || lower.contains("no such format") -> {
                        runAttempt(tikTokFallback = false, ytClientFallback = false, forceBestFormat = true)
                    }
                    isYouTubeUrl(config.url) && isYouTubeBotError(msg) -> {
                        try {
                            runAttempt(tikTokFallback = false, ytClientFallback = true, forceBestFormat = false)
                        } catch (secondErr: Exception) {
                            if (trySilentAutoHeal()) {
                                runAttempt(tikTokFallback = false, ytClientFallback = true, forceBestFormat = false)
                            } else {
                                throw secondErr
                            }
                        }
                    }
                    isTikTokUrl(config.url) -> {
                        try {
                            runAttempt(tikTokFallback = true, ytClientFallback = false, forceBestFormat = false)
                        } catch (secondErr: Exception) {
                            if (shouldAutoHealError(secondErr.message) && trySilentAutoHeal()) {
                                runAttempt(tikTokFallback = false, ytClientFallback = false, forceBestFormat = false)
                            } else {
                                throw secondErr
                            }
                        }
                    }
                    shouldAutoHealError(msg) && trySilentAutoHeal() -> {
                        runAttempt(tikTokFallback = false, ytClientFallback = false, forceBestFormat = false)
                    }
                    else -> throw firstErr
                }
            }

            val outputFiles = workDir.walkTopDown()
                .filter {
                    it.isFile &&
                        !it.name.endsWith(".part") &&
                        !it.name.endsWith(".ytdl") &&
                        !it.name.endsWith(".temp") &&
                        !it.name.endsWith(".tmp") &&
                        !it.name.endsWith(".json") &&
                        !it.name.endsWith(".txt") &&
                        !it.name.endsWith(".webp") &&
                        !it.name.endsWith(".jpg") &&
                        !it.name.endsWith(".vtt") &&
                        !it.name.endsWith(".srt")
                }
                .sortedByDescending { it.length() }
                .toList()

            if (outputFiles.isEmpty()) {
                throw IllegalStateException("Download finished without producing an output file")
            }

            // Resolve clean final Arabic/English display filename in Kotlin (immune to OS/Python path bugs)
            val extractedRealTitle = runCatching {
                val infoJsonFile = workDir.listFiles()?.firstOrNull { it.name.endsWith(".info.json") }
                infoJsonFile?.readText(Charsets.UTF_8)?.let { txt ->
                    json.parseToJsonElement(txt).jsonObject["title"]?.jsonPrimitive?.contentOrNull?.trim()
                }
            }.getOrNull()?.takeIf { it.isNotBlank() && it != "NA" }

            val fallbackTitle = config.title.trim().takeIf {
                it.isNotBlank() && !it.startsWith("http", ignoreCase = true)
            }
            val rawBaseTitle = config.customFileName?.trim()?.takeIf { it.isNotBlank() }
                ?: extractedRealTitle
                ?: fallbackTitle
                ?: "nazzel_media"
            val cleanBaseTitle = StorageHelper.sanitizeFileName(rawBaseTitle, "nazzel_media")

            outputFiles.mapIndexed { idx, file ->
                val ext = file.extension.ifBlank { if (config.qualityPreset.isAudio) (config.qualityPreset.audioExt ?: "mp3") else "mp4" }
                val suffix = if (outputFiles.size > 1) "_${idx + 1}" else ""
                val desiredName = "$prefix$cleanBaseTitle$suffix.$ext"
                StorageHelper.saveToPublicDownloads(
                    context = appContext,
                    sourceFile = file,
                    desiredFileName = desiredName,
                    subfolder = config.subfolderName
                )
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    fun cancel(processId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }
    }

    suspend fun calculatePlaylist(
        url: String,
        fromIndex: Int?,
        toIndex: Int?,
        dailyMinutes: Int?,
        cookiesContent: String = ""
    ): PlaylistCalcResult = withContext(Dispatchers.IO) {
        val info = analyzeUrl(url, cookiesContent)
        val entries = if (info.isPlaylist) info.playlistEntries else listOf(
            PlaylistEntry(1, info.id, info.title, info.url, info.durationSec, info.thumbnail, true)
        )
        var start = (fromIndex ?: 1).coerceAtLeast(1)
        var end = (toIndex ?: entries.size).coerceAtMost(entries.size)
        if (start > end) {
            val tmp = start
            start = end
            end = tmp
        }
        val slice = entries.filter { it.index in start..end }
        val validDurations = slice.mapNotNull { it.durationSec?.takeIf { d -> d > 0.0 } }
        val skipped = (slice.size - validDurations.size).coerceAtLeast(0)
        val totalSec = validDurations.sum()
        val finishDays = if (dailyMinutes != null && dailyMinutes > 0 && totalSec > 0) {
            ceil((totalSec / 60.0) / dailyMinutes.toDouble()).toInt().coerceAtLeast(1)
        } else null

        PlaylistCalcResult(
            title = info.title,
            count = slice.size,
            skippedCount = skipped,
            totalSeconds = totalSec,
            at1x = StorageHelper.formatDuration(totalSec),
            at125x = StorageHelper.formatDuration(totalSec / 1.25),
            at15x = StorageHelper.formatDuration(totalSec / 1.5),
            at175x = StorageHelper.formatDuration(totalSec / 1.75),
            at2x = StorageHelper.formatDuration(totalSec / 2.0),
            finishDays = finishDays
        )
    }

    suspend fun extractTranscript(
        url: String,
        langPreference: String = "ar,en",
        cookiesContent: String = "",
        processId: String = "studio_transcript"
    ): TranscriptResult = withContext(Dispatchers.IO) {
        if (!engineManager.initialize()) {
            throw IllegalStateException("Media engine failed to initialize")
        }
        val cleanUrl = url.trim()
        val workDir = File(appContext.cacheDir, "sub_${System.currentTimeMillis()}").apply { mkdirs() }
        val ytdlpCacheDir = File(appContext.cacheDir, "ytdlp_cache").apply { mkdirs() }

        // Respect exact user language choice!
        val requestedLangs = when (langPreference.trim().lowercase()) {
            "ar" -> "ar,ar-orig"
            "en" -> "en,en-orig"
            else -> "ar,ar-orig,en,en-orig"
        }

        fun buildReq(ytFallback: Boolean): YoutubeDLRequest = YoutubeDLRequest(cleanUrl).apply {
            addOption("--no-playlist")
            addOption("--skip-download")
            addOption("--no-warnings")
            addOption("--no-check-certificates")
            addOption("--cache-dir", ytdlpCacheDir.absolutePath)
            addOption("-P", workDir.absolutePath)
            addOption("-P", "temp:${workDir.absolutePath}")
            addOption("--write-info-json")
            addOption("--write-subs")
            addOption("--write-auto-subs")
            addOption("--sub-langs", requestedLangs)
            addOption("--convert-subs", "srt")
            addOption("-o", "sub.%(ext)s")
            if (ytFallback) {
                addOption("--extractor-args", "youtube:player_client=android_vr,tv,web")
            }
            prepareCookiesFile(cookiesContent)?.let {
                addOption("--cookies", it.absolutePath)
            }
        }

        try {
            try {
                YoutubeDL.getInstance().execute(buildReq(ytFallback = false), processId)
            } catch (firstErr: Exception) {
                val msg = firstErr.message.orEmpty().lowercase()
                if (msg.contains("canceled") || msg.contains("cancelled") || msg.contains("destroyed")) {
                    throw firstErr
                }
                if (isYouTubeUrl(cleanUrl)) {
                    YoutubeDL.getInstance().execute(buildReq(ytFallback = true), processId)
                } else {
                    throw firstErr
                }
            }

            val subFiles = workDir.listFiles()
                ?.filter { it.isFile && (it.extension.equals("srt", true) || it.extension.equals("vtt", true)) }
                .orEmpty()

            if (subFiles.isEmpty()) {
                throw IllegalStateException("No subtitles or auto-captions found for this video")
            }

            // Pick the file matching the user's preferred language first
            val preferredPrefix = when (langPreference.trim().lowercase()) {
                "ar" -> listOf(".ar.", ".ar-orig.")
                "en" -> listOf(".en.", ".en-orig.")
                else -> listOf(".ar.", ".ar-orig.", ".en.", ".en-orig.")
            }
            val subFile = preferredPrefix.firstNotNullOfOrNull { marker ->
                subFiles.firstOrNull { it.name.contains(marker, ignoreCase = true) }
            } ?: subFiles.first()

            val extractedTitle = runCatching {
                val infoJson = workDir.listFiles()?.firstOrNull { it.name.endsWith(".info.json") }
                infoJson?.readText(Charsets.UTF_8)?.let { txt ->
                    json.parseToJsonElement(txt).jsonObject["title"]?.jsonPrimitive?.contentOrNull?.trim()
                }
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Transcript"

            val raw = subFile.readText(Charsets.UTF_8)
            val clean = cleanSubtitlesToProse(raw)
            val detectedLang = subFile.nameWithoutExtension.substringAfterLast('.', langPreference)

            TranscriptResult(
                title = extractedTitle,
                language = detectedLang,
                cleanText = clean,
                rawSrt = raw
            )
        } finally {
            workDir.deleteRecursively()
        }
    }

    /**
     * Upgrades YouTube cover URLs to crisp maxresdefault.jpg / sddefault.jpg when available instead of WebP.
     */
    suspend fun upgradeCoverUrlIfYouTube(rawCoverUrl: String, videoId: String, sourceUrl: String): String =
        withContext(Dispatchers.IO) {
            if (isYouTubeUrl(sourceUrl) && videoId.length in 8..16) {
                val candidates = listOf(
                    "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg",
                    "https://i.ytimg.com/vi/$videoId/sddefault.jpg",
                    "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                )
                for (cand in candidates) {
                    val ok = runCatching {
                        val conn = (URL(cand).openConnection() as HttpURLConnection).apply {
                            requestMethod = "HEAD"
                            connectTimeout = 5_000
                            readTimeout = 5_000
                        }
                        val code = conn.responseCode
                        val len = conn.contentLengthLong
                        conn.disconnect()
                        code == 200 && (len <= 0L || len > 5_000L)
                    }.getOrDefault(false)
                    if (ok) return@withContext cand
                }
            }
            rawCoverUrl
        }

    suspend fun downloadCoverImage(imageUrl: String, title: String): SavedPublicFile =
        withContext(Dispatchers.IO) {
            val ext = when {
                imageUrl.contains(".png", ignoreCase = true) -> "png"
                imageUrl.contains(".webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            val tmp = File(appContext.cacheDir, "cover_${System.currentTimeMillis()}.$ext")
            try {
                val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "Nazzel-Mobile/4.3")
                }
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
                val fileName = "${StorageHelper.sanitizeFileName(title, "cover")}_cover.$ext"
                StorageHelper.saveToPublicDownloads(
                    context = appContext,
                    sourceFile = tmp,
                    desiredFileName = fileName,
                    subfolder = "Covers"
                )
            } finally {
                tmp.delete()
            }
        }

    private fun cleanSubtitlesToProse(raw: String): String {
        val seen = LinkedHashSet<String>()
        val tsRegex = Regex("^\\d{1,2}:\\d{2}:\\d{2}[,.]\\d{3}\\s*-->.*$")
        val numRegex = Regex("^\\d+$")
        val tagRegex = Regex("<[^>]+>")

        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trim()
                .replace(tagRegex, "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .trim()
            if (line.isBlank()) continue
            if (line.startsWith("WEBVTT") || line.startsWith("Kind:") || line.startsWith("Language:")) continue
            if (numRegex.matches(line) || tsRegex.matches(line)) continue
            seen.add(line)
        }
        return seen.joinToString(" ")
    }
}
