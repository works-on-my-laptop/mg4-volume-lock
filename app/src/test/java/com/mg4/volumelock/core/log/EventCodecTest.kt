package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCodecTest {

    @Test
    fun roundTrip_preservesFields() {
        val event = LogEvent(
            ts = 1_700_000_000_000,
            kind = LogEvent.KIND_CHANNEL,
            message = "通道断开",
            detail = "重连中（每 3s）",
            error = true,
        )
        val decoded = EventCodec.decode(EventCodec.encode(event).trim())
        assertEquals(event, decoded)
    }

    @Test
    fun escapesSpecialCharacters() {
        val messy = "带 \"引号\" 和 \\反斜杠\\ 以及\n换行"
        val line = EventCodec.encode(LogEvent(1, LogEvent.KIND_SERVICE, messy)).trim()
        assertTrue(line.startsWith("{"))
        assertEquals(messy, EventCodec.decode(line)?.message)
    }

    @Test
    fun badInputReturnsNull() {
        assertNull(EventCodec.decode("not json"))
        assertNull(EventCodec.decode("{}"))
    }
}
