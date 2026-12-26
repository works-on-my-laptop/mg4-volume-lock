package com.mg4.volumelock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "volume_lock_settings")

/**
 * 设置（唯一来源 DataStore）。
 * - 开关：默认关；只有用户手动操作才写入；读不到当关。
 */
class SettingsRepository(private val context: Context) {

    private val keyEnabled = booleanPreferencesKey("enabled")

    val enabled: Flow<Boolean> = context.settingsStore.data.map { prefs ->
        prefs[keyEnabled] ?: false
    }

    suspend fun setEnabled(value: Boolean) {
        context.settingsStore.edit { prefs -> prefs[keyEnabled] = value }
    }
}
