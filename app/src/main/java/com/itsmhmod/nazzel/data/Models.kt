package com.itsmhmod.nazzel.data

import kotlinx.serialization.Serializable

@Serializable
enum class AppTheme {
    OBSIDIAN,
    MIDNIGHT,
    SNOW,
    DYNAMIC
}

@Serializable
enum class AppLanguage {
    ARABIC,
    ENGLISH
}

@Serializable
enum class QualityPreset(
    val labelEn: String,
    val labelAr: String,
    val shortTag: String,
    val maxHeight: Int?,
    val isAudio: Boolean = false,
    val audioExt: String? = null
) {
    BEST("Best Available", "أعلى جودة", "MAX", null),
    Q2160("4K Ultra HD", "4K فائق", "4K", 2160),
    Q1440("2K QHD", "2K عالي", "2K", 1440),
    Q1080("1080p Full HD", "1080p FHD", "1080p", 1080),
    Q720("720p HD", "720p HD", "720p", 720),
    Q480("480p Saver", "480p موفر", "480p", 480),
    AUDIO_MP3("MP3 Audio", "صوت MP3", "MP3", null, true, "mp3"),
    AUDIO_M4A("M4A Audio", "صوت M4A", "M4A", null, true, "m4a"),
    AUDIO_FLAC("FLAC Lossless", "FLAC نقي", "FLAC", null, true, "flac"),
    AUDIO_OPUS("Opus Audio", "صوت Opus", "OPUS", null, true, "opus"),
    AUDIO_WAV("WAV Lossless", "WAV خام", "WAV", null, true, "wav")
}

data class MediaFormatOption(
    val formatId: String,
    val label: String,
    val ext: String,
    val height: Int?,
    val fps: Int?,
    val filesizeBytes: Long?,
    val vcodec: String?,
    val acodec: String?,
    val isAudioOnly: Boolean
)

data class PlaylistEntry(
    val index: Int,
    val id: String,
    val title: String,
    val url: String,
    val durationSec: Double?,
    val thumbnail: String?,
    val selected: Boolean = true
)

data class MediaInfo(
    val url: String,
    val id: String,
    val title: String,
    val uploader: String,
    val durationSec: Double?,
    val thumbnail: String?,
    val extractor: String,
    val isPlaylist: Boolean,
    val formats: List<MediaFormatOption>,
    val playlistEntries: List<PlaylistEntry>,
    val subtitleLanguages: List<String> = emptyList()
)

data class DownloadRequestConfig(
    val url: String,
    val title: String,
    val thumbnail: String?,
    val qualityPreset: QualityPreset = QualityPreset.Q1080,
    val specificFormatId: String? = null,
    val specificFormatIsAudioOnly: Boolean = false,
    val preferH264Compat: Boolean = true,
    val customFileName: String? = null,
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val subtitleLangs: String = "ar,en",
    val splitChapters: Boolean = false,
    val clipStart: String? = null,
    val clipEnd: String? = null,
    val subfolderName: String? = null,
    val filenamePrefix: String? = null
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    POST_PROCESSING,
    COMPLETED,
    FAILED,
    CANCELED
}

data class ParsedProgress(
    val percent: Float = -1f,
    val speedText: String = "",
    val totalSizeText: String = "",
    val etaText: String = "",
    val isPostProcessing: Boolean = false
)

data class DownloadTask(
    val id: String,
    val config: DownloadRequestConfig,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val speedText: String = "",
    val totalSizeText: String = "",
    val etaText: String = "",
    val statusLine: String = "",
    val publicDisplayPath: String? = null,
    val publicUriString: String? = null,
    val fileSizeBytes: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class HistoryItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val thumbnail: String? = null,
    val formatLabel: String,
    val fileSizeBytes: Long,
    val displayPath: String,
    val uriString: String? = null,
    val mimeType: String = "video/mp4",
    val isStudioOutput: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val theme: AppTheme = AppTheme.OBSIDIAN,
    val language: AppLanguage = AppLanguage.ARABIC,
    val defaultQuality: QualityPreset = QualityPreset.Q1080,
    val preferH264Compat: Boolean = true,
    val maxConcurrentDownloads: Int = 2,
    val hasSeenQuickShareTip: Boolean = false,
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val dataSaverOnCellular: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val numberedPlaylistFolders: Boolean = true,
    val useNightlyChannel: Boolean = true,
    val lastYtDlpAutoUpdateMs: Long = 0L,
    val cookiesContent: String = ""
)

