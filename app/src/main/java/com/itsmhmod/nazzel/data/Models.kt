package com.itsmhmod.nazzel.data

import kotlinx.serialization.Serializable

@Serializable
enum class AppTheme {
    OBSIDIAN,
    MIDNIGHT,
    SNOW
}

@Serializable
enum class AppLanguage {
    ARABIC,
    ENGLISH
}

@Serializable
enum class QualityPreset(val labelEn: String, val labelAr: String, val maxHeight: Int?, val isAudio: Boolean = false, val audioExt: String? = null) {
    BEST("Best Available (4K/2K)", "أعلى جودة متاحة (4K/2K)", null),
    Q2160("4K (2160p)", "4K (2160p)", 2160),
    Q1440("2K (1440p)", "2K (1440p)", 1440),
    Q1080("Full HD (1080p)", "Full HD (1080p)", 1080),
    Q720("HD (720p)", "HD (720p)", 720),
    Q480("SD (480p)", "SD (480p)", 480),
    AUDIO_MP3("Audio MP3", "صوت MP3", null, true, "mp3"),
    AUDIO_M4A("Audio M4A", "صوت M4A", null, true, "m4a"),
    AUDIO_FLAC("Lossless FLAC", "صوت نقي FLAC", null, true, "flac"),
    AUDIO_OPUS("Audio Opus", "صوت Opus", null, true, "opus"),
    AUDIO_WAV("Lossless WAV", "صوت WAV", null, true, "wav")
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
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val subtitleLangs: String = "ar,en",
    val splitChapters: Boolean = false,
    val useAria2c: Boolean = false,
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

data class DownloadTask(
    val id: String,
    val config: DownloadRequestConfig,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val etaSeconds: Long = -1L,
    val statusLine: String = "",
    val outputPath: String? = null,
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
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val useAria2c: Boolean = false,
    val numberedPlaylistFolders: Boolean = true,
    val useNightlyChannel: Boolean = false,
    val lastYtDlpAutoUpdateMs: Long = 0L,
    val cookiesContent: String = ""
)

enum class StudioOperation(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    TARGET_SIZE(
        "target-size",
        "Exact Target MB",
        "ضغط لحجم محدد (MB)",
        "Discord 8MB, WhatsApp 16MB, Email 25MB or custom",
        "ديسكورد 8MB، واتساب 16MB، إيميل 25MB أو مخصص"
    ),
    TO_MP3(
        "to-mp3",
        "Extract MP3",
        "استخراج صوت MP3",
        "High-quality VBR MP3 audio",
        "استخراج صوت MP3 بجودة عالية"
    ),
    COMPRESS(
        "compress",
        "Smart Compress",
        "ضغط ذكي للفيديو",
        "Balanced 720p H.264 shrink",
        "تقليل الحجم مع الحفاظ على الوضوح"
    ),
    TO_MP4(
        "to-mp4",
        "Convert to MP4",
        "تحويل إلى MP4",
        "Universal H.264 + AAC compatibility",
        "تحويل لصيغة متوافقة مع كل الأجهزة"
    ),
    TO_GIF(
        "to-gif",
        "Create GIF",
        "إنشاء صورة متحركة GIF",
        "Smooth 12fps 480px animated clip",
        "تحويل مقطع إلى GIF سلس"
    ),
    MUTE(
        "mute",
        "Mute Audio",
        "كتم الصوت",
        "Instant lossless video copy without audio",
        "إزالة الصوت فورًا بدون إعادة ضغط"
    ),
    SPEED_1_5X(
        "speed-1.5x",
        "Speed 1.5x",
        "تسريع 1.5x",
        "Accelerate video & audio to 1.5x",
        "تسريع الفيديو والصوت 1.5 مرة"
    ),
    SPEED_2X(
        "speed-2x",
        "Speed 2.0x",
        "تسريع 2.0x",
        "Double video & audio speed",
        "مضاعفة سرعة الفيديو والصوت"
    )
}

data class FfprobeStreamInfo(
    val index: Int,
    val codecType: String,
    val codecName: String,
    val width: Int?,
    val height: Int?,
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
    val streams: List<FfprobeStreamInfo>
)

data class PlaylistCalcResult(
    val title: String,
    val count: Int,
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
