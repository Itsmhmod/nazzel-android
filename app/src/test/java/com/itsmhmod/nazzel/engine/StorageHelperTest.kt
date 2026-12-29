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
        assertEquals(ErrorActionType.UPDATE_ENGINE, tt.actionType)
    }
}
