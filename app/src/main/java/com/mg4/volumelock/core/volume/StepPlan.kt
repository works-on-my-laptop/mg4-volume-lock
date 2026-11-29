package com.mg4.volumelock.core.volume

/**
 * 一次步进该做什么，由 [VolumeStep.plan] 从读数推出来。
 *
 * 端口照着它执行：[Write] 才写，[NoChange] 什么都不做（也不记账），[NoChannel] 报不可用。
 */
sealed interface StepPlan {

    /** 写 [next]：媒体组会从 [from] 变成这个值。 */
    data class Write(val from: MediaLevel, val next: Int) : StepPlan

    /** 已经在边界上：不写、不记事件。 */
    data object NoChange : StepPlan

    /** 通道读不到：这次按键不生效，按键回落原厂。 */
    data object NoChannel : StepPlan
}
