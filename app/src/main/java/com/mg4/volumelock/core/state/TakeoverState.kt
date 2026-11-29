package com.mg4.volumelock.core.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 接管状态：开关、通道就绪、通道是否曾经就绪 / 是否失败过，全部收在这里。
 *
 * 对外只回答两件事：
 *  - [shouldConsume]：这次按键归不归我们（按键回调里读这个瞬时快照，零 IO）；
 *  - [state]：界面该显示哪个状态。
 *
 * 调用方只管往里喂事实，不自己推状态——推状态的地方只有一处，就是这个类。
 */
class TakeoverState {

    private val _enabled = MutableStateFlow(false)
    private val _state = MutableStateFlow(LockState.OFF)

    /** 开关（界面读它渲染 Switch）。 */
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    /** 界面状态（界面读它渲染副标题与卡片底色）。 */
    val state: StateFlow<LockState> = _state.asStateFlow()

    /** 通道当下能不能读写；跨线程读，所以是 volatile。 */
    @Volatile
    private var ready = false

    /** 本次开机后通道是否成功连上过。 */
    private var everReady = false

    /** 本次开机后通道是否失败过（绑不上 / 握手失败）。 */
    private var failed = false

    /** 只有「开关打开 + 通道就绪」才消费；否则返回 false 让按键回落原厂。 */
    val shouldConsume: Boolean get() = _enabled.value && ready

    fun setEnabled(value: Boolean) {
        _enabled.value = value
        if (!value) {
            // 关闭时通道连同服务一起被拆掉：把记忆清空，下次打开从「连接中」重新开始，
            // 否则界面会拿上一次会话的旧结论糊在脸上。
            ready = false
            everReady = false
            failed = false
        }
        recompute()
    }

    /** 握手成功：可以读写媒体组了。 */
    fun markReady() {
        ready = true
        everReady = true
        recompute()
    }

    /** 断线（曾经连上过）：按键回落原厂，等重连。 */
    fun markLost() {
        ready = false
        recompute()
    }

    /** 绑不上或握手失败：也算「已知连不上」，界面不该一直停在「连接中」。 */
    fun markFailed() {
        ready = false
        failed = true
        recompute()
    }

    private fun recompute() {
        _state.value = when {
            !_enabled.value -> LockState.OFF
            ready -> LockState.ACTIVE
            everReady || failed -> LockState.CHANNEL_DOWN
            else -> LockState.CONNECTING
        }
    }
}
