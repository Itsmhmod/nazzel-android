package com.itsmhmod.nazzel.engine

import android.content.Context
import com.itsmhmod.nazzel.data.EngineState
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class EngineManager(private val appContext: Context) {

    private val initMutex = Mutex()
    private val updateMutex = Mutex()
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    suspend fun initialize(): Boolean = initMutex.withLock {
        if (_state.value.initialized) return true
        _state.update { it.copy(initializing = true, error = null) }

        return withContext(Dispatchers.IO) {
            try {
                // Parallelize independent native package extraction for faster cold start
                coroutineScope {
                    val ytJob = async { YoutubeDL.getInstance().init(appContext) }
                    val ffJob = async {
                        runCatching {
                            FFmpeg.getInstance().init(appContext)
                            true
                        }.getOrDefault(false)
                    }
                    val ariaJob = async {
                        runCatching {
                            Aria2c.getInstance().init(appContext)
                            true
                        }.getOrDefault(false)
                    }

                    ytJob.await()
                    val ffmpegOk = ffJob.await()
                    val ariaOk = ariaJob.await()

                    val ver = runCatching {
                        YoutubeDL.getInstance().version(appContext) ?: "installed"
                    }.getOrDefault("installed")

                    val ffmpegBin = resolveNativeBinary("libffmpeg.so")
                    val ffprobeBin = resolveNativeBinary("libffprobe.so")

                    _state.update {
                        it.copy(
                            initialized = true,
                            initializing = false,
                            ytDlpVersion = ver,
                            ffmpegAvailable = ffmpegOk && ffmpegBin != null,
                            ffprobeAvailable = ffmpegOk && ffprobeBin != null,
                            aria2cAvailable = ariaOk,
                            error = null
                        )
                    }
                }
                true
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        initialized = false,
                        initializing = false,
                        error = e.message ?: "Failed to initialize media engine"
                    )
                }
                false
            }
        }
    }

    suspend fun updateYtDlp(
        useNightly: Boolean = false
    ): String = updateMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!_state.value.initialized) {
                initialize()
            }
            _state.update { it.copy(updatingYtDlp = true, statusMessage = null, error = null) }
            try {
                val channel = if (useNightly) {
                    YoutubeDL.UpdateChannel.NIGHTLY
                } else {
                    YoutubeDL.UpdateChannel.STABLE
                }
                val status = YoutubeDL.getInstance().updateYoutubeDL(appContext, channel)
                val newVer = runCatching {
                    YoutubeDL.getInstance().version(appContext) ?: _state.value.ytDlpVersion
                }.getOrDefault(_state.value.ytDlpVersion)

                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "Updated yt-dlp to $newVer"
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is up to date ($newVer)"
                    null -> "yt-dlp checked ($newVer)"
                }
                _state.update {
                    it.copy(
                        updatingYtDlp = false,
                        ytDlpVersion = newVer,
                        statusMessage = msg
                    )
                }
                msg
            } catch (e: Exception) {
                val msg = e.message ?: "Update failed"
                _state.update { it.copy(updatingYtDlp = false, statusMessage = msg) }
                msg
            }
        }
    }

    fun resolveNativeBinary(libFileName: String): File? {
        val nativeDir = File(appContext.applicationInfo.nativeLibraryDir)
        val direct = File(nativeDir, libFileName)
        if (direct.exists() && direct.canExecute()) return direct
        return null
    }

    fun createNativeProcessBuilder(libFileName: String, args: List<String>): ProcessBuilder {
        val bin = resolveNativeBinary(libFileName)
            ?: throw IllegalStateException("$libFileName not found in ${appContext.applicationInfo.nativeLibraryDir}")

        val command = ArrayList<String>(args.size + 1).apply {
            add(bin.absolutePath)
            addAll(args)
        }
        val pb = ProcessBuilder(command)
        val env = pb.environment()

        val libPaths = LinkedHashSet<String>()
        libPaths.add(appContext.applicationInfo.nativeLibraryDir)

        val basePkgDir = File(appContext.noBackupFilesDir, "youtubedl-android")
        if (basePkgDir.exists()) {
            val knownFfmpegLib = File(basePkgDir, "packages/ffmpeg/usr/lib")
            if (knownFfmpegLib.exists()) libPaths.add(knownFfmpegLib.absolutePath)
            val knownPythonLib = File(basePkgDir, "packages/python/usr/lib")
            if (knownPythonLib.exists()) libPaths.add(knownPythonLib.absolutePath)

            basePkgDir.walkTopDown().maxDepth(6).forEach { dir ->
                if (dir.isDirectory && dir.name == "lib") {
                    libPaths.add(dir.absolutePath)
                }
            }
        }

        val existingLd = env["LD_LIBRARY_PATH"]
        if (!existingLd.isNullOrBlank()) {
            libPaths.add(existingLd)
        }
        env["LD_LIBRARY_PATH"] = libPaths.joinToString(":")
        return pb
    }
}
