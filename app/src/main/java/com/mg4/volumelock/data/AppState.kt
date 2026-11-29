package com.mg4.volumelock.data

import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.volume.MediaLevel
import kotlinx.coroutines.flow.MutableStateFlow

/** 进程内 UI 状态（service 写、Compose 读）。 */
class AppState {
    val lockState = MutableStateFlow(LockState.OFF)
    val enabled = MutableStateFlow(false)
    /** 媒体组读数：值 + 车机上报的范围（界面据此渲染「12 / 30」）。 */
    val mediaLevel = MutableStateFlow<MediaLevel?>(null)
    val events = MutableStateFlow<List<LogEvent>>(emptyList())
}
