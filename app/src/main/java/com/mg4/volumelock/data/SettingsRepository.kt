package com.mg4.volumelock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mg4.volumelock.core.state.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "volume_lock_settings")

/**
 * 设置（唯一来源 DataStore）。
 * - 开关：默认关；只有用户手动操作才写入；读不到当关。
 * - 主题：auto/light/dark，默认 auto。
 */
class SettingsRepository(private val context: Context) {

    private val keyEnabled = booleanPreferencesKey("enabled")
    private val keyTheme = stringPreferencesKey("theme_mode")

    val enabled: Flow<Boolean> = context.settingsStore.data.map { prefs ->
        prefs[keyEnabled] ?: false
    }

    val themeMode: Flow<ThemeMode> = context.settingsStore.data.map { prefs ->
        ThemeMode.fromStored(prefs[keyTheme])
    }

    suspend fun setEnabled(value: Boolean) {
        context.settingsStore.edit { prefs -> prefs[keyEnabled] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { prefs -> prefs[keyTheme] = mode.storedValue }
    }
}
