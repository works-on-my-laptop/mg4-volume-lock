package com.mg4.volumelock.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mg4.volumelock.core.log.LogRecord
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.volume.MediaLevel
import com.mg4.volumelock.data.AppState
import com.mg4.volumelock.service.VolumeKeyService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VolumeLockViewModel(
    private val appState: AppState,
    private val appContext: Context,
) : ViewModel() {

    val lockState: StateFlow<LockState> = appState.lockState
    val enabled: StateFlow<Boolean> = appState.enabled
    val mediaLevel: StateFlow<MediaLevel?> = appState.mediaLevel
    val events: StateFlow<List<LogRecord>> = appState.events

    private val _page = MutableStateFlow(AppPage.startDestination)
    val page: StateFlow<AppPage> = _page.asStateFlow()

    fun setEnabled(value: Boolean) {
        VolumeKeyService.setEnabled(appContext, value)
    }

    fun selectPage(page: AppPage) {
        _page.value = page
    }

    companion object {
        fun factory(appState: AppState, appContext: Context) =
            viewModelFactory {
                initializer { VolumeLockViewModel(appState, appContext) }
            }
    }
}
