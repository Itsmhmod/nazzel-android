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
import com.itsmhmod.nazzel.engine.SavedPublicFile
import com.itsmhmod.nazzel.engine.StorageHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val urlInput: String = "",
    val analyzing: Boolean = false,
    val analyzeError: String? = null,
    val mediaInfo: MediaInfo? = null,
    val selectedQuality: QualityPreset = QualityPreset.Q1080,
    val selectedFormatId: String? = null,
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val useAria2c: Boolean = false,
    val numberedFolders: Boolean = true,
    // Playlist Manager controls
    val playlistSearch: String = "",
    val rangeFrom: String = "1",
    val rangeTo: String = "",
    val reversedOrder: Boolean = false,
    val selectedEntryIds: Set<String> = emptySet()
)

data class StudioUiState(
    val busy: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val lastSavedFile: SavedPublicFile? = null,
    // Tool 1: Converter
    val converterUri: Uri? = null,
    val converterFileName: String = "",
    val converterOperation: StudioOperation = StudioOperation.TARGET_SIZE,
    val targetMbInput: String = "16",
    val trimStartInput: String = "",
    val trimEndInput: String = "",
    // Tool 2: Merger
    val mergeUris: List<Uri> = emptyList(),
    val mergeNames: List<String> = emptyList(),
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
    // Tool 6: FFprobe
    val probeResult: FfprobeResult? = null
)

class NazzelViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NazzelApp

    val engineState: StateFlow<EngineState> = app.engineManager.state
    val settings: StateFlow<AppSettings> = app.queueCoordinator.settings
    val tasks: StateFlow<List<DownloadTask>> = app.queueCoordinator.tasks
    val history: StateFlow<List<HistoryItem>> = app.queueCoordinator.history

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _homeState = MutableStateFlow(
        with(app.queueCoordinator.settings.value) {
            HomeUiState(
                selectedQuality = defaultQuality,
                sponsorBlock = sponsorBlock,
                embedSubtitles = embedSubtitles,
                splitChapters = splitChapters,
                useAria2c = useAria2c,
                numberedFolders = numberedPlaylistFolders
            )
        }
    )
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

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
     * Handles incoming Android Share Sheet text (extracts first http/https URL and auto-analyzes).
     */
    fun handleSharedText(sharedText: String) {
        val urlRegex = Regex("https?://\\S+")
        val extracted = urlRegex.find(sharedText)?.value?.trimEnd('.', ',', ')', ']', '"', '\'')
            ?: sharedText.trim()
        if (extracted.isBlank()) return
        _selectedTab.value = 0
        _homeState.update { it.copy(urlInput = extracted, analyzeError = null) }
        analyzeCurrentUrl()
    }

    fun updateUrlInput(value: String) {
        _homeState.update { it.copy(urlInput = value, analyzeError = null) }
    }

    fun selectQuality(preset: QualityPreset) {
        _homeState.update { it.copy(selectedQuality = preset, selectedFormatId = null) }
    }

    fun selectSpecificFormat(formatId: String?) {
        _homeState.update { it.copy(selectedFormatId = formatId) }
    }

    fun toggleSponsorBlock(v: Boolean) = _homeState.update { it.copy(sponsorBlock = v) }
    fun toggleEmbedSubtitles(v: Boolean) = _homeState.update { it.copy(embedSubtitles = v) }
    fun toggleSplitChapters(v: Boolean) = _homeState.update { it.copy(splitChapters = v) }
    fun toggleUseAria2c(v: Boolean) = _homeState.update { it.copy(useAria2c = v) }
    fun toggleNumberedFolders(v: Boolean) = _homeState.update { it.copy(numberedFolders = v) }

    fun analyzeCurrentUrl() {
        val url = _homeState.value.urlInput.trim()
        if (url.isBlank()) return
        viewModelScope.launch {
            _homeState.update { it.copy(analyzing = true, analyzeError = null) }
            try {
                val info = app.ytDlpService.analyzeUrl(url, settings.value.cookiesContent)
                val allIds = info.playlistEntries.map { it.id }.toSet()
                _homeState.update {
                    it.copy(
                        analyzing = false,
                        mediaInfo = info,
                        selectedFormatId = null,
                        playlistSearch = "",
                        rangeFrom = "1",
                        rangeTo = if (info.isPlaylist) info.playlistEntries.size.toString() else "",
                        reversedOrder = false,
                        selectedEntryIds = allIds
                    )
                }
            } catch (e: Exception) {
                _homeState.update {
                    it.copy(
                        analyzing = false,
                        analyzeError = com.itsmhmod.nazzel.engine.YtDlpService.extractCleanError(e.message)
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

    /**
     * Quick download directly from URL input without waiting for analyze first.
     */
    fun quickDownloadCurrentUrl() {
        val state = _homeState.value
        val url = state.urlInput.trim()
        if (url.isBlank()) return
        val info = state.mediaInfo
        if (info != null && info.url == url) {
            enqueueAnalyzedMedia()
            return
        }
        val cfg = DownloadRequestConfig(
            url = url,
            title = url.substringAfter("://").take(50),
            thumbnail = null,
            qualityPreset = state.selectedQuality,
            specificFormatId = null,
            sponsorBlock = state.sponsorBlock,
            embedSubtitles = state.embedSubtitles,
            splitChapters = state.splitChapters,
            useAria2c = state.useAria2c
        )
        app.queueCoordinator.enqueue(listOf(cfg))
        _selectedTab.value = 1
    }

    fun enqueueAnalyzedMedia() {
        val state = _homeState.value
        val info = state.mediaInfo ?: return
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
                    qualityPreset = state.selectedQuality,
                    specificFormatId = null,
                    sponsorBlock = state.sponsorBlock,
                    embedSubtitles = state.embedSubtitles,
                    splitChapters = state.splitChapters,
                    useAria2c = state.useAria2c,
                    subfolderName = folderName,
                    filenamePrefix = numPrefix
                )
            }
            app.queueCoordinator.enqueue(configs)
        } else {
            val chosenFmt = info.formats.firstOrNull { it.formatId == state.selectedFormatId }
            val cfg = DownloadRequestConfig(
                url = info.url,
                title = info.title,
                thumbnail = info.thumbnail,
                qualityPreset = state.selectedQuality,
                specificFormatId = state.selectedFormatId,
                specificFormatIsAudioOnly = chosenFmt?.isAudioOnly == true,
                sponsorBlock = state.sponsorBlock,
                embedSubtitles = state.embedSubtitles,
                splitChapters = state.splitChapters,
                useAria2c = state.useAria2c
            )
            app.queueCoordinator.enqueue(listOf(cfg))
        }
        _selectedTab.value = 1
    }

    fun getCacheSizeText(): String = StorageHelper.formatBytes(StorageHelper.calculateTempCacheBytes(app))

    fun clearTempCache() {
        val freed = StorageHelper.clearTempCache(app)
        showToast("Freed ${StorageHelper.formatBytes(freed)}")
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
            AppTheme.SNOW -> AppTheme.OBSIDIAN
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
    fun setDefaultAria2c(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(useAria2c = v) }
        _homeState.update { it.copy(useAria2c = v) }
    }
    fun setUseNightlyChannel(v: Boolean) {
        app.queueCoordinator.updateSettings { it.copy(useNightlyChannel = v) }
    }
    fun saveCookies(cookies: String) {
        app.queueCoordinator.updateSettings { it.copy(cookiesContent = cookies.trim()) }
        showToast("Cookies saved")
    }

    fun updateYtDlpEngine() {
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
    // Media Tools Studio (All 6 Offline & Local Utilities)
    // =========================================================================

    fun clearStudioResult() {
        _studioState.update { it.copy(error = null, statusText = "", lastSavedFile = null) }
    }

    fun pickConverterFile(uri: Uri) {
        val name = StorageHelper.queryDisplayName(app, uri) ?: "Selected Media"
        _studioState.update { it.copy(converterUri = uri, converterFileName = name, error = null, lastSavedFile = null) }
    }

    fun setConverterOperation(op: StudioOperation) = _studioState.update { it.copy(converterOperation = op) }
    fun setTargetMb(v: String) = _studioState.update { it.copy(targetMbInput = v.filter { c -> c.isDigit() || c == '.' }) }
    fun setTrimStart(v: String) = _studioState.update { it.copy(trimStartInput = v) }
    fun setTrimEnd(v: String) = _studioState.update { it.copy(trimEndInput = v) }

    fun runFfmpegConverter() {
        val st = _studioState.value
        val uri = st.converterUri ?: return
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, lastSavedFile = null, statusText = "Starting FFmpeg...") }
            try {
                val saved = app.ffmpegStudioService.runOperation(
                    inputUri = uri,
                    operation = st.converterOperation,
                    targetSizeMb = st.targetMbInput.toDoubleOrNull() ?: 16.0,
                    startTime = st.trimStartInput,
                    endTime = st.trimEndInput
                ) { status ->
                    _studioState.update { it.copy(statusText = status) }
                }
                app.queueCoordinator.recordSavedFileToHistory(
                    title = saved.fileName,
                    sourceUrl = "Offline Studio",
                    thumbnail = null,
                    formatLabel = st.converterOperation.titleEn,
                    saved = saved,
                    isStudio = true
                )
                _studioState.update { it.copy(busy = false, lastSavedFile = saved, statusText = saved.displayPath) }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(260) ?: "FFmpeg failed") }
            }
        }
    }

    // Tool 2: Lossless Merger
    fun pickMergeFiles(uris: List<Uri>) {
        val names = uris.map { StorageHelper.queryDisplayName(app, it) ?: "Video" }
        _studioState.update { it.copy(mergeUris = uris, mergeNames = names, error = null, lastSavedFile = null) }
    }

    fun runLosslessMerge() {
        val uris = _studioState.value.mergeUris
        if (uris.size < 2) return
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, lastSavedFile = null, statusText = "Merging...") }
            try {
                val saved = app.ffmpegStudioService.mergeVideos(uris) { status ->
                    _studioState.update { it.copy(statusText = status) }
                }
                app.queueCoordinator.recordSavedFileToHistory(
                    title = saved.fileName,
                    sourceUrl = "Offline Merger",
                    thumbnail = null,
                    formatLabel = "Merged MP4",
                    saved = saved,
                    isStudio = true
                )
                _studioState.update { it.copy(busy = false, lastSavedFile = saved, statusText = saved.displayPath) }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(260) ?: "Merge failed") }
            }
        }
    }

    // Tool 3: Playlist Calculator
    fun updateCalcUrl(v: String) = _studioState.update { it.copy(calcUrl = v) }
    fun updateCalcFrom(v: String) = _studioState.update { it.copy(calcFrom = v.filter { c -> c.isDigit() }) }
    fun updateCalcTo(v: String) = _studioState.update { it.copy(calcTo = v.filter { c -> c.isDigit() }) }
    fun updateCalcDaily(v: String) = _studioState.update { it.copy(calcDailyMinutes = v.filter { c -> c.isDigit() }) }

    fun runPlaylistCalculator() {
        val st = _studioState.value
        if (st.calcUrl.isBlank()) return
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, calcResult = null, statusText = "Calculating playlist...") }
            try {
                val res = app.ytDlpService.calculatePlaylist(
                    url = st.calcUrl,
                    fromIndex = st.calcFrom.toIntOrNull(),
                    toIndex = st.calcTo.toIntOrNull(),
                    dailyMinutes = st.calcDailyMinutes.toIntOrNull(),
                    cookiesContent = settings.value.cookiesContent
                )
                _studioState.update { it.copy(busy = false, calcResult = res, statusText = "") }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(220) ?: "Calculation failed") }
            }
        }
    }

    // Tool 4: Transcript Extractor
    fun updateTranscriptUrl(v: String) = _studioState.update { it.copy(transcriptUrl = v) }

    fun runTranscriptExtractor() {
        val url = _studioState.value.transcriptUrl.trim()
        if (url.isBlank()) return
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, transcriptResult = null, statusText = "Extracting subtitles...") }
            try {
                val res = app.ytDlpService.extractTranscript(url, _studioState.value.transcriptLang, settings.value.cookiesContent)
                _studioState.update { it.copy(busy = false, transcriptResult = res, statusText = "") }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(220) ?: "Transcript extraction failed") }
            }
        }
    }

    fun saveTranscriptFile(asSrt: Boolean) {
        val res = _studioState.value.transcriptResult ?: return
        viewModelScope.launch {
            try {
                val ext = if (asSrt) "srt" else "txt"
                val content = if (asSrt) res.rawSrt else res.cleanText
                val saved = StorageHelper.saveTextToPublicDownloads(
                    app,
                    content,
                    "${StorageHelper.sanitizeFileName(res.title, "transcript")}.$ext"
                )
                _studioState.update { it.copy(lastSavedFile = saved) }
                showToast("Saved: ${saved.displayPath}")
            } catch (e: Exception) {
                showToast(e.message ?: "Save failed")
            }
        }
    }

    // Tool 5: HD Cover Grabber
    fun updateCoverUrlInput(v: String) = _studioState.update { it.copy(coverUrlInput = v) }

    fun fetchHdCover() {
        val url = _studioState.value.coverUrlInput.trim()
        if (url.isBlank()) return
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, coverImageUrl = null, lastSavedFile = null) }
            try {
                val info = app.ytDlpService.analyzeUrl(url, settings.value.cookiesContent)
                val thumb = info.thumbnail ?: throw IllegalStateException("No cover thumbnail found")
                _studioState.update { it.copy(busy = false, coverTitle = info.title, coverImageUrl = thumb) }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(220) ?: "Failed to fetch cover") }
            }
        }
    }

    fun saveHdCover() {
        val imgUrl = _studioState.value.coverImageUrl ?: return
        val title = _studioState.value.coverTitle
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null) }
            try {
                val saved = app.ytDlpService.downloadCoverImage(imgUrl, title)
                app.queueCoordinator.recordSavedFileToHistory(
                    title = saved.fileName,
                    sourceUrl = _studioState.value.coverUrlInput,
                    thumbnail = imgUrl,
                    formatLabel = "HD Cover",
                    saved = saved,
                    isStudio = true
                )
                _studioState.update { it.copy(busy = false, lastSavedFile = saved) }
                showToast("Saved to ${saved.displayPath}")
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message ?: "Cover save failed") }
            }
        }
    }

    // Tool 6: FFprobe Media Inspector
    fun runFfprobeOnUri(uri: Uri) {
        viewModelScope.launch {
            _studioState.update { it.copy(busy = true, error = null, probeResult = null, statusText = "Probing file...") }
            try {
                val res = app.ffmpegStudioService.probeUri(uri)
                _studioState.update { it.copy(busy = false, probeResult = res, statusText = "") }
            } catch (e: Exception) {
                _studioState.update { it.copy(busy = false, error = e.message?.take(240) ?: "FFprobe failed") }
            }
        }
    }
}
