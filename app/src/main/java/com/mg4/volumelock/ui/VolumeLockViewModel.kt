package com.mg4.volumelock.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mg4.volumelock.core.log.LogRecord
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.state.ThemeMode
import com.mg4.volumelock.core.volume.MediaLevel
import com.mg4.volumelock.data.AppState
import com.mg4.volumelock.data.SettingsRepository
import com.mg4.volumelock.service.VolumeKeyService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VolumeLockViewModel(
    private val appState: AppState,
    private val settings: SettingsRepository,
    private val appContext: Context,
) : ViewModel() {

    val lockState: StateFlow<LockState> = appState.lockState
    val enabled: StateFlow<Boolean> = appState.enabled
    val mediaLevel: StateFlow<MediaLevel?> = appState.mediaLevel
    val events: StateFlow<List<LogRecord>> = appState.events

    val themeMode: StateFlow<ThemeMode> = settings.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.AUTO,
    )

    fun setEnabled(value: Boolean) {
        VolumeKeyService.setEnabled(appContext, value)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    companion object {
        fun factory(appState: AppState, settings: SettingsRepository, appContext: Context) =
            viewModelFactory {
                initializer { VolumeLockViewModel(appState, settings, appContext) }
            }
    }
}
