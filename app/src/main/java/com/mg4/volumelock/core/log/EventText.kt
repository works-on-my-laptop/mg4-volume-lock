package com.mg4.volumelock.core.log

/**
 * 事件文案的唯一出处：把 [LogEvent] 渲染成 [LogRecord]。
 *
 * 所有中文都在这个文件里；界面与日志文件都吃它的输出，所以永远不会两边不一致。
 */
object EventText {

    fun render(event: LogEvent, ts: Long): LogRecord = when (event) {
        is LogEvent.Stepped -> LogRecord(
            ts = ts,
            kind = if (event.ramping) LogKind.RAMP else LogKind.KEY_STEP,
            message = "音量 ${event.from} → ${event.to}（媒体）",
            detail = if (event.ramping) LONG_PRESS else SHORT_PRESS_WITH_STEP,
        )

        is LogEvent.WriteRejected -> LogRecord(
            ts = ts,
            kind = if (event.ramping) LogKind.RAMP else LogKind.KEY_STEP,
            message = "音量 ${event.from} → ${event.attempted} 写入失败（媒体）",
            detail = "车机没接受，界面保持 ${event.from}",
            error = true,
        )

        is LogEvent.ChannelUnavailable -> LogRecord(
            ts = ts,
            kind = LogKind.CHANNEL,
            message = "音量通道不可用，本次按键未生效",
            detail = if (event.ramping) LONG_PRESS else SHORT_PRESS,
            error = true,
        )

        is LogEvent.ChannelChanged -> LogRecord(
            ts = ts,
            kind = LogKind.CHANNEL,
            message = if (event.ready) "音量通道就绪" else "音量通道断开，按键回落原厂",
            error = !event.ready,
        )

        is LogEvent.ChannelError -> LogRecord(
            ts = ts,
            kind = LogKind.CHANNEL,
            message = "通道错误",
            detail = event.reason,
            error = true,
        )

        is LogEvent.KeyCallbackChanged -> LogRecord(
            ts = ts,
            kind = LogKind.CHANNEL,
            message = if (event.registered) "按键回调已注册" else "按键回调已注销",
            detail = "codes=512,513",
        )

        is LogEvent.KeyChannelError -> LogRecord(
            ts = ts,
            kind = LogKind.CHANNEL,
            message = "按键通道错误",
            detail = event.reason,
            error = true,
        )

        is LogEvent.ServiceRunning -> LogRecord(
            ts = ts,
            kind = LogKind.SERVICE,
            message = if (event.running) "服务启动" else "服务停止",
            detail = if (event.running) "前台服务已创建" else null,
        )

        is LogEvent.Switched -> LogRecord(
            ts = ts,
            kind = LogKind.SWITCH,
            message = if (event.on) "开关打开" else "开关关闭",
            detail = if (event.on) "按键由本应用接管" else "按键交还原厂",
        )

        is LogEvent.BootDecision -> LogRecord(
            ts = ts,
            kind = LogKind.SERVICE,
            message = if (event.autoStart) "开机自启：开关为开" else "开机不自启：开关为关或未设置",
            detail = "action=${event.action}",
        )
    }

    private const val LONG_PRESS = "长按连调"
    private const val SHORT_PRESS = "短按"
    private const val SHORT_PRESS_WITH_STEP = "短按 · 步长 1"
}
