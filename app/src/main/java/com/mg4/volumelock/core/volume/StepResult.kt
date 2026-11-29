package com.mg4.volumelock.core.volume

/**
 * 一次步进的结果：界面与日志都从这里拿事实，不再各自猜。
 *
 * 这里只说「媒体组变成了什么样」，不带「是不是连调」——那是调用方的上下文，
 * 由 [MediaStepper.Observer] 另外给，端口因此不需要知道连调这回事。
 */
sealed interface StepResult {

    /** 写成功：媒体组已经是 [to]。 */
    data class Applied(val from: MediaLevel, val to: MediaLevel) : StepResult

    /** 写失败：车机没接受，界面保持旧值，只记一条错误事件。 */
    data class WriteFailed(val from: MediaLevel, val attempted: Int) : StepResult

    /** 通道不可用（读不到），什么都没发生。 */
    data object Unavailable : StepResult

    /** 通道刚就绪时读到的真实音量。 */
    data class Refreshed(val level: MediaLevel) : StepResult
}
