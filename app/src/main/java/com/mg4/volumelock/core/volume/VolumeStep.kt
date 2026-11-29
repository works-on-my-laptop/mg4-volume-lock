package com.mg4.volumelock.core.volume

/** 音量步进与上下限钳制（只算媒体组，绝不碰导航组）。 */
object VolumeStep {

    /** direction: +1 加、-1 减。 */
    fun next(current: Int, direction: Int, min: Int, max: Int): Int {
        if (max <= min) return min
        return (current + direction).coerceIn(min, max)
    }

    /**
     * 读到的读数 + 方向 → 这次该做什么。
     *
     * 读不到通道报 [StepPlan.NoChannel]；到顶/到底报 [StepPlan.NoChange]（不写、不记）；
     * 其余给出要写的值。判定只在这里，端口只负责照着做。
     */
    fun plan(current: MediaLevel?, direction: Int): StepPlan {
        if (current == null) return StepPlan.NoChannel
        val next = next(current.value, direction, current.min, current.max)
        return if (next == current.value) StepPlan.NoChange else StepPlan.Write(current, next)
    }
}
