package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCodecTest {

    @Test
    fun roundTrip_preservesFields() {
        val record = LogRecord(
            ts = 1_700_000_000_000,
            kind = LogKind.CHANNEL,
            message = "通道断开",
            detail = "重连中（每 3s）",
            error = true,
        )
        assertEquals(record, EventCodec.decode(EventCodec.encode(record).trim()))
    }

    /** 磁盘上的 kind 值与历史日志保持一致：只许新增种类，不许改旧值。 */
    @Test
    fun kindIsStoredWithHistoricalValues() {
        val line = EventCodec.encode(LogRecord(1, LogKind.KEY_STEP, "x")).trim()
        assertTrue(line.contains("\"kind\":\"key_step\""))
    }

    @Test
    fun escapesSpecialCharacters() {
        val messy = "带 \"引号\" 和 \\反斜杠\\ 以及\n换行"
        val line = EventCodec.encode(LogRecord(1, LogKind.SERVICE, messy)).trim()
        assertTrue(line.startsWith("{"))
        assertEquals(messy, EventCodec.decode(line)?.message)
    }

    @Test
    fun badInputReturnsNull() {
        assertNull(EventCodec.decode("not json"))
        assertNull(EventCodec.decode("{}"))
        assertNull(EventCodec.decode("{\"ts\":1,\"kind\":\"unknown_kind\"}"))
    }
}
