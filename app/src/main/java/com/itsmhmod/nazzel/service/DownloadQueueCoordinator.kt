package com.itsmhmod.nazzel.service

import android.content.Context
import com.itsmhmod.nazzel.data.AppLanguage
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
import java.util.concurrent.ConcurrentHashMap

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

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val dispatchLock = Any()

    private val _waitingForWifi = MutableStateFlow(false)
    val waitingForWifi: StateFlow<Boolean> = _waitingForWifi.asStateFlow()

    init {
        registerWifiMonitor()
    }

    private fun registerWifiMonitor() {
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
            val req = android.net.NetworkRequest.Builder()
                .addTransportType(android.net.NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            cm.registerNetworkCallback(req, object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    if (_waitingForWifi.value) {
                        _waitingForWifi.value = false
                        dispatchQueuedTasks()
                    }
                }
            })
        }
    }

    fun isOnWifi(): Boolean {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
        }.getOrDefault(true)
    }

    fun hasActiveDownloads(): Boolean =
        activeJobs.isNotEmpty() || _tasks.value.any {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.POST_PROCESSING
        }

    fun restoreBackup(backup: com.itsmhmod.nazzel.data.NazzelBackup) {
        _settings.value = backup.settings
        settingsRepo.saveSettings(backup.settings)
        val mergedHistory = (backup.history + _history.value).distinctBy { it.id }.take(200)
        _history.value = mergedHistory
        settingsRepo.saveHistory(mergedHistory)
    }

    companion object {
        /**
         * Resolves a human-readable title when a download was started via Quick Download / Quick Share / Batch
         * (where configTitle was temporarily just a URL or domain).
         */
        fun resolveFinalTitle(configTitle: String, savedFileName: String): String {
            val cleanCfg = configTitle.trim()
            val looksLikeUrl = cleanCfg.isBlank() ||
                cleanCfg.startsWith("http://", ignoreCase = true) ||
                cleanCfg.startsWith("https://", ignoreCase = true) ||
                (!cleanCfg.contains(' ') && cleanCfg.contains('.') && cleanCfg.contains('/'))
            val fromFile = savedFileName.substringBeforeLast('.').trim()
            return if (looksLikeUrl && fromFile.isNotBlank()) fromFile else cleanCfg.ifBlank { fromFile }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        var turnedOffWifiOnly = false
        _settings.update { current ->
            val next = transform(current)
            if (current.wifiOnlyDownloads && !next.wifiOnlyDownloads) {
                turnedOffWifiOnly = true
            }
            settingsRepo.saveSettings(next)
            next
        }
        if (turnedOffWifiOnly) {
            _waitingForWifi.value = false
            dispatchQueuedTasks()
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
        dispatchQueuedTasks()
    }

    fun cancelTask(taskId: String) {
        val isAr = _settings.value.language == AppLanguage.ARABIC
        _tasks.update { list ->
            list.map { t ->
                if (t.id == taskId && (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.POST_PROCESSING)) {
                    t.copy(status = DownloadStatus.CANCELED, statusLine = if (isAr) "تم الإلغاء" else "Canceled")
                } else t
            }
        }
        if (activeJobs.containsKey(taskId)) {
            ytDlpService.cancel(taskId)
            activeJobs[taskId]?.cancel()
        }
    }

    fun cancelAllActive() {
        val isAr = _settings.value.language == AppLanguage.ARABIC
        val runningIds = activeJobs.keys.toList()
        _tasks.update { list ->
            list.map { t ->
                if (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.POST_PROCESSING) {
                    t.copy(status = DownloadStatus.CANCELED, statusLine = if (isAr) "تم الإلغاء" else "Canceled")
                } else t
            }
        }
        runningIds.forEach { id ->
            ytDlpService.cancel(id)
            activeJobs[id]?.cancel()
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
        dispatchQueuedTasks()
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

    private fun dispatchQueuedTasks() {
        synchronized(dispatchLock) {
            val maxParallel = _settings.value.maxConcurrentDownloads.coerceIn(1, 2)
            val isAr = _settings.value.language == AppLanguage.ARABIC
            val hasQueued = _tasks.value.any { it.status == DownloadStatus.QUEUED && !activeJobs.containsKey(it.id) }
            if (hasQueued && _settings.value.wifiOnlyDownloads && !isOnWifi()) {
                _waitingForWifi.value = true
                _tasks.update { list ->
                    list.map { t ->
                        if (t.status == DownloadStatus.QUEUED) {
                            t.copy(statusLine = if (isAr) "بانتظار الواي فاي..." else "Waiting for Wi-Fi...")
                        } else t
                    }
                }
                return
            }
            _waitingForWifi.value = false
            while (activeJobs.size < maxParallel) {
                val nextTask = _tasks.value.firstOrNull {
                    it.status == DownloadStatus.QUEUED && !activeJobs.containsKey(it.id)
                } ?: break

                if (activeJobs.isEmpty()) {
                    DownloadForegroundService.start(
                        appContext,
                        nextTask.config.title,
                        if (isAr) "جاري بدء التحميل..." else "Starting download..."
                    )
                }

                // Mark as DOWNLOADING synchronously under dispatchLock so no other slot picks it up
                updateTask(nextTask.id) {
                    it.copy(
                        status = DownloadStatus.DOWNLOADING,
                        progress = 0f,
                        statusLine = if (isAr) "جاري الاتصال..." else "Connecting..."
                    )
                }

                val job = scope.launch {
                    try {
                        processSingleTask(nextTask)
                    } finally {
                        activeJobs.remove(nextTask.id)
                        dispatchQueuedTasks()
                        synchronized(dispatchLock) {
                            val anyRemaining = activeJobs.isNotEmpty() ||
                                _tasks.value.any { it.status == DownloadStatus.QUEUED }
                            if (!anyRemaining) {
                                DownloadForegroundService.stopDownloads(appContext)
                            }
                        }
                    }
                }
                activeJobs[nextTask.id] = job
            }
        }
    }

    private suspend fun processSingleTask(task: DownloadTask) {
        val isAr = _settings.value.language == AppLanguage.ARABIC
        var lastNotifTime = 0L

        DownloadForegroundService.updateProgress(
            appContext,
            task.config.title,
            if (isAr) "جاري الاتصال..." else "Connecting...",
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
                        parsed.isPostProcessing -> if (isAr) "جاري التجهيز والدمج..." else "Finalizing media..."
                        pctInt >= 0 -> listOfNotNull(
                            "$pctInt%",
                            parsed.speedText.takeIf { it.isNotBlank() },
                            parsed.etaText.takeIf { it.isNotBlank() }?.let { "ETA $it" }
                        ).joinToString(" · ")
                        else -> if (isAr) "جاري التحميل..." else "Downloading..."
                    }
                    val activeCount = activeJobs.size
                    val notifTitle = if (activeCount > 1) {
                        "${task.config.title} (+${activeCount - 1})"
                    } else {
                        task.config.title
                    }
                    DownloadForegroundService.updateProgress(appContext, notifTitle, sub, pctInt)
                }
            }

            val currentState = _tasks.value.firstOrNull { it.id == task.id }
            if (currentState?.status == DownloadStatus.CANCELED) return

            val primary = savedFiles.first()
            val resolvedTitle = resolveFinalTitle(task.config.title, primary.fileName)

            updateTask(task.id) {
                it.copy(
                    config = it.config.copy(title = resolvedTitle),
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
                val itemTitle = if (savedFiles.size == 1) resolvedTitle else saved.fileName.substringBeforeLast('.')
                recordSavedFileToHistory(
                    title = itemTitle,
                    sourceUrl = task.config.url,
                    thumbnail = task.config.thumbnail,
                    formatLabel = formatTag,
                    saved = saved,
                    isStudio = false
                )
            }

            DownloadForegroundService.notifyCompleted(
                appContext,
                resolvedTitle,
                primary.displayPath
            )
        } catch (ce: CancellationException) {
            updateTask(task.id) { it.copy(status = DownloadStatus.CANCELED, statusLine = if (isAr) "تم الإلغاء" else "Canceled") }
            throw ce
        } catch (e: Exception) {
            val currentState = _tasks.value.firstOrNull { it.id == task.id }
            if (currentState?.status != DownloadStatus.CANCELED) {
                updateTask(task.id) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        errorMessage = YtDlpService.extractCleanError(e.message),
                        statusLine = if (isAr) "فشل" else "Failed"
                    )
                }
            }
        }
    }

    private fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == taskId) transform(it) else it } }
    }
}
