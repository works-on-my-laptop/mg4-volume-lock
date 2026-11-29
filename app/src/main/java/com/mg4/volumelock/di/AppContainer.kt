package com.mg4.volumelock.di

import android.content.Context
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.data.AppState
import com.mg4.volumelock.data.EventLogStore
import com.mg4.volumelock.data.SettingsRepository

/** 手写 DI 容器（不引入 Hilt/Koin）；整个进程一份。 */
class AppContainer(appContext: Context) {

    val settings: SettingsRepository = SettingsRepository(appContext)

    val logStore: EventLogStore = EventLogStore(appContext)

    /** 接管状态：服务往里喂事实，界面直接读它。 */
    val takeover: TakeoverState = TakeoverState()

    val state: AppState = AppState(takeover, logStore)
}
