package com.itsmhmod.nazzel.engine

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val updateAvailable: Boolean,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

object AppUpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/Itsmhmod/nazzel-android/releases/latest"
    private const val FALLBACK_RELEASES_PAGE = "https://github.com/Itsmhmod/nazzel-android/releases/latest"
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Compares semantic version tags like "v4.1.0" vs "4.0.0".
     * Returns true strictly when [latestTag] is newer than [currentVersion].
     */
    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseVersionParts(latestTag)
        val currentParts = parseVersionParts(currentVersion)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    suspend fun checkLatestRelease(currentVersion: String): AppUpdateInfo = withContext(Dispatchers.IO) {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Nazzel-Android/$currentVersion")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API returned HTTP $code")
            }
            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val root = json.parseToJsonElement(bodyText).jsonObject
            val tagName = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull ?: FALLBACK_RELEASES_PAGE
            val notes = root["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

            val supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
            val preferredAbi = when {
                supportedAbis.any { it.contains("arm64", ignoreCase = true) } -> "arm64-v8a"
                supportedAbis.any { it.contains("armeabi", ignoreCase = true) } -> "armeabi-v7a"
                else -> "universal"
            }

            val assets = (root["assets"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            val apkUrl = assets.firstOrNull {
                val name = it["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                name.endsWith(".apk", ignoreCase = true) && name.contains(preferredAbi, ignoreCase = true)
            }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                ?: assets.firstOrNull {
                    val name = it["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    name.endsWith(".apk", ignoreCase = true) && name.contains("universal", ignoreCase = true)
                }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                ?: assets.firstOrNull {
                    it["name"]?.jsonPrimitive?.contentOrNull.orEmpty().endsWith(".apk", ignoreCase = true)
                }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                ?: htmlUrl

            val cleanLatest = tagName.removePrefix("v").removePrefix("V").ifBlank { currentVersion }
            AppUpdateInfo(
                latestVersion = cleanLatest,
                currentVersion = currentVersion,
                updateAvailable = isNewerVersion(tagName, currentVersion),
                releaseNotes = notes.take(400),
                downloadUrl = apkUrl,
                releasePageUrl = htmlUrl
            )
        } finally {
            conn.disconnect()
        }
    }
}
