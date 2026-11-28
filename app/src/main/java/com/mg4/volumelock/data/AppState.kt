package com.mg4.volumelock.data

import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.state.LockState
import kotlinx.coroutines.flow.MutableStateFlow

/** 进程内 UI 状态（service 写、Compose 读）。 */
class AppState {
    val lockState = MutableStateFlow(LockState.OFF)
    val enabled = MutableStateFlow(false)
    val mediaVolume = MutableStateFlow<Int?>(null)
    val events = MutableStateFlow<List<LogEvent>>(emptyList())
}
