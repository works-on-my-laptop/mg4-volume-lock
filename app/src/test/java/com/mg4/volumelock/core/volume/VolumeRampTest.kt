package com.mg4.volumelock.core.volume

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VolumeRampTest {

    @Test
    fun ramp_ticksEveryInterval_andStops() = runTest {
        val steps = mutableListOf<Int>()
        val ramp = VolumeRamp(intervalMs = 120) { steps.add(it) }

        ramp.start(backgroundScope, direction = +1)
        runCurrent()
        assertTrue(ramp.isRunning)
        assertEquals(0, steps.size) // 第一拍是 delay 之后

        advanceTimeBy(121)
        assertEquals(listOf(1), steps)

        advanceTimeBy(240)
        assertEquals(listOf(1, 1, 1), steps)

        ramp.stop()
        assertFalse(ramp.isRunning)

        advanceTimeBy(1000)
        assertEquals(3, steps.size) // 停止后不再增加
    }

    @Test
    fun startIsIdempotent_andZeroDirectionIgnored() = runTest {
        val steps = mutableListOf<Int>()
        val ramp = VolumeRamp(intervalMs = 100) { steps.add(it) }

        ramp.start(backgroundScope, direction = 0)
        runCurrent()
        assertFalse(ramp.isRunning)

        ramp.start(backgroundScope, direction = -1)
        ramp.start(backgroundScope, direction = -1)
        advanceTimeBy(250)
        assertEquals(listOf(-1, -1), steps) // 不会双倍连发

        ramp.stop()
    }
}
