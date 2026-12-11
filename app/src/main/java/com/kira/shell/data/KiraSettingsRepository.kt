package com.kira.shell.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.kiraDataStore: DataStore<Preferences> by preferencesDataStore(name = "kira_preferences")

class KiraSettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore: DataStore<Preferences> = appContext.kiraDataStore

    val settings: Flow<KiraSettings> = dataStore.data.map { prefs ->
        KiraSettings(
            title = prefs[KEY_TITLE] ?: KiraSettings.DEFAULT_TITLE,
            wallpaperPath = prefs[KEY_WALLPAPER_PATH] ?: "",
            bannerImagePath = prefs[KEY_BANNER_IMAGE_PATH] ?: "",
            blurRadius = prefs[KEY_BLUR_RADIUS] ?: 24f,
            acrylicOpacity = prefs[KEY_ACRYLIC_OPACITY] ?: 0.58f,
            accentColor = prefs[KEY_ACCENT_COLOR] ?: KiraSettings.DEFAULT_ACCENT_COLOR,
            privateDnsCustomDomain = prefs[KEY_PRIVATE_DNS_CUSTOM_DOMAIN] ?: "",
            animationScale = prefs[KEY_ANIMATION_SCALE] ?: 1.0f,
            consoleHistory = decodeHistory(prefs[KEY_CONSOLE_HISTORY] ?: ""),
        )
    }

    suspend fun setTitle(value: String) = update { it[KEY_TITLE] = value.ifBlank { KiraSettings.DEFAULT_TITLE } }
    suspend fun setWallpaperPath(value: String) = update { it[KEY_WALLPAPER_PATH] = value }
    suspend fun setBannerImagePath(value: String) = update { it[KEY_BANNER_IMAGE_PATH] = value }
    suspend fun setBlurRadius(value: Float) = update { it[KEY_BLUR_RADIUS] = value.coerceIn(0f, 64f) }
    suspend fun setAcrylicOpacity(value: Float) = update { it[KEY_ACRYLIC_OPACITY] = value.coerceIn(0.05f, 0.95f) }
    suspend fun setAccentColor(value: Long) = update { it[KEY_ACCENT_COLOR] = value }
    suspend fun setPrivateDnsCustomDomain(value: String) = update { it[KEY_PRIVATE_DNS_CUSTOM_DOMAIN] = value.trim() }
    suspend fun setAnimationScale(value: Float) = update { it[KEY_ANIMATION_SCALE] = value.coerceIn(0f, 2f) }
    suspend fun setConsoleHistory(value: List<String>) = update { it[KEY_CONSOLE_HISTORY] = encodeHistory(value.takeLast(80)) }

    private suspend fun update(block: (MutablePreferencesAlias) -> Unit) {
        dataStore.edit { prefs -> block(prefs) }
    }

    companion object {
        private val KEY_TITLE = stringPreferencesKey("title")
        private val KEY_WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        private val KEY_BANNER_IMAGE_PATH = stringPreferencesKey("banner_image_path")
        private val KEY_BLUR_RADIUS = floatPreferencesKey("blur_radius")
        private val KEY_ACRYLIC_OPACITY = floatPreferencesKey("acrylic_opacity")
        private val KEY_ACCENT_COLOR = longPreferencesKey("accent_color")
        private val KEY_PRIVATE_DNS_CUSTOM_DOMAIN = stringPreferencesKey("private_dns_custom_domain")
        private val KEY_ANIMATION_SCALE = floatPreferencesKey("animation_scale")
        private val KEY_CONSOLE_HISTORY = stringPreferencesKey("console_history")

        private fun encodeHistory(history: List<String>): String {
            val array = JSONArray()
            history.forEach { array.put(it) }
            return array.toString()
        }

        private fun decodeHistory(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

private typealias MutablePreferencesAlias = androidx.datastore.preferences.core.MutablePreferences
