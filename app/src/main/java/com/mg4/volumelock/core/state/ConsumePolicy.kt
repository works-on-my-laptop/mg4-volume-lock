package com.mg4.volumelock.core.state

/**
 * 是否消费按键。
 * 只有「开关打开 + 通道就绪」才消费；否则返回 false 让原厂 poly 处理（静默回落）。
 */
object ConsumePolicy {
    fun shouldConsume(enabled: Boolean, channelReady: Boolean): Boolean = enabled && channelReady
}
