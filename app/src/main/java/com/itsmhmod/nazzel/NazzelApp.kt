package com.itsmhmod.nazzel

import android.app.Application
import com.itsmhmod.nazzel.data.SettingsRepository
import com.itsmhmod.nazzel.engine.EngineManager
import com.itsmhmod.nazzel.engine.FfmpegStudioService
import com.itsmhmod.nazzel.engine.YtDlpService
import com.itsmhmod.nazzel.service.DownloadQueueCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NazzelApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var engineManager: EngineManager
        private set
    lateinit var ytDlpService: YtDlpService
        private set
    lateinit var ffmpegStudioService: FfmpegStudioService
        private set
    lateinit var queueCoordinator: DownloadQueueCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        com.itsmhmod.nazzel.engine.DiagnosticLogger.install(this)
        settingsRepository = SettingsRepository(this)
        engineManager = EngineManager(this)
        ytDlpService = YtDlpService(this, engineManager)
        ffmpegStudioService = FfmpegStudioService(this, engineManager)
        queueCoordinator = DownloadQueueCoordinator(this, ytDlpService, settingsRepository)

        // Warm up yt-dlp, FFmpeg, and Aria2c in parallel, then silently ensure yt-dlp is fresh
        appScope.launch {
            if (engineManager.initialize()) {
                val cfg = queueCoordinator.settings.value
                val now = System.currentTimeMillis()
                val dayMs = 24L * 60L * 60L * 1000L
                val bundledOld = engineManager.state.value.ytDlpVersion.startsWith("2025.")
                if (bundledOld || (now - cfg.lastYtDlpAutoUpdateMs) > dayMs) {
                    engineManager.updateYtDlp(useNightly = cfg.useNightlyChannel)
                    queueCoordinator.updateSettings { it.copy(lastYtDlpAutoUpdateMs = System.currentTimeMillis()) }
                }
            }
        }
    }
}
