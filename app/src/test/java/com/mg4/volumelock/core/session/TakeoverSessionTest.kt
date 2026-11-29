package com.mg4.volumelock.core.session

import com.mg4.volumelock.core.key.KeyPress
import com.mg4.volumelock.core.key.VolumeKeySource
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.core.volume.MediaLevel
import com.mg4.volumelock.core.volume.MediaVolumePort
import com.mg4.volumelock.core.volume.StepResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 接管会话的全部顺序：开关 × 事实 × 按键。
 *
 * 这些规矩以前散在 VolumeKeyService 的注释里、没有任何测试。现在它们是这个模块
 * 唯一的对外约定：服务只转发，结论在这里推。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TakeoverSessionTest {

    private class FakePort(
        var reply: StepResult = StepResult.Unavailable,
        var sampleReply: StepResult? = null,
    ) : MediaVolumePort {

        val steps = mutableListOf<Int>()
        var samples = 0

        override fun step(direction: Int, onResult: (StepResult) -> Unit) {
            steps += direction
            onResult(reply)
        }

        override fun sample(onResult: (StepResult) -> Unit) {
            samples += 1
            sampleReply?.let(onResult)
        }
    }

    private class FakeKeys : VolumeKeySource {
        val calls = mutableListOf<Boolean>()
        override fun setEnabled(enabled: Boolean) {
            calls += enabled
        }
    }

    private class FakeSink : TakeoverSession.Sink {
        val events = mutableListOf<LogEvent>()
        val levels = mutableListOf<MediaLevel>()
        var changed = 0

        override fun event(event: LogEvent) {
            events += event
        }

        override fun level(level: MediaLevel) {
            levels += level
        }

        override fun takeoverChanged() {
            changed += 1
        }
    }

    private class Harness(
        val port: FakePort = FakePort(),
        val keys: FakeKeys = FakeKeys(),
        val sink: FakeSink = FakeSink(),
        val takeover: TakeoverState = TakeoverState(),
        scope: CoroutineScope,
    ) {
        val session = TakeoverSession(port, keys, takeover, scope, sink)
    }

    private val level8 = MediaLevel(8, 0, 30)
    private val level9 = MediaLevel(9, 0, 30)

    private fun pressUp(flags: Int = 0) = KeyPress(KeyPress.KEY_VOLUME_UP, KeyPress.ACTION_DOWN, flags, 0)
    private fun releaseUp() = KeyPress(KeyPress.KEY_VOLUME_UP, KeyPress.ACTION_UP, 0, 0)

    private fun TestScope.harness() = Harness(scope = backgroundScope)

    private fun enabledAndReady(h: Harness) {
        h.session.setEnabled(true)
        h.session.on(TakeoverFact.ChannelReady(true))
    }

    @Test
    fun enable_registersKeys_andWaitsForTheChannel() = runTest {
        val h = harness()

        h.session.setEnabled(true)

        assertEquals(listOf(true), h.keys.calls)
        assertEquals(LockState.CONNECTING, h.takeover.state.value)
        assertFalse(h.takeover.shouldConsume)
        assertTrue(h.sink.events.contains(LogEvent.Switched(on = true)))
    }

    @Test
    fun channelReady_activates_andRefreshesTheReading() = runTest {
        val h = harness()
        h.port.sampleReply = StepResult.Refreshed(level8)

        enabledAndReady(h)

        assertEquals(LockState.ACTIVE, h.takeover.state.value)
        assertTrue(h.takeover.shouldConsume)
        assertEquals(1, h.port.samples)
        assertEquals(listOf(level8), h.sink.levels)
        assertTrue(h.sink.events.contains(LogEvent.ChannelChanged(true)))
    }

    @Test
    fun shortPress_stepsOnce_andReportsTheNewLevel() = runTest {
        val h = harness()
        h.port.reply = StepResult.Applied(level8, level9)
        enabledAndReady(h)

        h.session.onKeyPress(pressUp())

        assertEquals(listOf(1), h.port.steps)
        assertEquals(listOf(level9), h.sink.levels)
        assertTrue(h.sink.events.contains(LogEvent.Stepped(8, 9, ramping = false)))
    }

    @Test
    fun longPress_ramps_untilRelease() = runTest {
        val h = harness()
        enabledAndReady(h)

        h.session.onKeyPress(pressUp(flags = KeyPress.FLAG_LONG_PRESS))
        advanceTimeBy(121)
        assertEquals(1, h.port.steps.size)

        advanceTimeBy(240)
        assertEquals(3, h.port.steps.size)

        h.session.onKeyPress(releaseUp())
        advanceTimeBy(1000)
        assertEquals(3, h.port.steps.size)
    }

    /** 只写在注释里的那条规矩：先停连调，再注销回调。 */
    @Test
    fun disable_stopsTheRamp_beforeUnregisteringKeys() = runTest {
        val h = harness()
        enabledAndReady(h)

        h.session.onKeyPress(pressUp(flags = KeyPress.FLAG_LONG_PRESS))
        advanceTimeBy(121)
        assertEquals(1, h.port.steps.size)

        h.session.setEnabled(false)

        advanceTimeBy(1000)
        assertEquals(1, h.port.steps.size) // 关掉之后一拍都不许再走
        assertEquals(listOf(true, false), h.keys.calls)
        assertEquals(LockState.OFF, h.takeover.state.value)
    }

    @Test
    fun channelLost_isChannelDown_andStopsConsuming() = runTest {
        val h = harness()
        enabledAndReady(h)

        h.session.on(TakeoverFact.ChannelReady(false))

        assertEquals(LockState.CHANNEL_DOWN, h.takeover.state.value)
        assertFalse(h.takeover.shouldConsume)
        assertTrue(h.sink.events.contains(LogEvent.ChannelChanged(false)))
    }

    /** 开关开着但一直连不上：直接说「通道异常」，不无限转圈。 */
    @Test
    fun channelFailedBeforeReady_isChannelDown() = runTest {
        val h = harness()
        h.session.setEnabled(true)

        h.session.on(TakeoverFact.ChannelFailed("bindCoreService 返回 -1"))

        assertEquals(LockState.CHANNEL_DOWN, h.takeover.state.value)
        assertFalse(h.takeover.shouldConsume)
        assertTrue(h.sink.events.contains(LogEvent.ChannelError("bindCoreService 返回 -1")))
    }

    @Test
    fun writeFailure_logsAnError_andDoesNotTouchTheReading() = runTest {
        val h = harness()
        h.port.reply = StepResult.WriteFailed(level8, 9)
        enabledAndReady(h)

        h.session.onKeyPress(pressUp())

        assertTrue(h.sink.events.contains(LogEvent.WriteRejected(8, 9, ramping = false)))
        assertTrue(h.sink.levels.isEmpty())
    }

    @Test
    fun unavailableChannel_logsAnError_andDoesNotStep() = runTest {
        val h = harness()
        h.port.reply = StepResult.Unavailable
        enabledAndReady(h)

        h.session.onKeyPress(pressUp())

        assertTrue(h.sink.events.contains(LogEvent.ChannelUnavailable(ramping = false)))
        assertTrue(h.sink.levels.isEmpty())
    }

    @Test
    fun sameSwitchValueTwice_reportsOnlyOnce() = runTest {
        val h = harness()

        h.session.setEnabled(true)
        h.session.setEnabled(true)

        assertEquals(listOf(true), h.keys.calls)
        assertEquals(1, h.sink.events.count { it is LogEvent.Switched })
    }

    @Test
    fun otherKeys_areIgnored() = runTest {
        val h = harness()
        enabledAndReady(h)

        h.session.onKeyPress(KeyPress(100, KeyPress.ACTION_DOWN, 0, 0))

        assertTrue(h.port.steps.isEmpty())
    }

    @Test
    fun keysRegisteredAndErrors_areForwarded() = runTest {
        val h = harness()

        h.session.on(TakeoverFact.KeysRegistered(true))
        h.session.on(TakeoverFact.KeyChannelFailed("bind inputextservice 失败"))

        assertTrue(h.sink.events.contains(LogEvent.KeyCallbackChanged(true)))
        assertTrue(h.sink.events.contains(LogEvent.KeyChannelError("bind inputextservice 失败")))
    }

    @Test
    fun stop_haltsTheRamp() = runTest {
        val h = harness()
        enabledAndReady(h)

        h.session.onKeyPress(pressUp(flags = KeyPress.FLAG_LONG_PRESS))
        advanceTimeBy(121)
        h.session.stop()

        advanceTimeBy(1000)
        assertEquals(1, h.port.steps.size)
    }
}
