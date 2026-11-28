package com.mg4.volumelock.core.volume

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 长按连调状态机：启动后按固定间隔持续回调 [step]（+1/-1），[stop] 取消。
 * 用协程 delay 实现，测试可用虚拟时间推进，不需要 Handler。
 */
class VolumeRamp(
    private val intervalMs: Long = 120L,
    private val step: (Int) -> Unit,
) {
    private var job: Job? = null

    val isRunning: Boolean
        get() = job?.isActive == true

    fun start(scope: CoroutineScope, direction: Int) {
        if (direction == 0) return
        if (isRunning) return
        job = scope.launch {
            // 按下时已经走过一步，这里等一个间隔再开始连调
            delay(intervalMs)
            while (isActive) {
                step(direction)
                delay(intervalMs)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
