package com.mg4.volumelock.core.log

/**
 * 发生了什么：只描述事实，一个字的中文都不带。
 *
 * 文案统一由 [EventText] 渲染成 [LogRecord]，界面与 JSONL 因此永远是同一份内容；
 * 新增一种事件时，编译器会逼着补齐渲染，不会漏。
 */
sealed interface LogEvent {

    /** 一次步进真的改了媒体组。 */
    data class Stepped(val from: Int, val to: Int, val ramping: Boolean) : LogEvent

    /** 车机没接受这次写入，界面保持旧值。 */
    data class WriteRejected(val from: Int, val attempted: Int, val ramping: Boolean) : LogEvent

    /** 通道不可用，这次按键没生效。 */
    data class ChannelUnavailable(val ramping: Boolean) : LogEvent

    /** 音量通道就绪 / 断开。 */
    data class ChannelChanged(val ready: Boolean) : LogEvent

    /** 音量通道报错（绑不上、握手失败、binder 死亡）。 */
    data class ChannelError(val reason: String) : LogEvent

    /** 按键回调注册 / 注销。 */
    data class KeyCallbackChanged(val registered: Boolean) : LogEvent

    /** 按键通道报错。 */
    data class KeyChannelError(val reason: String) : LogEvent

    /** 前台服务起来 / 停下。 */
    data class ServiceRunning(val running: Boolean) : LogEvent

    /** 开关切换。 */
    data class Switched(val on: Boolean) : LogEvent

    /** 开机 / 升级后决定要不要自启。 */
    data class BootDecision(val autoStart: Boolean, val action: String) : LogEvent
}
