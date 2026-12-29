package com.itsmhmod.nazzel.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageHelperTest {

    @Test
    fun sanitizeFileNameRemovesInvalidChars() {
        val out = StorageHelper.sanitizeFileName("My: Video / Test*? \"2026\" ")
        assertEquals("My_ Video _ Test__ _2026_", out)
    }

    @Test
    fun formatBytesFormatsHumanReadableSizes() {
        assertEquals("—", StorageHelper.formatBytes(null))
        assertEquals("512 B", StorageHelper.formatBytes(512))
        assertEquals("2 KB", StorageHelper.formatBytes(2048))
        assertEquals("16.0 MB", StorageHelper.formatBytes(16L * 1024 * 1024))
    }

    @Test
    fun formatDurationFormatsMinutesAndHours() {
        assertEquals("0:45", StorageHelper.formatDuration(45.0))
        assertEquals("5:07", StorageHelper.formatDuration(307.0))
        assertEquals("1:02:03", StorageHelper.formatDuration(3723.0))
    }

    @Test
    fun guessMimeTypeHandlesMediaExtensions() {
        assertEquals("video/mp4", StorageHelper.guessMimeType("clip.mp4"))
        assertEquals("audio/mpeg", StorageHelper.guessMimeType("song.mp3"))
        assertEquals("audio/flac", StorageHelper.guessMimeType("master.flac"))
        assertEquals("image/gif", StorageHelper.guessMimeType("meme.gif"))
    }

    @Test
    fun extractCleanErrorSkipsWarningsAndReturnsErrorLine() {
        val stderr = """
            WARNING: Your yt-dlp version (2025.11.12) is older than 90 days!
            It is strongly recommended to always use the latest version.
            ERROR: [TikTok] 12345: Unable to extract webpage video data
        """.trimIndent()
        assertEquals(
            "ERROR: [TikTok] 12345: Unable to extract webpage video data",
            YtDlpService.extractCleanError(stderr)
        )
    }

    @Test
    fun parseProgressLineExtractsSpeedSizeAndEta() {
        val parsed = YtDlpService.parseProgressLine(
            68.4f,
            12L,
            "[download]  68.4% of ~ 48.50MiB at  4.21MiB/s ETA 00:12"
        )
        assertEquals(68.4f, parsed.percent, 0.01f)
        assertEquals("4.21MiB/s", parsed.speedText)
        assertEquals("48.50MiB", parsed.totalSizeText)
        assertEquals("00:12", parsed.etaText)
        assertEquals(false, parsed.isPostProcessing)
    }

    @Test
    fun sanitizeFileNamePreservesArabicText() {
        val arabic = "وَبَشِّرِ الصَّابِرِينَ | تلاوة خاشعة"
        assertEquals("وَبَشِّرِ الصَّابِرِينَ _ تلاوة خاشعة", StorageHelper.sanitizeFileName(arabic))
    }

    @Test
    fun friendlyErrorMapperHandlesFacebookAndInstagramStories() {
        val fb = FriendlyErrorMapper.map(
            "ERROR: Unsupported URL: https://www.facebook.com/login.php?next=https%3A%2F%2Fwww.facebook.com%2Fstories%2F123",
            com.itsmhmod.nazzel.data.AppLanguage.ARABIC
        )
        assertEquals("محتوى خاص أو ستوري محمي", fb.title)
        assertEquals(ErrorActionType.NONE, fb.actionType)

        val ig = FriendlyErrorMapper.map(
            "ERROR: [instagram:story] 4062286350638517835: You need to log in to access this content.",
            com.itsmhmod.nazzel.data.AppLanguage.ENGLISH
        )
        assertEquals("Private or Login-Protected Content", ig.title)
    }

    @Test
    fun friendlyErrorMapperOffersEngineUpdateForTikTokBlock() {
        val tt = FriendlyErrorMapper.map(
            "ERROR: [TikTok] 7695822097024666881: Unable to extract webpage video data",
            com.itsmhmod.nazzel.data.AppLanguage.ARABIC
        )
        assertEquals("تيك توك يرفض الطلب مؤقتًا", tt.title)
        assertEquals(ErrorActionType.RETRY, tt.actionType)
    }

    @Test
    fun extractUrlsHandlesMultiLineBatchAndDeduplicates() {
        val text = """
            Check these out:
            https://youtu.be/abc12345678,
            https://vt.tiktok.com/ZStMFsgps/
            https://youtu.be/abc12345678
        """.trimIndent()
        val urls = YtDlpService.extractUrls(text)
        assertEquals(
            listOf("https://youtu.be/abc12345678", "https://vt.tiktok.com/ZStMFsgps/"),
            urls
        )
    }

    @Test
    fun buildVideoFormatSelectorRespectsH264CompatAndTikTok() {
        val h264 = YtDlpService.buildVideoFormatSelector("https://youtu.be/abc", 1080, preferH264 = true)
        assertEquals(true, h264.contains("vcodec^=avc1"))
        assertEquals(true, h264.contains("acodec^=mp4a"))

        val raw = YtDlpService.buildVideoFormatSelector("https://youtu.be/abc", 1080, preferH264 = false)
        assertEquals("bestvideo[height<=1080]+bestaudio/best[height<=1080]/best", raw)

        val tt = YtDlpService.buildVideoFormatSelector("https://vt.tiktok.com/ZStMFsgps/", 1080, preferH264 = true)
        assertEquals("best[format_note!*=watermark]/bestvideo+bestaudio/best", tt)
    }

    @Test
    fun stripHashtagsAndNoiseCleansSocialTitles() {
        val cleaned = StorageHelper.stripHashtagsAndNoise("تلاوة رائعة #قرآن #اكسبلور #fyp |")
        assertEquals("تلاوة رائعة", cleaned)

        val fallback = StorageHelper.stripHashtagsAndNoise("#fyp #viral")
        assertEquals("#fyp #viral", fallback)
    }

    @Test
    fun appUpdateCheckerComparesSemverCorrectly() {
        assertEquals(true, AppUpdateChecker.isNewerVersion("v4.1.0", "4.0.0"))
        assertEquals(true, AppUpdateChecker.isNewerVersion("4.0.1", "4.0.0"))
        assertEquals(false, AppUpdateChecker.isNewerVersion("v4.0.0", "4.0.0"))
        assertEquals(false, AppUpdateChecker.isNewerVersion("v3.9.9", "4.0.0"))
    }

    @Test
    fun hasEnoughSpaceForDownloadEnforcesBuffer() {
        val mb = 1024L * 1024L
        assertEquals(false, StorageHelper.hasEnoughSpaceForDownload(50 * mb))
        assertEquals(true, StorageHelper.hasEnoughSpaceForDownload(200 * mb))
        assertEquals(false, StorageHelper.hasEnoughSpaceForDownload(300 * mb, estimatedFileBytes = 200 * mb))
        assertEquals(true, StorageHelper.hasEnoughSpaceForDownload(500 * mb, estimatedFileBytes = 200 * mb))
    }

    @Test
    fun youtubeBotErrorAndStorageErrorAreDetected() {
        assertEquals(true, YtDlpService.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(true, YtDlpService.isYouTubeBotError("ERROR: Sign in to confirm you're not a bot"))
        assertEquals(false, YtDlpService.isYouTubeBotError("ERROR: Video unavailable"))

        val storageErr = FriendlyErrorMapper.map(
            "ERROR: Insufficient storage space (available 45.0 MB)",
            com.itsmhmod.nazzel.data.AppLanguage.ARABIC
        )
        assertEquals("مساحة التخزين غير كافية", storageErr.title)
    }

    @Test
    fun resolveFinalTitleReplacesRawUrlsWithRealFileName() {
        val fromUrl = com.itsmhmod.nazzel.service.DownloadQueueCoordinator.resolveFinalTitle(
            "vt.tiktok.com/ZStMFsgps/",
            "تلاوة رائعة.mp4"
        )
        assertEquals("تلاوة رائعة", fromUrl)

        val keepCustom = com.itsmhmod.nazzel.service.DownloadQueueCoordinator.resolveFinalTitle(
            "My Custom Video Title",
            "nazzel_00001.mp4"
        )
        assertEquals("My Custom Video Title", keepCustom)
    }
}
