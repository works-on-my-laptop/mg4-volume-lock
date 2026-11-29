package com.mg4.volumelock.core.volume

/** 一次步进的结果：界面与日志都从这里拿事实，不再各自猜。 */
sealed interface StepResult {

    /** 写成功：媒体组已经是 [to]。 */
    data class Applied(
        val from: MediaLevel,
        val to: MediaLevel,
        val ramping: Boolean,
    ) : StepResult

    /** 写失败：车机没接受，界面保持旧值，只记一条错误事件。 */
    data class WriteFailed(
        val from: MediaLevel,
        val attempted: Int,
        val ramping: Boolean,
    ) : StepResult

    /** 通道不可用（读不到），什么都没发生。 */
    data class Unavailable(val ramping: Boolean) : StepResult

    /** 通道刚就绪时读到的真实音量。 */
    data class Refreshed(val level: MediaLevel) : StepResult
}