@Serializable
data class NazzelBackup(
    val version: Int = 1,
    val settings: AppSettings = AppSettings(),
    val history: List<HistoryItem> = emptyList()
)

enum class StudioOperation(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val requiresVideo: Boolean = true
) {
    TARGET_SIZE(
        "target-size",
        "Exact Target MB",
        "ضغط لحجم معين (MB)",
        "Discord 8MB, WhatsApp 16MB, Email 25MB or custom",
        "اختر حجمًا محددًا لواتساب أو ديسكورد أو أي حجم تريده",
        requiresVideo = true
    ),
    TRIM_ONLY(
        "trim-only",
        "Quick Cut (No Re-encode)",
        "قص سريع (نفس الجودة)",
        "Cut a segment in seconds without losing quality",
        "اقطع جزءًا من الفيديو أو الصوت في ثوانٍ بدون إعادة ضغط",
        requiresVideo = false
    ),
    TO_MP3(
        "to-mp3",
        "Extract MP3",
        "استخراج صوت MP3",
        "High-quality VBR MP3 audio",
        "تحويل الفيديو لملف صوتي MP3 بجودة عالية",
        requiresVideo = false
    ),
    COMPRESS(
        "compress",
        "Smart Compress",
        "ضغط تلقائي للفيديو",
        "Balanced 720p H.264 shrink for sharing",
        "تقليل حجم الفيديو بشكل ملحوظ مع الحفاظ على الوضوح",
        requiresVideo = true
    ),
    TO_MP4(
        "to-mp4",
        "WhatsApp MP4",
        "تحويل لواتساب (MP4)",
        "Universal H.264 + AAC (WhatsApp/Gallery ready)",
        "تحويل الفيديو لصيغة تعمل على واتساب وكل الأجهزة بدون شاشة سوداء",
        requiresVideo = true
    ),
    TO_GIF(
        "to-gif",
        "Create GIF",
        "تحويل إلى GIF",
        "Smooth 12fps 480px animated clip (auto-caps long clips at 15s)",
        "تحويل مقطع قصير لصورة متحركة GIF (أول 15 ثانية تلقائيًا لو بدون قص)",
        requiresVideo = true
    ),
    MUTE(
        "mute",
        "Remove Audio",
        "إزالة الصوت",
        "Instant lossless video copy without audio",
        "حذف الصوت من الفيديو فورًا بدون تقليل الجودة",
        requiresVideo = true
    ),
    SPEED_1_5X(
        "speed-1.5x",
        "Speed 1.5x",
        "تسريع 1.5x",
        "Accelerate video or audio to 1.5x",
        "تسريع الفيديو أو الصوت مرة ونصف",
        requiresVideo = false
    ),
    SPEED_2X(
        "speed-2x",
        "Speed 2.0x",
        "تسريع 2x",
        "Double video or audio speed",
        "مضاعفة سرعة الفيديو أو الصوت",
        requiresVideo = false
    )
}

data class QuickMediaMeta(
    val displayName: String,
    val sizeBytes: Long,
    val durationSec: Double?,
    val width: Int? = null,
    val height: Int? = null,
    val hasVideo: Boolean = true,
    val hasAudio: Boolean = true
)

data class FfprobeStreamInfo(
    val index: Int,
    val codecType: String,
    val codecName: String,
    val width: Int?,
    val height: Int?,
    val fps: Int? = null,
    val bitRate: Long?,
    val sampleRate: String?,
    val channels: Int?
)

data class FfprobeResult(
    val fileName: String,
    val formatName: String,
    val durationSec: Double?,
    val sizeBytes: Long?,
    val bitRate: Long?,
    val streams: List<FfprobeStreamInfo>,
    val isWhatsAppCompatible: Boolean = true,
    val hasVideoStream: Boolean = true
)

data class PlaylistCalcResult(
    val title: String,
    val count: Int,
    val skippedCount: Int = 0,
    val totalSeconds: Double,
    val at1x: String,
    val at125x: String,
    val at15x: String,
    val at175x: String,
    val at2x: String,
    val finishDays: Int?
)

data class TranscriptResult(
    val title: String,
    val language: String,
    val cleanText: String,
    val rawSrt: String
)

data class EngineState(
    val initialized: Boolean = false,
    val initializing: Boolean = true,
    val ytDlpVersion: String = "—",
    val ffmpegAvailable: Boolean = false,
    val ffprobeAvailable: Boolean = false,
    val aria2cAvailable: Boolean = false,
    val updatingYtDlp: Boolean = false,
    val statusMessage: String? = null,
    val error: String? = null
)
