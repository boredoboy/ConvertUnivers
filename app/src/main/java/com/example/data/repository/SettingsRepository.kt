package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.PdfPageSize
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.formatProDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "formatpro_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IMAGE_QUALITY = intPreferencesKey("image_quality")
        val GIF_FPS = intPreferencesKey("gif_fps")
        val PDF_SIZE = stringPreferencesKey("pdf_size")
        val AUDIO_BITRATE = intPreferencesKey("audio_bitrate")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.formatProDataStore.data.map { prefs ->
        AppSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            imageQuality = prefs[Keys.IMAGE_QUALITY] ?: 88,
            gifFps = prefs[Keys.GIF_FPS] ?: 8,
            pdfPageSize = runCatching {
                PdfPageSize.valueOf(prefs[Keys.PDF_SIZE] ?: PdfPageSize.A4.name)
            }.getOrDefault(PdfPageSize.A4),
            audioBitrateKbps = prefs[Keys.AUDIO_BITRATE] ?: 192,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.formatProDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setImageQuality(quality: Int) {
        context.formatProDataStore.edit { it[Keys.IMAGE_QUALITY] = quality.coerceIn(30, 100) }
    }

    suspend fun setGifFps(fps: Int) {
        context.formatProDataStore.edit { it[Keys.GIF_FPS] = fps.coerceIn(4, 15) }
    }

    suspend fun setPdfPageSize(size: PdfPageSize) {
        context.formatProDataStore.edit { it[Keys.PDF_SIZE] = size.name }
    }

    suspend fun setAudioBitrate(kbps: Int) {
        context.formatProDataStore.edit { it[Keys.AUDIO_BITRATE] = kbps.coerceIn(64, 320) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.formatProDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
