package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "michel_war_settings")

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val aimSensitivity: Float = 1.0f,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.50f,
    val sfxVolume: Float = 0.85f
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val QUALITY = stringPreferencesKey("graphics_quality")
        val SENSITIVITY = floatPreferencesKey("aim_sensitivity")
        val MUSIC_ON = booleanPreferencesKey("music_enabled")
        val SFX_ON = booleanPreferencesKey("sfx_enabled")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            graphicsQuality = GraphicsQuality.fromId(prefs[Keys.QUALITY] ?: GraphicsQuality.HIGH.id),
            aimSensitivity = prefs[Keys.SENSITIVITY] ?: 1.0f,
            musicEnabled = prefs[Keys.MUSIC_ON] ?: true,
            sfxEnabled = prefs[Keys.SFX_ON] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.50f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.85f
        )
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.settingsDataStore.edit { it[Keys.QUALITY] = quality.id }
    }

    suspend fun setAimSensitivity(value: Float) {
        context.settingsDataStore.edit { it[Keys.SENSITIVITY] = value.coerceIn(0.4f, 2.2f) }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MUSIC_ON] = enabled }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SFX_ON] = enabled }
    }

    suspend fun setMusicVolume(vol: Float) {
        context.settingsDataStore.edit { it[Keys.MUSIC_VOL] = vol.coerceIn(0f, 1f) }
    }

    suspend fun setSfxVolume(vol: Float) {
        context.settingsDataStore.edit { it[Keys.SFX_VOL] = vol.coerceIn(0f, 1f) }
    }
}
