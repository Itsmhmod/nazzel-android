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
                        speedText = "",
                        totalSizeText = "",
                        etaText = "",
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
        val first = _tasks.value.firstOrNull { it.status == DownloadStatus.QUEUED } ?: return
        DownloadForegroundService.start(appContext, first.config.title, "Starting download...")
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
            it.copy(status = DownloadStatus.DOWNLOADING, progress = 0f, statusLine = "Connecting...")
        }
        DownloadForegroundService.updateProgress(
            appContext,
            task.config.title,
            "Connecting...",
            -1
        )

        try {
            val savedFiles = ytDlpService.download(
                config = task.config,
                processId = task.id,
                cookiesContent = _settings.value.cookiesContent
            ) { parsed, rawLine ->
                updateTask(task.id) { current ->
                    if (current.status == DownloadStatus.CANCELED) current
                    else current.copy(
                        status = if (parsed.isPostProcessing) DownloadStatus.POST_PROCESSING else DownloadStatus.DOWNLOADING,
                        progress = if (parsed.percent >= 0f) parsed.percent else current.progress,
                        speedText = parsed.speedText.ifBlank { current.speedText },
                        totalSizeText = parsed.totalSizeText.ifBlank { current.totalSizeText },
                        etaText = parsed.etaText.ifBlank { current.etaText },
                        statusLine = rawLine.take(90)
                    )
                }

                val now = System.currentTimeMillis()
                if (now - lastNotifTime >= 800L) {
                    lastNotifTime = now
                    val pctInt = if (parsed.percent >= 0f) parsed.percent.toInt().coerceIn(0, 100) else -1
                    val sub = when {
                        parsed.isPostProcessing -> "FFmpeg processing..."
                        pctInt >= 0 -> listOfNotNull(
                            "$pctInt%",
                            parsed.speedText.takeIf { it.isNotBlank() },
                            parsed.etaText.takeIf { it.isNotBlank() }?.let { "ETA $it" }
                        ).joinToString(" · ")
                        else -> "Downloading..."
                    }
                    DownloadForegroundService.updateProgress(appContext, task.config.title, sub, pctInt)
                }
            }

            val currentState = _tasks.value.firstOrNull { it.id == task.id }
            if (currentState?.status == DownloadStatus.CANCELED) return

            val primary = savedFiles.first()
            updateTask(task.id) {
                it.copy(
                    status = DownloadStatus.COMPLETED,
                    progress = 100f,
                    speedText = "",
                    etaText = "",
                    statusLine = primary.displayPath,
                    publicDisplayPath = primary.displayPath,
                    publicUriString = primary.uriString,
                    fileSizeBytes = primary.fileSizeBytes
                )
            }

            val formatTag = task.config.specificFormatId ?: task.config.qualityPreset.shortTag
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
                        errorMessage = YtDlpService.extractCleanError(e.message),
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
