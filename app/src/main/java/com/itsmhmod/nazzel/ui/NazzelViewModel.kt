package com.itsmhmod.nazzel.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.itsmhmod.nazzel.NazzelApp
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.AppSettings
import com.itsmhmod.nazzel.data.AppTheme
import com.itsmhmod.nazzel.data.DownloadRequestConfig
import com.itsmhmod.nazzel.data.DownloadTask
import com.itsmhmod.nazzel.data.EngineState
import com.itsmhmod.nazzel.data.FfprobeResult
import com.itsmhmod.nazzel.data.HistoryItem
import com.itsmhmod.nazzel.data.MediaInfo
import com.itsmhmod.nazzel.data.PlaylistCalcResult
import com.itsmhmod.nazzel.data.QualityPreset
import com.itsmhmod.nazzel.data.StudioOperation
import com.itsmhmod.nazzel.data.TranscriptResult
import com.itsmhmod.nazzel.BuildConfig
import com.itsmhmod.nazzel.engine.AppUpdateChecker
import com.itsmhmod.nazzel.engine.AppUpdateInfo
import com.itsmhmod.nazzel.engine.SavedPublicFile
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.engine.YtDlpService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val urlInput: String = "",
    val batchUrls: List<String> = emptyList(),
    val analyzing: Boolean = false,
    val analyzeError: String? = null,
    val mediaInfo: MediaInfo? = null,
    val customTitle: String = "",
    val selectedQuality: QualityPreset = QualityPreset.Q1080,
    val selectedFormatId: String? = null,
    val preferH264Compat: Boolean = true,
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val numberedFolders: Boolean = true,
    val clipStart: String = "",
    val clipEnd: String = "",
    // Playlist Manager controls
    val playlistSearch: String = "",
    val rangeFrom: String = "1",
    val rangeTo: String = "",
    val reversedOrder: Boolean = false,
    val selectedEntryIds: Set<String> = emptySet()
)

data class AppUpdateUiState(
    val checking: Boolean = false,
    val info: AppUpdateInfo? = null,
    val error: String? = null
)

data class StudioUiState(
    val busy: Boolean = false,
    val busyToolId: String? = null,
    val progress: Float = -1f,
    val statusText: String = "",
    val error: String? = null,
    val lastSavedFile: SavedPublicFile? = null,
    val lastOriginalBytes: Long = 0L,
    // Tool 1: Converter
    val converterUri: Uri? = null,
    val converterFileName: String = "",
    val converterMeta: com.itsmhmod.nazzel.data.QuickMediaMeta? = null,
    val converterOperation: StudioOperation = StudioOperation.TARGET_SIZE,
    val targetMbInput: String = "16",
    val trimStartInput: String = "",
    val trimEndInput: String = "",
    // Tool 2: Merger
    val mergeUris: List<Uri> = emptyList(),
    val mergeNames: List<String> = emptyList(),
    val mergeMetas: List<com.itsmhmod.nazzel.data.QuickMediaMeta> = emptyList(),
    // Tool 3: Playlist Calculator
    val calcUrl: String = "",
    val calcFrom: String = "",
    val calcTo: String = "",
    val calcDailyMinutes: String = "60",
    val calcResult: PlaylistCalcResult? = null,
    // Tool 4: Transcript
    val transcriptUrl: String = "",
    val transcriptLang: String = "ar,en",
    val transcriptResult: TranscriptResult? = null,
    // Tool 5: HD Cover
    val coverUrlInput: String = "",
    val coverTitle: String = "",
    val coverImageUrl: String? = null,
    // Tool 6: File Inspector
    val probeUri: Uri? = null,
    val probeResult: FfprobeResult? = null
)

class NazzelViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NazzelApp
    private var analyzeJob: Job? = null
    private var studioJob: Job? = null

    val engineState: StateFlow<EngineState> = app.engineManager.state
    val settings: StateFlow<AppSettings> = app.queueCoordinator.settings
    val tasks: StateFlow<List<DownloadTask>> = app.queueCoordinator.tasks
    val history: StateFlow<List<HistoryItem>> = app.queueCoordinator.history
    val waitingForWifi: StateFlow<Boolean> = app.queueCoordinator.waitingForWifi

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _homeState = MutableStateFlow(
        with(app.queueCoordinator.settings.value) {
            HomeUiState(
                selectedQuality = defaultQuality,
                preferH264Compat = preferH264Compat,
                sponsorBlock = sponsorBlock,
                embedSubtitles = embedSubtitles,
                splitChapters = splitChapters,
                numberedFolders = numberedPlaylistFolders
            )
        }
    )
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private fun resolveEffectiveQuality(requested: QualityPreset): QualityPreset {
        if (!settings.value.dataSaverOnCellular || requested.isAudio) return requested
        val isCellular = runCatching {
            val cm = app.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) &&
                !caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
        }.getOrDefault(false)
        if (!isCellular) return requested
        val h = requested.maxHeight
        return if (h == null || h > 720) QualityPreset.Q720 else requested
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    /**
     * Handles incoming Android Share Sheet text or Clipboard Paste.
     * Supports both single URL (auto-analyzes cleanly, clearing any previous preview)
     * and multi-URL batch paste (populates batchUrls without stalling on single analyze).
     */
    fun handleSharedText(sharedText: String) {
        val urls = YtDlpService.extractUrls(sharedText)
        if (urls.isEmpty()) {
            val trimmed = sharedText.trim()
            if (trimmed.isBlank()) return
            analyzeJob?.cancel()
            _selectedTab.value = 0
            _homeState.update {
                it.copy(
                    urlInput = trimmed,
                    batchUrls = emptyList(),
                    analyzing = false,
                    analyzeError = null,
                    mediaInfo = null,
                    customTitle = "",
                    selectedFormatId = null,
                    clipStart = "",
                    clipEnd = ""
                )
            }
            return
        }

        analyzeJob?.cancel()
        _selectedTab.value = 0

        if (urls.size >= 2) {
            _homeState.update {
                it.copy(
                    urlInput = urls.joinToString("\n"),
                    batchUrls = urls,
                    analyzing = false,
                    analyzeError = null,
                    mediaInfo = null,
                    customTitle = "",
                    selectedFormatId = null,
                    clipStart = "",
                    clipEnd = ""
                )
            }
            return
        }

        val single = urls.first()
        _homeState.update {
            it.copy(
                urlInput = single,
                batchUrls = emptyList(),
                analyzing = false,
                analyzeError = null,
                mediaInfo = null,
                customTitle = "",
                selectedFormatId = null,
                clipStart = "",
                clipEnd = ""
            )
        }
        analyzeCurrentUrl()
    }

    fun updateUrlInput(value: String) {
        val urls = YtDlpService.extractUrls(value)
        val trimmed = value.trim()
        val currentMediaUrl = _homeState.value.mediaInfo?.url
        val urlChanged = currentMediaUrl != null && currentMediaUrl != trimmed &&
            (urls.size != 1 || urls.first() != currentMediaUrl)

        if (urlChanged || trimmed.isBlank() || urls.size >= 2) {
            analyzeJob?.cancel()
        }

        _homeState.update { state ->
            val clearOld = urlChanged || trimmed.isBlank() || urls.size >= 2
            state.copy(
                urlInput = value,
                batchUrls = if (urls.size >= 2) urls else emptyList(),
                analyzing = if (clearOld) false else state.analyzing,
                analyzeError = null,
                mediaInfo = if (clearOld) null else state.mediaInfo,
                customTitle = if (clearOld) "" else state.customTitle,
                selectedFormatId = if (clearOld) null else state.selectedFormatId,
                clipStart = if (clearOld) "" else state.clipStart,
                clipEnd = if (clearOld) "" else state.clipEnd
            )
        }
    }

    fun clearUrlInput() {
        analyzeJob?.cancel()
        _homeState.update {
            it.copy(
                urlInput = "",
                batchUrls = emptyList(),
                analyzing = false,
                analyzeError = null,
                mediaInfo = null,
                customTitle = "",
                selectedFormatId = null,
                clipStart = "",
                clipEnd = ""
            )
        }
    }

    fun removeBatchUrl(urlToRemove: String) {
        _homeState.update { state ->
            val remaining = state.batchUrls.filterNot { it == urlToRemove }
            state.copy(
                batchUrls = if (remaining.size >= 2) remaining else emptyList(),
                urlInput = remaining.joinToString("\n")
            )
        }
    }

    fun selectQuality(preset: QualityPreset) {
        _homeState.update { it.copy(selectedQuality = preset, selectedFormatId = null) }
    }

    fun selectSpecificFormat(formatId: String?) {
        _homeState.update { it.copy(selectedFormatId = formatId) }
    }

    fun updateCustomTitle(title: String) = _homeState.update { it.copy(customTitle = title) }
    fun cleanCustomTitleHashtags() {
        _homeState.update { state ->
            val base = state.customTitle.ifBlank { state.mediaInfo?.title.orEmpty() }
            state.copy(customTitle = StorageHelper.stripHashtagsAndNoise(base))
        }
    }

    fun togglePreferH264Compat(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(preferH264Compat = v) }
        _homeState.update { it.copy(preferH264Compat = v) }
    }
    fun toggleSponsorBlock(v: Boolean) = _homeState.update { it.copy(sponsorBlock = v) }
    fun toggleEmbedSubtitles(v: Boolean) = _homeState.update { it.copy(embedSubtitles = v) }
    fun toggleSplitChapters(v: Boolean) = _homeState.update { it.copy(splitChapters = v) }
    fun toggleNumberedFolders(v: Boolean) = _homeState.update { it.copy(numberedFolders = v) }
    fun updateClipStart(v: String) = _homeState.update { it.copy(clipStart = v) }
    fun updateClipEnd(v: String) = _homeState.update { it.copy(clipEnd = v) }

    fun analyzeCurrentUrl() {
        val raw = _homeState.value.urlInput.trim()
        if (raw.isBlank()) return
        val extracted = YtDlpService.extractUrls(raw)
        if (extracted.size >= 2) {
            analyzeJob?.cancel()
            _homeState.update {
                it.copy(
                    batchUrls = extracted,
                    analyzing = false,
                    analyzeError = null,
                    mediaInfo = null
                )
            }
            return
        }
        val url = extracted.firstOrNull() ?: raw

        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            _homeState.update {
                it.copy(
                    urlInput = url,
                    batchUrls = emptyList(),
                    analyzing = true,
                    analyzeError = null,
                    mediaInfo = null,
                    customTitle = "",
                    selectedFormatId = null,
                    clipStart = "",
                    clipEnd = ""
                )
            }
            try {
                val info = app.ytDlpService.analyzeUrl(url, settings.value.cookiesContent)
                val allIds = info.playlistEntries.map { it.id }.toSet()
                _homeState.update {
                    it.copy(
                        analyzing = false,
                        mediaInfo = info,
                        customTitle = info.title,
                        selectedFormatId = null,
                        playlistSearch = "",
                        rangeFrom = "1",
                        rangeTo = if (info.isPlaylist) info.playlistEntries.size.toString() else "",
                        reversedOrder = false,
                        selectedEntryIds = allIds
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _homeState.update {
                    it.copy(
                        analyzing = false,
                        analyzeError = YtDlpService.extractCleanError(e.message)
                    )
                }
            }
        }
    }

    // Playlist controls
    fun updatePlaylistSearch(q: String) = _homeState.update { it.copy(playlistSearch = q) }
    fun updateRangeFrom(v: String) = _homeState.update { it.copy(rangeFrom = v.filter { c -> c.isDigit() }) }
    fun updateRangeTo(v: String) = _homeState.update { it.copy(rangeTo = v.filter { c -> c.isDigit() }) }

    fun applyPlaylistRange() {
        val entries = _homeState.value.mediaInfo?.playlistEntries ?: return
        val from = _homeState.value.rangeFrom.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val to = _homeState.value.rangeTo.toIntOrNull()?.coerceAtMost(entries.size) ?: entries.size
        val picked = entries.filter { it.index in from..to }.map { it.id }.toSet()
        _homeState.update { it.copy(selectedEntryIds = picked) }
    }

    fun togglePlaylistEntry(entryId: String) {
        _homeState.update { state ->
            val next = state.selectedEntryIds.toMutableSet()
            if (!next.add(entryId)) next.remove(entryId)
            state.copy(selectedEntryIds = next)
        }
    }

    fun selectAllPlaylistEntries() {
        val entries = _homeState.value.mediaInfo?.playlistEntries ?: return
        val all = entries.map { it.id }.toSet()
        _homeState.update { state ->
            val next = if (state.selectedEntryIds.size == all.size) emptySet() else all
            state.copy(selectedEntryIds = next)
        }
    }

    fun invertPlaylistSelection() {
        val entries = _homeState.value.mediaInfo?.playlistEntries ?: return
        _homeState.update { state ->
            val inverted = entries.map { it.id }.filterNot { it in state.selectedEntryIds }.toSet()
            state.copy(selectedEntryIds = inverted)
        }
    }

    fun toggleReversePlaylistOrder() {
        _homeState.update { it.copy(reversedOrder = !it.reversedOrder) }
    }

    fun enqueueBatchUrls() {
        val state = _homeState.value
        val urls = state.batchUrls
        if (urls.isEmpty()) return
        val effQuality = resolveEffectiveQuality(state.selectedQuality)
        val configs = urls.map { link ->
            DownloadRequestConfig(
                url = link,
                title = link.substringAfter("://").take(50),
                thumbnail = null,
                qualityPreset = effQuality,
                specificFormatId = null,
                preferH264Compat = state.preferH264Compat,
                sponsorBlock = state.sponsorBlock,
                embedSubtitles = state.embedSubtitles,
                splitChapters = state.splitChapters
            )
        }
        app.queueCoordinator.enqueue(configs)
        clearUrlInput()
        _selectedTab.value = 1
    }

    /**
     * Quick download directly from URL input without waiting for analyze first.
     */
    fun quickDownloadCurrentUrl() {
        val state = _homeState.value
        if (state.batchUrls.size >= 2) {
            enqueueBatchUrls()
            return
        }
        val raw = state.urlInput.trim()
        if (raw.isBlank()) return
        val url = YtDlpService.extractUrls(raw).firstOrNull() ?: raw
        val info = state.mediaInfo
        if (info != null && info.url == url) {
            enqueueAnalyzedMedia()
            return
        }
        val cfg = DownloadRequestConfig(
            url = url,
            title = url.substringAfter("://").take(50),
            thumbnail = null,
            qualityPreset = resolveEffectiveQuality(state.selectedQuality),
            specificFormatId = null,
            preferH264Compat = state.preferH264Compat,
            sponsorBlock = state.sponsorBlock,
            embedSubtitles = state.embedSubtitles,
            splitChapters = state.splitChapters
        )
        app.queueCoordinator.enqueue(listOf(cfg))
        clearUrlInput()
        _selectedTab.value = 1
    }

    fun enqueueAnalyzedMedia() {
        val state = _homeState.value
        val info = state.mediaInfo ?: return
        val effQuality = resolveEffectiveQuality(state.selectedQuality)
        if (info.isPlaylist) {
            var selected = info.playlistEntries.filter { it.id in state.selectedEntryIds }
            if (state.reversedOrder) selected = selected.reversed()
            if (selected.isEmpty()) return

            val folderName = if (state.numberedFolders) StorageHelper.sanitizeFileName(info.title, "Playlist") else null
            val configs = selected.mapIndexed { idx, entry ->
                val numPrefix = if (state.numberedFolders) String.format("%02d", idx + 1) else null
                DownloadRequestConfig(
                    url = entry.url,
                    title = entry.title,
                    thumbnail = entry.thumbnail ?: info.thumbnail,
                    qualityPreset = effQuality,
                    specificFormatId = null,
                    preferH264Compat = state.preferH264Compat,
                    sponsorBlock = state.sponsorBlock,
                    embedSubtitles = state.embedSubtitles,
                    splitChapters = state.splitChapters,
                    subfolderName = folderName,
                    filenamePrefix = numPrefix
                )
            }
            app.queueCoordinator.enqueue(configs)
        } else {
            val chosenFmt = info.formats.firstOrNull { it.formatId == state.selectedFormatId }
            val trimmedCustom = state.customTitle.trim()
            val effectiveTitle = trimmedCustom.ifBlank { info.title }
            val customFileName = if (trimmedCustom.isNotBlank() && trimmedCustom != info.title.trim()) {
                trimmedCustom
            } else {
                null
            }
            val cfg = DownloadRequestConfig(
                url = info.url,
                title = effectiveTitle,
                thumbnail = info.thumbnail,
                qualityPreset = effQuality,
                specificFormatId = state.selectedFormatId,
                specificFormatIsAudioOnly = chosenFmt?.isAudioOnly == true,
                preferH264Compat = state.preferH264Compat,
                customFileName = customFileName,
                sponsorBlock = state.sponsorBlock,
                embedSubtitles = state.embedSubtitles,
                splitChapters = state.splitChapters,
                clipStart = state.clipStart.trim().ifBlank { null },
                clipEnd = state.clipEnd.trim().ifBlank { null }
            )
            app.queueCoordinator.enqueue(listOf(cfg))
        }
        clearUrlInput()
        _selectedTab.value = 1
    }

    fun getCacheSizeText(): String = StorageHelper.formatBytes(StorageHelper.calculateTempCacheBytes(app))

    fun clearTempCache() {
        val freed = StorageHelper.clearTempCache(app)
        showToast(if (isArLang()) "تم تحرير ${StorageHelper.formatBytes(freed)}" else "Freed ${StorageHelper.formatBytes(freed)}")
    }

    // Queue & History actions
    fun cancelTask(id: String) = app.queueCoordinator.cancelTask(id)
    fun retryTask(id: String) = app.queueCoordinator.retryTask(id)
    fun clearCompletedTasks() = app.queueCoordinator.clearCompletedTasks()
    fun removeHistoryItem(id: String) = app.queueCoordinator.removeHistoryItem(id)
    fun clearHistory() = app.queueCoordinator.clearHistory()

    // Settings actions
    fun setTheme(theme: AppTheme) = app.queueCoordinator.updateSettings { it.copy(theme = theme) }
    fun cycleTheme() {
        val next = when (settings.value.theme) {
            AppTheme.OBSIDIAN -> AppTheme.MIDNIGHT
            AppTheme.MIDNIGHT -> AppTheme.SNOW
            AppTheme.SNOW -> if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) AppTheme.DYNAMIC else AppTheme.OBSIDIAN
            AppTheme.DYNAMIC -> AppTheme.OBSIDIAN
        }
        setTheme(next)
    }
    fun setLanguage(lang: AppLanguage) = app.queueCoordinator.updateSettings { it.copy(language = lang) }
    fun setDefaultQuality(q: QualityPreset) {
        app.queueCoordinator.updateSettings { it.copy(defaultQuality = q) }
        _homeState.update { it.copy(selectedQuality = q) }
    }
    fun setDefaultSponsorBlock(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(sponsorBlock = v) }
        _homeState.update { it.copy(sponsorBlock = v) }
    }
    fun setDefaultEmbedSubs(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(embedSubtitles = v) }
        _homeState.update { it.copy(embedSubtitles = v) }
    }
    fun setDataSaverOnCellular(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(dataSaverOnCellular = v) }
    }
    fun setWifiOnlyDownloads(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(wifiOnlyDownloads = v) }
    }
    fun setMaxConcurrentDownloads(count: Int) {
        app.queueCoordinator.updateSettings { it.copy(maxConcurrentDownloads = count.coerceIn(1, 2)) }
    }
    fun dismissQuickShareTip() {
        app.queueCoordinator.updateSettings { it.copy(hasSeenQuickShareTip = true) }
    }
    fun setUseNightlyChannel(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(useNightlyChannel = v) }
    }
    fun saveCookies(cookies: String) {
        app.queueCoordinator.updateSettings { it.copy(cookiesContent = cookies.trim()) }
        showToast(if (isArLang()) "تم الحفظ ✓" else "Saved ✓")
    }

    private fun extractComparableUrlKey(url: String): String {
        val clean = url.trim().lowercase().removeSuffix("/")
        val ytWatch = Regex("[?&]v=([a-z0-9_-]{8,16})").find(clean)?.groupValues?.getOrNull(1)
        if (ytWatch != null) return "yt:$ytWatch"
        val ytShort = Regex("(?:youtu\\.be/|/shorts/)([a-z0-9_-]{8,16})").find(clean)?.groupValues?.getOrNull(1)
        if (ytShort != null) return "yt:$ytShort"
        return clean.substringBefore('?')
    }

    fun findDuplicateHistoryItem(rawUrl: String): HistoryItem? {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) return null
        val targetKey = extractComparableUrlKey(trimmed)
        return history.value.firstOrNull { item ->
            item.sourceUrl.startsWith("http", true) && extractComparableUrlKey(item.sourceUrl) == targetKey
        }
    }

    fun importUrlsFromTxtUri(uri: Uri) {
        viewModelScope.launch {
            val ar = isArLang()
            try {
                val urls = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        reader.lineSequence()
                            .map { it.trim() }
                            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
                            .distinct()
                            .take(100)
                            .toList()
                    }.orEmpty()
                }
                if (urls.isEmpty()) {
                    showToast(if (ar) "لم يتم العثور على روابط في الملف" else "No valid links found in file")
                } else {
                    updateUrlInput(urls.joinToString("\n"))
                    showToast(if (ar) "تم استيراد ${urls.size} رابط ✓" else "Imported ${urls.size} link(s) ✓")
                }
            } catch (e: Exception) {
                showToast(if (ar) "تعذر قراءة الملف" else "Could not read file")
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ar = isArLang()
            try {
                val payload = app.settingsRepository.exportBackupJson(settings.value, history.value)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Cannot open output stream")
                }
                showToast(if (ar) "تم تصدير النسخة الاحتياطية ✓" else "Backup exported ✓")
            } catch (e: Exception) {
                showToast(if (ar) "تعذر تصدير النسخة الاحتياطية" else "Backup export failed")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val ar = isArLang()
            try {
                val raw = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Cannot read backup file")
                }
                val backup = app.settingsRepository.importBackupJson(raw)
                app.queueCoordinator.restoreBackup(backup)
                showToast(if (ar) "تم استعادة الإعدادات و${backup.history.size} عنصر من السجل ✓" else "Restored settings & ${backup.history.size} history item(s) ✓")
            } catch (e: Exception) {
                showToast(if (ar) "ملف النسخة الاحتياطية غير صالح" else "Invalid backup file")
            }
        }
    }

    fun checkForAppUpdate() {
        if (_updateState.value.checking) return
        viewModelScope.launch {
            _updateState.value = AppUpdateUiState(checking = true)
            try {
                val info = AppUpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
                _updateState.value = AppUpdateUiState(checking = false, info = info)
            } catch (e: Exception) {
                _updateState.value = AppUpdateUiState(
                    checking = false,
                    error = e.message?.take(180) ?: "Failed to check updates"
                )
            }
        }
    }

    fun updateYtDlpEngine() {
        if (hasActiveDownloads()) {
            showToast(if (isArLang()) "انتظر انتهاء التحميلات الحالية قبل التحديث" else "Wait for active downloads to finish first")
            return
        }
        viewModelScope.launch {
            val msg = app.engineManager.updateYtDlp(useNightly = settings.value.useNightlyChannel)
            app.queueCoordinator.updateSettings { it.copy(lastYtDlpAutoUpdateMs = System.currentTimeMillis()) }
            showToast(msg)
        }
    }

    fun reinitializeEngine() {
        viewModelScope.launch {
            app.engineManager.initialize()
        }
    }

    // =========================================================================
    // Media Tools Studio (All 6 Utilities — Localized, Cancelable, Zero-Copy)
    // =========================================================================

    private fun isArLang(): Boolean = settings.value.language == AppLanguage.ARABIC

    fun clearStudioResult() {
        _studioState.update { st ->
            if (st.busy) {
                st.copy(error = null)
            } else {
                st.copy(error = null, progress = -1f, statusText = "", lastSavedFile = null, lastOriginalBytes = 0L)
            }
        }
    }

    fun pickConverterFile(uri: Uri) {
        val name = StorageHelper.queryDisplayName(app, uri) ?: "Selected Media"
        _studioState.update {
            it.copy(
                converterUri = uri,
                converterFileName = name,
                converterMeta = null,
                error = null,
                lastSavedFile = null,
                lastOriginalBytes = 0L
            )
        }
        viewModelScope.launch {
            val meta = app.ffmpegStudioService.quickInspectUri(uri)
            _studioState.update { st ->
                if (st.converterUri != uri) return@update st
                val safeOp = if (!meta.hasVideo && st.converterOperation.requiresVideo) {
                    StudioOperation.TO_MP3
                } else {
                    st.converterOperation
                }
                val fileMb = meta.sizeBytes / (1024.0 * 1024.0)
                val currentTarget = st.targetMbInput.toDoubleOrNull() ?: 16.0
                val smartTarget = if (meta.sizeBytes > 0L && fileMb > 1.5 && fileMb <= currentTarget) {
                    kotlin.math.max(1, (fileMb * 0.5).toInt()).toString()
                } else {
                    st.targetMbInput
                }
                st.copy(converterMeta = meta, converterOperation = safeOp, targetMbInput = smartTarget)
            }
        }
    }

    fun setConverterOperation(op: StudioOperation) = _studioState.update { it.copy(converterOperation = op, error = null) }
    fun setTargetMb(v: String) = _studioState.update { it.copy(targetMbInput = v.filter { c -> c.isDigit() || c == '.' }) }
    fun setTrimStart(v: String) = _studioState.update { it.copy(trimStartInput = v, error = null) }
    fun setTrimEnd(v: String) = _studioState.update { it.copy(trimEndInput = v, error = null) }

    private fun hasActiveDownloads(): Boolean =
        tasks.value.any {
            it.status == com.itsmhmod.nazzel.data.DownloadStatus.QUEUED ||
                it.status == com.itsmhmod.nazzel.data.DownloadStatus.DOWNLOADING ||
                it.status == com.itsmhmod.nazzel.data.DownloadStatus.POST_PROCESSING
        }

    fun cancelStudioOperation() {
        studioJob?.cancel()
        studioJob = null
        app.ffmpegStudioService.cancelActiveProcess()
        app.ytDlpService.cancel("studio_transcript")
        com.itsmhmod.nazzel.service.DownloadForegroundService.stopStudio(app, hasActiveDownloads())
        val msg = if (isArLang()) "تم إلغاء العملية" else "Operation canceled"
        _studioState.update { it.copy(busy = false, busyToolId = null, progress = -1f, statusText = "", error = null) }
        showToast(msg)
    }

    fun runFfmpegConverter() {
        val st = _studioState.value
        val uri = st.converterUri ?: return
        val ar = isArLang()
        val opTitle = if (ar) st.converterOperation.titleAr else st.converterOperation.titleEn
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "CONVERTER",
                    progress = -1f,
                    error = null,
                    lastSavedFile = null,
                    lastOriginalBytes = 0L,
                    statusText = if (ar) "جاري تجهيز الملف..." else "Preparing file..."
                )
            }
            com.itsmhmod.nazzel.service.DownloadForegroundService.startStudio(app, opTitle, st.converterFileName)
            var lastNotifMs = 0L
            try {
                val res = app.ffmpegStudioService.runOperation(
                    inputUri = uri,
                    operation = st.converterOperation,
                    targetSizeMb = st.targetMbInput.toDoubleOrNull() ?: 16.0,
                    startTime = st.trimStartInput,
                    endTime = st.trimEndInput,
                    isArabic = ar
                ) { pct, status ->
                    _studioState.update { it.copy(progress = pct, statusText = status) }
                    val now = System.currentTimeMillis()
                    if (now - lastNotifMs >= 600L) {
                        lastNotifMs = now
                        val pInt = if (pct >= 0f) (pct * 100f).toInt().coerceIn(0, 100) else -1
                        com.itsmhmod.nazzel.service.DownloadForegroundService.updateStudioProgress(app, opTitle, status, pInt)
                    }
                }
                app.queueCoordinator.recordSavedFileToHistory(
                    title = res.savedFile.fileName,
                    sourceUrl = "Offline Studio",
                    thumbnail = null,
                    formatLabel = if (ar) st.converterOperation.titleAr else st.converterOperation.titleEn,
                    saved = res.savedFile,
                    isStudio = true
                )
                com.itsmhmod.nazzel.service.DownloadForegroundService.notifyCompleted(app, res.savedFile.fileName, res.savedFile.displayPath)
                _studioState.update {
                    it.copy(
                        busy = false,
                        busyToolId = null,
                        progress = 1f,
                        lastSavedFile = res.savedFile,
                        lastOriginalBytes = res.originalSizeBytes,
                        statusText = res.savedFile.displayPath
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, progress = -1f, error = e.message?.take(260) ?: "Processing failed") }
            } finally {
                com.itsmhmod.nazzel.service.DownloadForegroundService.stopStudio(app, hasActiveDownloads())
            }
        }
    }

    // Tool 2: Video Merger
    fun appendMergeFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newNames = uris.map { StorageHelper.queryDisplayName(app, it) ?: "Video" }
        val placeholders = newNames.map { com.itsmhmod.nazzel.data.QuickMediaMeta(it, 0L, null) }
        val startIdx = _studioState.value.mergeUris.size
        _studioState.update {
            it.copy(
                mergeUris = it.mergeUris + uris,
                mergeNames = it.mergeNames + newNames,
                mergeMetas = it.mergeMetas + placeholders,
                error = null,
                lastSavedFile = null
            )
        }
        viewModelScope.launch {
            uris.forEachIndexed { offset, uri ->
                val meta = app.ffmpegStudioService.quickInspectUri(uri)
                _studioState.update { st ->
                    val idx = startIdx + offset
                    if (idx !in st.mergeUris.indices || st.mergeUris[idx] != uri) return@update st
                    val updated = st.mergeMetas.toMutableList()
                    if (idx in updated.indices) updated[idx] = meta
                    st.copy(mergeMetas = updated)
                }
            }
        }
    }

    fun removeMergeFile(index: Int) {
        _studioState.update { st ->
            if (index !in st.mergeUris.indices) return@update st
            st.copy(
                mergeUris = st.mergeUris.filterIndexed { i, _ -> i != index },
                mergeNames = st.mergeNames.filterIndexed { i, _ -> i != index },
                mergeMetas = st.mergeMetas.filterIndexed { i, _ -> i != index }
            )
        }
    }

    fun clearMergeFiles() {
        _studioState.update { it.copy(mergeUris = emptyList(), mergeNames = emptyList(), mergeMetas = emptyList(), error = null, lastSavedFile = null) }
    }

    fun moveMergeFile(from: Int, to: Int) {
        _studioState.update { st ->
            if (from !in st.mergeUris.indices || to !in st.mergeUris.indices || from == to) return@update st
            val u = st.mergeUris.toMutableList()
            val n = st.mergeNames.toMutableList()
            val m = st.mergeMetas.toMutableList()
            u.add(to, u.removeAt(from))
            n.add(to, n.removeAt(from))
            if (from in m.indices && to in m.indices) m.add(to, m.removeAt(from))
            st.copy(mergeUris = u, mergeNames = n, mergeMetas = m)
        }
    }

    fun runLosslessMerge() {
        val uris = _studioState.value.mergeUris
        if (uris.size < 2) return
        val ar = isArLang()
        val title = if (ar) "دمج الفيديوهات" else "Merging Videos"
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "MERGER",
                    progress = -1f,
                    error = null,
                    lastSavedFile = null,
                    lastOriginalBytes = 0L,
                    statusText = if (ar) "جاري تجهيز المقاطع..." else "Preparing clips..."
                )
            }
            com.itsmhmod.nazzel.service.DownloadForegroundService.startStudio(app, title, "${uris.size} clips")
            var lastNotifMs = 0L
            try {
                val res = app.ffmpegStudioService.mergeVideos(uris, isArabic = ar) { pct, status ->
                    _studioState.update { it.copy(progress = pct, statusText = status) }
                    val now = System.currentTimeMillis()
                    if (now - lastNotifMs >= 600L) {
                        lastNotifMs = now
                        val pInt = if (pct >= 0f) (pct * 100f).toInt().coerceIn(0, 100) else -1
                        com.itsmhmod.nazzel.service.DownloadForegroundService.updateStudioProgress(app, title, status, pInt)
                    }
                }
                app.queueCoordinator.recordSavedFileToHistory(
                    title = res.savedFile.fileName,
                    sourceUrl = "Offline Merger",
                    thumbnail = null,
                    formatLabel = if (ar) "فيديو مدمج" else "Merged MP4",
                    saved = res.savedFile,
                    isStudio = true
                )
                com.itsmhmod.nazzel.service.DownloadForegroundService.notifyCompleted(app, res.savedFile.fileName, res.savedFile.displayPath)
                _studioState.update {
                    it.copy(
                        busy = false,
                        busyToolId = null,
                        progress = 1f,
                        lastSavedFile = res.savedFile,
                        lastOriginalBytes = 0L,
                        statusText = res.savedFile.displayPath
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, progress = -1f, error = e.message?.take(260) ?: "Merge failed") }
            } finally {
                com.itsmhmod.nazzel.service.DownloadForegroundService.stopStudio(app, hasActiveDownloads())
            }
        }
    }

    // Tool 3: Playlist Calculator
    fun updateCalcUrl(v: String) = _studioState.update { it.copy(calcUrl = v, calcResult = null, error = null) }
    fun updateCalcFrom(v: String) = _studioState.update { it.copy(calcFrom = v.filter { c -> c.isDigit() }) }
    fun updateCalcTo(v: String) = _studioState.update { it.copy(calcTo = v.filter { c -> c.isDigit() }) }
    fun updateCalcDaily(v: String) = _studioState.update { it.copy(calcDailyMinutes = v.filter { c -> c.isDigit() }) }

    fun openPlaylistInDownloader(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        updateUrlInput(clean)
        _selectedTab.value = 0
        analyzeCurrentUrl()
    }

    fun runPlaylistCalculator() {
        val st = _studioState.value
        if (st.calcUrl.isBlank()) return
        val ar = isArLang()
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "PLAYLIST_CALC",
                    progress = -1f,
                    error = null,
                    calcResult = null,
                    statusText = if (ar) "جاري قراءة القائمة وحساب الوقت..." else "Reading playlist & calculating..."
                )
            }
            try {
                val res = app.ytDlpService.calculatePlaylist(
                    url = st.calcUrl,
                    fromIndex = st.calcFrom.toIntOrNull(),
                    toIndex = st.calcTo.toIntOrNull(),
                    dailyMinutes = st.calcDailyMinutes.toIntOrNull(),
                    cookiesContent = settings.value.cookiesContent
                )
                _studioState.update { it.copy(busy = false, busyToolId = null, calcResult = res, statusText = "") }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, error = e.message?.take(220) ?: "Calculation failed") }
            }
        }
    }

    // Tool 4: Transcript Extractor
    fun updateTranscriptUrl(v: String) = _studioState.update { it.copy(transcriptUrl = v, transcriptResult = null, error = null) }
    fun updateTranscriptLang(v: String) = _studioState.update { it.copy(transcriptLang = v) }

    fun runTranscriptExtractor() {
        val url = _studioState.value.transcriptUrl.trim()
        if (url.isBlank()) return
        val ar = isArLang()
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "TRANSCRIPT",
                    progress = -1f,
                    error = null,
                    transcriptResult = null,
                    statusText = if (ar) "جاري استخراج النص والترجمة..." else "Extracting transcript..."
                )
            }
            try {
                val res = app.ytDlpService.extractTranscript(
                    url = url,
                    langPreference = _studioState.value.transcriptLang,
                    cookiesContent = settings.value.cookiesContent,
                    processId = "studio_transcript"
                )
                _studioState.update { it.copy(busy = false, busyToolId = null, transcriptResult = res, statusText = "") }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, error = e.message?.take(220) ?: "Transcript extraction failed") }
            }
        }
    }

    fun saveTranscriptFile(asSrt: Boolean) {
        val res = _studioState.value.transcriptResult ?: return
        val ar = isArLang()
        viewModelScope.launch {
            try {
                val ext = if (asSrt) "srt" else "txt"
                val content = if (asSrt) res.rawSrt else res.cleanText
                val saved = StorageHelper.saveTextToPublicDownloads(
                    app,
                    content,
                    "${StorageHelper.sanitizeFileName(res.title, "transcript")}.$ext"
                )
                app.queueCoordinator.recordSavedFileToHistory(
                    title = saved.fileName,
                    sourceUrl = _studioState.value.transcriptUrl,
                    thumbnail = null,
                    formatLabel = ext.uppercase(),
                    saved = saved,
                    isStudio = true
                )
                _studioState.update { it.copy(lastSavedFile = saved, lastOriginalBytes = 0L) }
                showToast(if (ar) "تم الحفظ في ${saved.displayPath}" else "Saved to ${saved.displayPath}")
            } catch (e: Exception) {
                showToast(e.message ?: if (ar) "تعذر حفظ الملف" else "Save failed")
            }
        }
    }

    // Tool 5: HD Cover Grabber
    fun updateCoverUrlInput(v: String) = _studioState.update {
        it.copy(coverUrlInput = v, coverImageUrl = null, coverTitle = "", lastSavedFile = null, error = null)
    }

    fun fetchHdCover() {
        val url = _studioState.value.coverUrlInput.trim()
        if (url.isBlank()) return
        val ar = isArLang()
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "COVER",
                    progress = -1f,
                    error = null,
                    coverImageUrl = null,
                    lastSavedFile = null,
                    statusText = if (ar) "جاري جلب أعلى دقة للغلاف..." else "Fetching HD cover..."
                )
            }
            try {
                val info = app.ytDlpService.analyzeUrl(url, settings.value.cookiesContent)
                val rawThumb = info.thumbnail ?: throw IllegalStateException("No cover thumbnail found")
                val bestThumb = app.ytDlpService.upgradeCoverUrlIfYouTube(rawThumb, info.id, url)
                _studioState.update { it.copy(busy = false, busyToolId = null, coverTitle = info.title, coverImageUrl = bestThumb, statusText = "") }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, error = e.message?.take(220) ?: "Failed to fetch cover") }
            }
        }
    }

    fun saveHdCover() {
        val imgUrl = _studioState.value.coverImageUrl ?: return
        val title = _studioState.value.coverTitle
        val ar = isArLang()
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "COVER",
                    error = null,
                    statusText = if (ar) "جاري حفظ الصورة في المعرض..." else "Saving cover to gallery..."
                )
            }
            try {
                val saved = app.ytDlpService.downloadCoverImage(imgUrl, title)
                app.queueCoordinator.recordSavedFileToHistory(
                    title = saved.fileName,
                    sourceUrl = _studioState.value.coverUrlInput,
                    thumbnail = imgUrl,
                    formatLabel = if (ar) "صورة غلاف HD" else "HD Cover",
                    saved = saved,
                    isStudio = true
                )
                _studioState.update { it.copy(busy = false, busyToolId = null, lastSavedFile = saved, lastOriginalBytes = 0L, statusText = "") }
                showToast(if (ar) "تم الحفظ في المعرض ✓" else "Saved to Gallery ✓")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, error = e.message ?: "Cover save failed") }
            }
        }
    }

    // Tool 6: Instant File Inspector (Zero-Copy)
    fun runFfprobeOnUri(uri: Uri) {
        val ar = isArLang()
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            _studioState.update {
                it.copy(
                    busy = true,
                    busyToolId = "FFPROBE",
                    progress = -1f,
                    error = null,
                    probeUri = uri,
                    probeResult = null,
                    statusText = if (ar) "جاري فحص تفاصيل الملف..." else "Inspecting file..."
                )
            }
            try {
                val res = app.ffmpegStudioService.probeUri(uri)
                _studioState.update { it.copy(busy = false, busyToolId = null, probeResult = res, statusText = "") }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, busyToolId = null, error = e.message?.take(240) ?: "Inspect failed") }
            }
        }
    }

    fun sendProbedFileToWhatsAppConverter() {
        val uri = _studioState.value.probeUri ?: return
        pickConverterFile(uri)
        setConverterOperation(StudioOperation.TO_MP4)
    }
}
