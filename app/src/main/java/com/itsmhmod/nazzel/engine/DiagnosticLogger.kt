package com.itsmhmod.nazzel.engine

import android.content.Context
import android.os.Build
import com.itsmhmod.nazzel.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight, local-only diagnostic & crash recorder.
 * Never sends anything over the network — only saves locally so the user can
 * copy or share a clean bug report in 1 tap from Settings.
 */
object DiagnosticLogger {

    private const val LOG_FILE_NAME = "nazzel_diagnostics.log"
    private const val MAX_LINES = 150
    private val lock = Any()
    private val timeFmt = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)

    @Volatile
    private var logFile: File? = null

    @Volatile
    private var initialized: Boolean = false

    fun install(appContext: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            logFile = File(appContext.filesDir, LOG_FILE_NAME)
            initialized = true

            val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    val stack = sw.toString().lines().take(18).joinToString(" | ")
                    record("CRASH", "Thread=${thread.name} :: $stack")
                }
                prevHandler?.uncaughtException(thread, throwable)
            }

            record("APP", "Launched v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) on ${Build.MANUFACTURER} ${Build.MODEL} Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        }
    }

    fun logInfo(tag: String, message: String) {
        record(tag, message)
    }

    fun logError(tag: String, contextNote: String, throwable: Throwable? = null) {
        val detail = buildString {
            append(contextNote.replace("\n", " ").take(360))
            if (throwable != null) {
                append(" :: ")
                append(throwable.javaClass.simpleName)
                val msg = throwable.message?.replace("\n", " ")?.take(320)
                if (!msg.isNullOrBlank()) append(": $msg")
                val topFrame = throwable.stackTrace.firstOrNull { it.className.startsWith("com.itsmhmod.nazzel") }
                    ?: throwable.stackTrace.firstOrNull()
                if (topFrame != null) {
                    append(" @ ${topFrame.fileName}:${topFrame.lineNumber}")
                }
            }
        }
        record("ERR/$tag", detail)
    }

    private fun record(levelTag: String, body: String) {
        val file = logFile ?: return
        val ts = synchronized(timeFmt) { timeFmt.format(Date()) }
        val cleanBody = body.replace("\r", " ").replace("\n", " ").take(700)
        val line = "[$ts] [$levelTag] $cleanBody"
        synchronized(lock) {
            runCatching {
                val existing = if (file.exists()) file.readLines(Charsets.UTF_8).toMutableList() else mutableListOf()
                existing.add(line)
                val trimmed = if (existing.size > MAX_LINES) existing.takeLast(MAX_LINES) else existing
                file.writeText(trimmed.joinToString("\n"), Charsets.UTF_8)
            }
        }
    }

    fun getErrorCount(): Int {
        val file = logFile ?: return 0
        synchronized(lock) {
            return runCatching {
                if (!file.exists()) 0
                else file.readLines(Charsets.UTF_8).count { it.contains("[ERR/") || it.contains("[CRASH]") }
            }.getOrDefault(0)
        }
    }

    fun clear() {
        val file = logFile ?: return
        synchronized(lock) {
            runCatching {
                if (file.exists()) file.writeText("", Charsets.UTF_8)
            }
        }
    }

    fun buildFullReport(context: Context, engineManager: EngineManager? = null): String {
        val engine = engineManager?.state?.value
        val freeBytes = StorageHelper.getAvailableStorageBytes(context)
        val nativeBins = runCatching {
            File(context.applicationInfo.nativeLibraryDir).listFiles()?.map { it.name }?.sorted()?.joinToString(", ")
        }.getOrNull() ?: "none"

        val lines = synchronized(lock) {
            runCatching {
                val f = logFile
                if (f != null && f.exists()) f.readLines(Charsets.UTF_8) else emptyList()
            }.getOrDefault(emptyList())
        }

        return buildString {
            appendLine("=== NAZZEL MOBILE DIAGNOSTIC REPORT ===")
            appendLine("App: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Free Storage: ${StorageHelper.formatBytes(freeBytes)}")
            if (engine != null) {
                appendLine("Engine: init=${engine.initialized}, ytDlp=${engine.ytDlpVersion}, ffmpeg=${engine.ffmpegAvailable}, ffprobe=${engine.ffprobeAvailable}, err=${engine.error ?: "none"}")
            }
            appendLine("NativeLibs: $nativeBins")
            appendLine("--- Events (${lines.size}) ---")
            if (lines.isEmpty()) {
                appendLine("(No events recorded yet)")
            } else {
                lines.takeLast(80).forEach { appendLine(it) }
            }
            appendLine("=== END REPORT ===")
        }
    }
}
