package com.mg4.volumelock.core.volume

import kotlinx.coroutines.CoroutineScope

/**
 * 媒体音量步进：一次按键对媒体组做的事，全在这里。
 *
 * 对外只有四个动作（[step] / [startRamp] / [stopRamp] / [refresh]），结果统一经
 * [Observer.onStep] 一条回调吐出。调用方不需要知道「先读再写」的顺序，也拿不到
 * 中间值——读与写在同一个通道事务里完成（见 [MediaVolumePort]），两拍按键插不进来。
 */
class MediaStepper(
    private val port: MediaVolumePort,
    private val scope: CoroutineScope,
    private val rampIntervalMs: Long = 120L,
    private val observer: Observer,
) {

    fun interface Observer {
        fun onStep(result: StepResult)
    }

    private val ramp = VolumeRamp(intervalMs = rampIntervalMs) { direction ->
        step(direction, ramping = true)
    }

    /** 短按：走一步。 */
    fun step(direction: Int) = step(direction, ramping = false)

    /** 长按确认：每 [rampIntervalMs] 自动走一步，直到 [stopRamp]。 */
    fun startRamp(direction: Int) = ramp.start(scope, direction)

    /** 抬起、或开关关闭：停连调。 */
    fun stopRamp() = ramp.stop()

    /** 通道刚就绪：把真实音量推给界面。 */
    fun refresh() {
        port.onChannelThread {
            val level = port.read() ?: return@onChannelThread
            observer.onStep(StepResult.Refreshed(level))
        }
    }

    private fun step(direction: Int, ramping: Boolean) {
        port.onChannelThread {
            val current = port.read()
            if (current == null) {
                observer.onStep(StepResult.Unavailable(ramping))
                return@onChannelThread
            }
            val next = VolumeStep.next(current.value, direction, current.min, current.max)
            // 到头了：不写、不记事件
            if (next == current.value) return@onChannelThread
            if (port.write(next)) {
                observer.onStep(StepResult.Applied(current, current.copy(value = next), ramping))
            } else {
                observer.onStep(StepResult.WriteFailed(current, next, ramping))
            }
        }
    }
}
