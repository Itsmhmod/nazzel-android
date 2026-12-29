package com.itsmhmod.nazzel.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("nazzel_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(settings)).apply()
    }

    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrDefault(emptyList())
    }

    fun saveHistory(items: List<HistoryItem>) {
        val capped = items.take(200)
        prefs.edit().putString(KEY_HISTORY, json.encodeToString(capped)).apply()
    }

    fun exportBackupJson(settings: AppSettings, history: List<HistoryItem>): String {
        val pretty = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
        return pretty.encodeToString(NazzelBackup(version = 1, settings = settings, history = history.take(200)))
    }

    fun importBackupJson(raw: String): NazzelBackup {
        return json.decodeFromString<NazzelBackup>(raw)
    }

    companion object {
        private const val KEY_SETTINGS = "app_settings_v1"
        private const val KEY_HISTORY = "download_history_v1"
    }
}
