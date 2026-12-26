package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** 活动页的日志格式化：完整月-日时间 + 原始事件码与原文，最新在前、最多 50 条。 */
class LogFormatTest {

    private val shanghai = ZoneId.of("Asia/Shanghai")

    private fun millis(iso: String): Long = Instant.parse(iso).toEpochMilli()

    private fun record(
        message: String,
        detail: String? = null,
        kind: LogKind = LogKind.CHANNEL,
        ts: Long = millis("2026-12-14T02:21:09Z"),
        error: Boolean = false,
    ) = LogRecord(
        ts = ts,
        kind = kind,
        message = message,
        detail = detail,
        error = error,
    )

    @Test
    fun timestampUsesMonthDayClockAndInjectedZone() {
        val ts = millis("2026-12-14T02:21:09Z")
        val record = record("开关打开", detail = "按键由本应用接管", ts = ts)

        assertEquals("12-14 10:21:09", LogFormat.format(record, shanghai).timestamp)
        assertEquals("12-14 02:21:09", LogFormat.format(record, ZoneId.of("UTC")).timestamp)
        // 跨到前一天的时区也由注入的 ZoneId 决定。
        assertEquals(
            "12-13 21:21:09",
            LogFormat.format(record, ZoneId.of("America/New_York")).timestamp,
        )
    }

    @Test
    fun crossDayAndCrossYearDatesStayDistinguishable() {
        val lateDay = record("a", ts = millis("2026-12-14T15:59:59Z"))
        val nextDay = record("b", ts = millis("2026-12-14T16:00:00Z"))
        assertEquals("12-14 23:59:59", LogFormat.format(lateDay, shanghai).timestamp)
        assertEquals("12-15 00:00:00", LogFormat.format(nextDay, shanghai).timestamp)

        val yearEnd = record("c", ts = millis("2026-12-31T15:59:59Z"))
        val newYear = record("d", ts = millis("2026-12-31T16:00:00Z"))
        assertEquals("12-31 23:59:59", LogFormat.format(yearEnd, shanghai).timestamp)
        assertEquals("01-01 00:00:00", LogFormat.format(newYear, shanghai).timestamp)
        assertNotEquals(
            LogFormat.format(yearEnd, shanghai).timestamp,
            LogFormat.format(newYear, shanghai).timestamp,
        )
    }

    @Test
    fun formattedRowsExposeRawCodeEventTextAndOptionalDetailSeparately() {
        val withDetail = record(
            "音量 12 → 13（媒体）",
            detail = "短按 · 步长 1",
            kind = LogKind.KEY_STEP,
        )
        assertEquals("key_step", LogFormat.format(withDetail, shanghai).eventCode)
        assertEquals("音量 12 → 13（媒体）", LogFormat.format(withDetail, shanghai).eventText)
        assertEquals("短按 · 步长 1", LogFormat.format(withDetail, shanghai).detail)

        val withoutDetail = record("服务停止", detail = null, kind = LogKind.SERVICE)
        assertEquals("service", LogFormat.format(withoutDetail, shanghai).eventCode)
        assertEquals("服务停止", LogFormat.format(withoutDetail, shanghai).eventText)
        assertEquals(null, LogFormat.format(withoutDetail, shanghai).detail)
    }

    @Test
    fun bodyUsesEveryStoredKindCodeAndDoesNotAddErrorMarker() {
        val ramp = record("音量 12 → 13（媒体）", detail = "长按连调", kind = LogKind.RAMP)
        assertEquals("ramp", LogFormat.format(ramp, shanghai).eventCode)
        assertEquals("音量 12 → 13（媒体）", LogFormat.format(ramp, shanghai).eventText)
        assertEquals("长按连调", LogFormat.format(ramp, shanghai).detail)

        val switched = record("开关打开", detail = "按键由本应用接管", kind = LogKind.SWITCH)
        assertEquals("switch", LogFormat.format(switched, shanghai).eventCode)
        assertEquals("开关打开", LogFormat.format(switched, shanghai).eventText)
        assertEquals("按键由本应用接管", LogFormat.format(switched, shanghai).detail)

        val plain = record("通道错误", detail = "binder 已死亡")
        val error = record("通道错误", detail = "binder 已死亡", error = true)

        assertEquals("channel", LogFormat.format(plain, shanghai).eventCode)
        assertEquals("通道错误", LogFormat.format(plain, shanghai).eventText)
        assertEquals("binder 已死亡", LogFormat.format(plain, shanghai).detail)
        assertEquals(
            LogFormat.format(plain, shanghai),
            LogFormat.format(error, shanghai),
        )
    }

    @Test
    fun displayLinesAreNewestFirst() {
        val events = listOf(
            record("事件 1", ts = 1_000L),
            record("事件 2", ts = 2_000L),
            record("事件 3", ts = 3_000L),
        )

        val lines = LogFormat.displayLines(events, shanghai)

        assertEquals(
            listOf("事件 3", "事件 2", "事件 1"),
            lines.map { it.eventText },
        )
    }

    @Test
    fun displayLinesShowTheMostRecentFifty() {
        val events = (0 until 80).map { i ->
            record("e$i", ts = 1_000L + i)
        }

        val lines = LogFormat.displayLines(events, shanghai)

        assertEquals(50, lines.size)
        assertEquals("e79", lines.first().eventText)
        assertEquals("e30", lines.last().eventText)

        // 输入仍是旧 → 新，格式化不改变调用方手里的顺序。
        assertEquals((0 until 80).map { "e$it" }, events.map { it.message })
    }

    @Test
    fun displayLinesHandleEmptyInput() {
        assertTrue(LogFormat.displayLines(emptyList(), shanghai).isEmpty())
    }

    @Test
    fun eventTextOutputIsUsedVerbatim() {
        val ts = millis("2026-12-14T02:21:09Z")
        val stepped = EventText.render(
            LogEvent.Stepped(from = 12, to = 13, ramping = false),
            ts,
        )

        val line = LogFormat.format(stepped, shanghai)

        assertEquals("12-14 10:21:09", line.timestamp)
        assertEquals("key_step", line.eventCode)
        assertEquals("音量 12 → 13（媒体）", line.eventText)
        assertEquals("短按 · 步长 1", line.detail)

        val channelDown = EventText.render(LogEvent.ChannelChanged(ready = false), ts)
        assertEquals("channel", LogFormat.format(channelDown, shanghai).eventCode)
        assertEquals("音量通道断开，按键回落原厂", LogFormat.format(channelDown, shanghai).eventText)

        val ramped = EventText.render(
            LogEvent.Stepped(from = 12, to = 13, ramping = true),
            ts,
        )
        assertEquals("ramp", LogFormat.format(ramped, shanghai).eventCode)
        assertEquals("音量 12 → 13（媒体）", LogFormat.format(ramped, shanghai).eventText)
        assertEquals("长按连调", LogFormat.format(ramped, shanghai).detail)
        val service = EventText.render(LogEvent.ServiceRunning(running = true), ts)
        assertEquals("service", LogFormat.format(service, shanghai).eventCode)
        assertEquals("服务启动", LogFormat.format(service, shanghai).eventText)
        assertEquals("前台服务已创建", LogFormat.format(service, shanghai).detail)
        val switched = EventText.render(LogEvent.Switched(on = true), ts)
        assertEquals("switch", LogFormat.format(switched, shanghai).eventCode)
        assertEquals("开关打开", LogFormat.format(switched, shanghai).eventText)
        assertEquals("按键由本应用接管", LogFormat.format(switched, shanghai).detail)
    }
}
