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
}
