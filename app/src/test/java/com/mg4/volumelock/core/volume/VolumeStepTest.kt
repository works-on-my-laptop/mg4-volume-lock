package com.mg4.volumelock.core.volume

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeStepTest {

    @Test
    fun stepsInsideRange() {
        assertEquals(9, VolumeStep.next(8, +1, 0, 30))
        assertEquals(7, VolumeStep.next(8, -1, 0, 30))
    }

    @Test
    fun clampsAtBounds() {
        assertEquals(30, VolumeStep.next(30, +1, 0, 30))
        assertEquals(0, VolumeStep.next(0, -1, 0, 30))
    }

    @Test
    fun respectsNonZeroMin() {
        assertEquals(15, VolumeStep.next(15, -1, 15, 30))
        assertEquals(15, VolumeStep.next(16, -5, 15, 30))
    }

    @Test
    fun degenerateRangeReturnsMin() {
        assertEquals(5, VolumeStep.next(9, +1, 5, 5))
    }
}
