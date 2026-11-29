package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentEventsTest {

    private fun record(i: Int) = LogRecord(i.toLong(), LogKind.KEY_STEP, "e$i")

    @Test
    fun keepsOnlyLatestWithinCapacity() {
        val recent = RecentEvents(capacity = 3)
        repeat(5) { recent.add(record(it)) }
        assertEquals(listOf(record(2), record(3), record(4)), recent.snapshot())
    }

    @Test
    fun emptyByDefault() {
        assertEquals(emptyList<LogRecord>(), RecentEvents(50).snapshot())
    }
}
