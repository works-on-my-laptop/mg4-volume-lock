package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 文案的唯一出处。这些断言等于「界面上看到的那句话」的回归锁：
 * 改文案必须改这里，改这里就得承认用户会看到变化。
 */
class EventTextTest {

    private fun render(event: LogEvent, ts: Long = 1_700_000_000_000) = EventText.render(event, ts)

    @Test
    fun shortStep() {
        val r = render(LogEvent.Stepped(from = 12, to = 13, ramping = false))
        assertEquals(LogKind.KEY_STEP, r.kind)
        assertEquals("音量 12 → 13（媒体）", r.message)
        assertEquals("短按 · 步长 1", r.detail)
        assertFalse(r.error)
    }

    @Test
    fun rampStep() {
        val r = render(LogEvent.Stepped(from = 13, to = 14, ramping = true))
        assertEquals(LogKind.RAMP, r.kind)
        assertEquals("长按连调", r.detail)
    }

    @Test
    fun writeRejectedKeepsOldValueInText() {
        val r = render(LogEvent.WriteRejected(from = 30, attempted = 31, ramping = false))
        assertEquals(LogKind.KEY_STEP, r.kind)
        assertEquals("音量 30 → 31 写入失败（媒体）", r.message)
        assertEquals("车机没接受，界面保持 30", r.detail)
        assertTrue(r.error)
    }

    @Test
    fun channelUnavailable() {
        val short = render(LogEvent.ChannelUnavailable(ramping = false))
        assertEquals(LogKind.CHANNEL, short.kind)
        assertEquals("音量通道不可用，本次按键未生效", short.message)
        assertEquals("短按", short.detail)
        assertTrue(short.error)

        assertEquals("长按连调", render(LogEvent.ChannelUnavailable(ramping = true)).detail)
    }

    @Test
    fun channelChanged() {
        val up = render(LogEvent.ChannelChanged(ready = true))
        assertEquals("音量通道就绪", up.message)
        assertFalse(up.error)

        val down = render(LogEvent.ChannelChanged(ready = false))
        assertEquals("音量通道断开，按键回落原厂", down.message)
        assertTrue(down.error)
    }

    @Test
    fun switchAndService() {
        assertEquals("开关打开", render(LogEvent.Switched(on = true)).message)
        assertEquals("按键由本应用接管", render(LogEvent.Switched(on = true)).detail)
        assertEquals("开关关闭", render(LogEvent.Switched(on = false)).message)

        val started = render(LogEvent.ServiceRunning(running = true))
        assertEquals(LogKind.SERVICE, started.kind)
        assertEquals("服务启动", started.message)
        assertEquals("前台服务已创建", started.detail)
        assertEquals("服务停止", render(LogEvent.ServiceRunning(running = false)).message)
    }

    @Test
    fun bootDecision() {
        val on = render(LogEvent.BootDecision(autoStart = true, action = "android.intent.action.BOOT_COMPLETED"))
        assertEquals("开机自启：开关为开", on.message)
        assertEquals("action=android.intent.action.BOOT_COMPLETED", on.detail)

        val off = render(LogEvent.BootDecision(autoStart = false, action = "x"))
        assertEquals("开机不自启：开关为关或未设置", off.message)
    }

    @Test
    fun keepsTimestamp() {
        assertEquals(42L, render(LogEvent.ServiceRunning(true), ts = 42L).ts)
    }
}
