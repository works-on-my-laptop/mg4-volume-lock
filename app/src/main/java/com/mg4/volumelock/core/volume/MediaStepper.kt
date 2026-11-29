package com.mg4.volumelock.core.volume

import kotlinx.coroutines.CoroutineScope

/**
 * 媒体音量步进：短按走一步、长按连调，结果统一经 [Observer] 吐出。
 *
 * 对外只有四个动作（[step] / [startRamp] / [stopRamp] / [refresh]）。读、算、写都在端口里
 * 一次做完（见 [MediaVolumePort]），本类碰不到媒体组、也拿不到中间值——它只管节奏
 * （连调多久一拍），外加给结果贴上「这一拍是不是连调」的标记。
 */
class MediaStepper(
    private val port: MediaVolumePort,
    private val scope: CoroutineScope,
    private val rampIntervalMs: Long = 120L,
    private val observer: Observer,
) {

    fun interface Observer {
        fun onStep(result: StepResult, ramping: Boolean)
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
        port.sample { result -> observer.onStep(result, ramping = false) }
    }

    private fun step(direction: Int, ramping: Boolean) {
        port.step(direction) { result -> observer.onStep(result, ramping) }
    }
}
