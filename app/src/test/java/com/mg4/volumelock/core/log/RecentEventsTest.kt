package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentEventsTest {

    private fun event(i: Int) = LogEvent(i.toLong(), LogEvent.KIND_KEY_STEP, "e$i")

    @Test
    fun keepsOnlyLatestWithinCapacity() {
        val recent = RecentEvents(capacity = 3)
        repeat(5) { recent.add(event(it)) }
        assertEquals(listOf(event(2), event(3), event(4)), recent.snapshot())
    }

    @Test
    fun emptyByDefault() {
        assertEquals(emptyList<LogEvent>(), RecentEvents(50).snapshot())
    }
}
