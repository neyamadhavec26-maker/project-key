package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GlowColorScheme
import com.example.model.MappedAction
import com.example.model.OverlaySide
import com.example.model.PressPattern
import com.example.model.RemapConfig
import com.example.model.ScreenshotMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.buttonooDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "buttonoo_config_v2"
)

class RemapRepository(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("remap_config_json")
    }

    val configFlow: Flow<RemapConfig> = appContext.buttonooDataStore.data
        .map { prefs ->
            val raw = prefs[Keys.CONFIG_JSON]
            if (raw.isNullOrBlank()) {
                RemapConfig()
            } else {
                runCatching { json.decodeFromString<RemapConfig>(raw) }
                    .getOrElse { RemapConfig() }
            }
        }
        .catch { emit(RemapConfig()) }

    suspend fun updateConfig(transform: (RemapConfig) -> RemapConfig) {
        appContext.buttonooDataStore.edit { prefs ->
            val current = prefs[Keys.CONFIG_JSON]?.let { raw ->
                runCatching { json.decodeFromString<RemapConfig>(raw) }.getOrNull()
            } ?: RemapConfig()
            val updated = transform(current)
            prefs[Keys.CONFIG_JSON] = json.encodeToString(RemapConfig.serializer(), updated)
        }
    }

    suspend fun setMapping(pattern: PressPattern, action: MappedAction) {
        updateConfig { current ->
            current.copy(mappings = current.mappings + (pattern to action))
        }
    }

    suspend fun setAppColumnPackages(packages: List<String>) {
        updateConfig { current ->
            current.copy(appColumnPackages = packages.distinct().take(6))
        }
    }

    suspend fun setTargetScanCode(scanCode: Int) {
        updateConfig { current ->
            current.copy(targetScanCode = scanCode.coerceIn(1, 9999))
        }
    }

    suspend fun setTiming(
        multiPressWindowMs: Int,
        longPressThresholdMs: Int,
        shortCircuitEnabled: Boolean
    ) {
        updateConfig { current ->
            current.copy(
                multiPressWindowMs = multiPressWindowMs.coerceIn(180, 600),
                longPressThresholdMs = longPressThresholdMs.coerceIn(300, 1200),
                shortCircuitEnabled = shortCircuitEnabled
            )
        }
    }

    suspend fun setOverlaySettings(
        enabled: Boolean,
        side: OverlaySide,
        durationMs: Int,
        glowColor: GlowColorScheme
    ) {
        updateConfig { current ->
            current.copy(
                overlayEnabled = enabled,
                overlaySide = side,
                overlayDurationMs = durationMs.coerceIn(600, 3500),
                glowColor = glowColor
            )
        }
    }

    suspend fun setScreenshotSettings(mode: ScreenshotMode, delayMs: Int) {
        updateConfig { current ->
            current.copy(
                screenshotMode = mode,
                screenshotDelayMs = delayMs.coerceIn(0, 3000)
            )
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        updateConfig { current ->
            current.copy(hapticsEnabled = enabled)
        }
    }

    suspend fun resetToDefaults() {
        updateConfig { RemapConfig() }
    }
}
