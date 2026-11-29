package com.mg4.volumelock.core.session

import com.mg4.volumelock.core.key.KeyEventPolicy
import com.mg4.volumelock.core.key.KeyIntent
import com.mg4.volumelock.core.key.KeyPress
import com.mg4.volumelock.core.key.VolumeKeySource
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.core.volume.MediaLevel
import com.mg4.volumelock.core.volume.MediaStepper
import com.mg4.volumelock.core.volume.MediaVolumePort
import com.mg4.volumelock.core.volume.StepResult
import kotlinx.coroutines.CoroutineScope

/**
 * 接管会话：把开关、通道就绪、按键、连调、事件、界面读数按一个顺序串起来的那一层。
 *
 * 对外只有四个动作（[setEnabled] / [on] / [onKeyPress] / [stop]）。服务因此不必再记住
 * 「关开关要先停连调，否则那条 UP 永远不会来」这类顺序——顺序是本类的实现细节，
 * 由它自己的测试钉住。
 *
 * 本类不碰 Android：通道绑定、通知、DataStore 都在适配器与服务里。
 */
class TakeoverSession(
    port: MediaVolumePort,
    private val keys: VolumeKeySource,
    private val takeover: TakeoverState,
    scope: CoroutineScope,
    private val sink: Sink,
) {

    /** 会话往外吐的三样东西：事件、界面读数、状态变了（服务据此重画通知）。 */
    interface Sink {
        fun event(event: LogEvent)
        fun level(level: MediaLevel)
        fun takeoverChanged()
    }

    private val stepper = MediaStepper(
        port = port,
        scope = scope,
        observer = MediaStepper.Observer { result, ramping -> onStep(result, ramping) },
    )

    /**
     * 开关变化。
     *
     * 关的时候必须先停连调、再注销回调：注销之后那条 UP 永远不会来，
     * 顺序反了连调会一直跑到通道被拆掉为止。
     */
    fun setEnabled(value: Boolean) {
        if (takeover.enabled.value == value) return
        takeover.setEnabled(value)
        if (!value) stepper.stopRamp()
        keys.setEnabled(value)
        sink.event(LogEvent.Switched(on = value))
        sink.takeoverChanged()
    }

    /** 适配器报来的事实。结论全在这里推，适配器只管报。 */
    fun on(fact: TakeoverFact) {
        when (fact) {
            is TakeoverFact.ChannelReady -> {
                if (fact.ready) takeover.markReady() else takeover.markLost()
                if (fact.ready) stepper.refresh()
                sink.event(LogEvent.ChannelChanged(fact.ready))
                sink.takeoverChanged()
            }

            is TakeoverFact.ChannelFailed -> {
                takeover.markFailed()
                sink.event(LogEvent.ChannelError(fact.reason))
            }

            is TakeoverFact.KeysRegistered -> sink.event(LogEvent.KeyCallbackChanged(fact.registered))

            is TakeoverFact.KeyChannelFailed -> sink.event(LogEvent.KeyChannelError(fact.reason))
        }
    }

    /** 一次按键：判意图，再交给步进。 */
    fun onKeyPress(press: KeyPress) {
        when (KeyEventPolicy.decide(press)) {
            KeyIntent.STEP_UP -> stepper.step(+1)
            KeyIntent.STEP_DOWN -> stepper.step(-1)
            KeyIntent.RAMP_UP -> stepper.startRamp(+1)
            KeyIntent.RAMP_DOWN -> stepper.startRamp(-1)
            KeyIntent.STOP_RAMP -> stepper.stopRamp()
            KeyIntent.IGNORE -> Unit
        }
    }

    /** 服务销毁前：停连调，别让它再往一条要断的通道里写。 */
    fun stop() {
        stepper.stopRamp()
    }

    /** 步进结果落成界面读数与事件；别处不写媒体音量、也不记这两类事件。 */
    private fun onStep(result: StepResult, ramping: Boolean) {
        when (result) {
            is StepResult.Applied -> {
                sink.level(result.to)
                sink.event(LogEvent.Stepped(result.from.value, result.to.value, ramping))
            }

            is StepResult.WriteFailed ->
                sink.event(LogEvent.WriteRejected(result.from.value, result.attempted, ramping))

            StepResult.Unavailable -> sink.event(LogEvent.ChannelUnavailable(ramping))

            is StepResult.Refreshed -> sink.level(result.level)
        }
    }
}
