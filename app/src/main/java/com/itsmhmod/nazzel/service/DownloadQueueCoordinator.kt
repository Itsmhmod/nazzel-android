package com.itsmhmod.nazzel.service

import android.content.Context
import com.itsmhmod.nazzel.data.AppSettings
import com.itsmhmod.nazzel.data.DownloadRequestConfig
import com.itsmhmod.nazzel.data.DownloadStatus
import com.itsmhmod.nazzel.data.DownloadTask
import com.itsmhmod.nazzel.data.HistoryItem
import com.itsmhmod.nazzel.data.SettingsRepository
import com.itsmhmod.nazzel.engine.SavedPublicFile
import com.itsmhmod.nazzel.engine.YtDlpService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class DownloadQueueCoordinator(
    private val appContext: Context,
    private val ytDlpService: YtDlpService,
    private val settingsRepo: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(settingsRepo.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _history = MutableStateFlow(settingsRepo.loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private var queueJob: Job? = null
    @Volatile
    private var activeTaskId: String? = null

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update { current ->
            val next = transform(current)
            settingsRepo.saveSettings(next)
            next
        }
    }

    fun enqueue(configs: List<DownloadRequestConfig>) {
        if (configs.isEmpty()) return
        val newTasks = configs.map { cfg ->
            DownloadTask(
                id = "nz_${UUID.randomUUID().toString().take(8)}",
                config = cfg,
                status = DownloadStatus.QUEUED
            )
        }
        _tasks.update { it + newTasks }
        ensureQueueProcessing()
    }

    fun cancelTask(taskId: String) {
        _tasks.update { list ->
            list.map { t ->
                if (t.id == taskId && (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.POST_PROCESSING)) {
                    t.copy(status = DownloadStatus.CANCELED, statusLine = "Canceled")
                } else t
            }
        }
        if (activeTaskId == taskId) {
            ytDlpService.cancel(taskId)
        }
    }

    fun cancelAllActive() {
        val currentActive = activeTaskId
        _tasks.update { list ->
            list.map { t ->
                if (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.POST_PROCESSING) {
                    t.copy(status = DownloadStatus.CANCELED, statusLine = "Canceled")
                } else t
            }
        }
        if (currentActive != null) {
            ytDlpService.cancel(currentActive)
        }
    }

    fun retryTask(taskId: String) {
        _tasks.update { list ->
            list.map { t ->
                if (t.id == taskId) {
                    t.copy(
                        status = DownloadStatus.QUEUED,
                        progress = 0f,
                        etaSeconds = -1L,
                        statusLine = "",
                        errorMessage = null
                    )
                } else t
            }
        }
        ensureQueueProcessing()
    }

    fun clearCompletedTasks() {
        _tasks.update { list ->
            list.filter {
                it.status == DownloadStatus.QUEUED ||
                    it.status == DownloadStatus.DOWNLOADING ||
                    it.status == DownloadStatus.POST_PROCESSING
            }
        }
    }

    fun recordHistoryItem(item: HistoryItem) {
        _history.update { current ->
            val next = listOf(item) + current.filterNot { it.id == item.id }
            settingsRepo.saveHistory(next)
            next
        }
    }

    fun recordSavedFileToHistory(
        title: String,
        sourceUrl: String,
        thumbnail: String?,
        formatLabel: String,
        saved: SavedPublicFile,
        isStudio: Boolean
    ) {
        recordHistoryItem(
            HistoryItem(
                id = "hist_${UUID.randomUUID().toString().take(8)}",
                title = title,
                sourceUrl = sourceUrl,
                thumbnail = thumbnail,
                formatLabel = formatLabel,
                fileSizeBytes = saved.fileSizeBytes,
                displayPath = saved.displayPath,
                uriString = saved.uriString,
                mimeType = saved.mimeType,
                isStudioOutput = isStudio
            )
        )
    }

    fun removeHistoryItem(id: String) {
        _history.update { current ->
            val next = current.filterNot { it.id == id }
            settingsRepo.saveHistory(next)
            next
        }
    }

    fun clearHistory() {
        _history.value = emptyList()
        settingsRepo.saveHistory(emptyList())
    }

    private fun ensureQueueProcessing() {
        if (queueJob?.isActive == true) return
        queueJob = scope.launch {
            try {
                while (true) {
                    val nextTask = _tasks.value.firstOrNull { it.status == DownloadStatus.QUEUED }
                        ?: break
                    processSingleTask(nextTask)
                }
            } finally {
                activeTaskId = null
                DownloadForegroundService.stop(appContext)
            }
        }
    }

    private suspend fun processSingleTask(task: DownloadTask) {
        activeTaskId = task.id
        var lastNotifTime = 0L

        updateTask(task.id) {
            it.copy(status = DownloadStatus.DOWNLOADING, progress = 0f, statusLine = "Starting...")
        }
        DownloadForegroundService.updateProgress(
            appContext,
            task.config.title,
            "Starting download...",
            -1
        )

        try {
            val savedFiles = ytDlpService.download(
                config = task.config,
                processId = task.id,
                cookiesContent = _settings.value.cookiesContent
            ) { progress, etaSec, line ->
                val isPost = line.contains("[Merger]", true) ||
                    line.contains("[ExtractAudio]", true) ||
                    line.contains("[EmbedSubtitle]", true) ||
                    line.contains("[SponsorBlock]", true) ||
                    line.contains("[Fixup", true)

                val pct = if (progress in 0f..100f) progress else -1f
                updateTask(task.id) { current ->
                    if (current.status == DownloadStatus.CANCELED) current
                    else current.copy(
                        status = if (isPost) DownloadStatus.POST_PROCESSING else DownloadStatus.DOWNLOADING,
                        progress = if (pct >= 0f) pct else current.progress,
                        etaSeconds = etaSec,
                        statusLine = line.take(90)
                    )
                }

                val now = System.currentTimeMillis()
                if (now - lastNotifTime >= 750L) {
                    lastNotifTime = now
                    val pctInt = if (pct >= 0f) pct.toInt().coerceIn(0, 100) else -1
                    val sub = when {
                        isPost -> "Processing with FFmpeg..."
                        pctInt >= 0 && etaSec > 0 -> "$pctInt% • ETA ${etaSec}s"
                        pctInt >= 0 -> "$pctInt%"
                        else -> "Downloading..."
                    }
                    DownloadForegroundService.updateProgress(appContext, task.config.title, sub, pctInt)
                }
            }

            // Check if canceled during execution
            val currentState = _tasks.value.firstOrNull { it.id == task.id }
            if (currentState?.status == DownloadStatus.CANCELED) return

            val primary = savedFiles.first()
            updateTask(task.id) {
                it.copy(
                    status = DownloadStatus.COMPLETED,
                    progress = 100f,
                    etaSeconds = 0L,
                    statusLine = primary.displayPath,
                    publicDisplayPath = primary.displayPath,
                    publicUriString = primary.uriString,
                    fileSizeBytes = primary.fileSizeBytes
                )
            }

            val formatTag = task.config.specificFormatId ?: task.config.qualityPreset.labelEn
            savedFiles.forEach { saved ->
                recordSavedFileToHistory(
                    title = if (savedFiles.size == 1) task.config.title else saved.fileName,
                    sourceUrl = task.config.url,
                    thumbnail = task.config.thumbnail,
                    formatLabel = formatTag,
                    saved = saved,
                    isStudio = false
                )
            }

            DownloadForegroundService.notifyCompleted(
                appContext,
                task.config.title,
                primary.displayPath
            )
        } catch (ce: CancellationException) {
            updateTask(task.id) { it.copy(status = DownloadStatus.CANCELED, statusLine = "Canceled") }
            throw ce
        } catch (e: Exception) {
            val currentState = _tasks.value.firstOrNull { it.id == task.id }
            if (currentState?.status != DownloadStatus.CANCELED) {
                updateTask(task.id) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        errorMessage = e.message?.take(220) ?: "Download failed",
                        statusLine = "Failed"
                    )
                }
            }
        } finally {
            activeTaskId = null
        }
    }

    private fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == taskId) transform(it) else it } }
    }
}
