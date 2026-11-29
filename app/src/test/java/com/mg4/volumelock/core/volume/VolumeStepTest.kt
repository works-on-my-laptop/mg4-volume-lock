package com.mg4.volumelock.core.volume

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeStepTest {

    private val level8 = MediaLevel(8, 0, 30)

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

    // ---- plan：端口照着做的那张单子 ----

    @Test
    fun plan_insideRange_saysWriteNext() {
        assertEquals(StepPlan.Write(level8, 9), VolumeStep.plan(level8, +1))
        assertEquals(StepPlan.Write(level8, 7), VolumeStep.plan(level8, -1))
    }

    @Test
    fun plan_atUpperBound_saysDoNothing() {
        assertEquals(StepPlan.NoChange, VolumeStep.plan(MediaLevel(30, 0, 30), +1))
    }

    @Test
    fun plan_atLowerBound_saysDoNothing() {
        assertEquals(StepPlan.NoChange, VolumeStep.plan(MediaLevel(0, 0, 30), -1))
    }

    @Test
    fun plan_respectsCarReportedBounds() {
        assertEquals(StepPlan.NoChange, VolumeStep.plan(MediaLevel(15, 15, 30), -1))
        assertEquals(StepPlan.Write(MediaLevel(15, 15, 30), 16), VolumeStep.plan(MediaLevel(15, 15, 30), +1))
    }

    @Test
    fun plan_degenerateRange_saysDoNothing() {
        assertEquals(StepPlan.NoChange, VolumeStep.plan(MediaLevel(5, 5, 5), +1))
    }

    @Test
    fun plan_withoutChannel_saysNoChannel() {
        assertEquals(StepPlan.NoChannel, VolumeStep.plan(null, +1))
    }
}
