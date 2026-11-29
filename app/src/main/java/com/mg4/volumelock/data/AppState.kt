package com.mg4.volumelock.data

import com.mg4.volumelock.core.log.LogRecord
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.core.volume.MediaLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 界面读的唯一入口（Compose 只订这里）。
 *
 * 开关、界面状态、事件列表都是别人算好的结果，这里只做转发——不再各自存一份副本，
 * 也就不存在「谁忘了同步」。只有 [mediaLevel] 是本进程自己的读数。
 */
class AppState(takeover: TakeoverState, logStore: EventLogStore) {

    val enabled: StateFlow<Boolean> = takeover.enabled

    val lockState: StateFlow<LockState> = takeover.state

    val events: StateFlow<List<LogRecord>> = logStore.events

    /** 媒体组读数：值 + 车机上报的范围（界面据此渲染「12 / 30」）。 */
    val mediaLevel = MutableStateFlow<MediaLevel?>(null)
}
