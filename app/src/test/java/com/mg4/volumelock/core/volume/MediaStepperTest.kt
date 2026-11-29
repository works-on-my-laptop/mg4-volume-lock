package com.mg4.volumelock.core.volume

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MediaStepperTest {

    /** 内存里的媒体组：记录每一次进出通道线程与每一次写入。 */
    private class FakePort(
        var level: Int = 8,
        var min: Int = 0,
        var max: Int = 30,
        var available: Boolean = true,
        var writeOk: Boolean = true,
    ) : MediaVolumePort {

        val ops = mutableListOf<String>()
        val writes = mutableListOf<Int>()

        override fun onChannelThread(block: () -> Unit) {
            ops += "enter"
            block()
            ops += "exit"
        }

        override fun read(): MediaLevel? {
            ops += "read"
            return if (available) MediaLevel(level, min, max) else null
        }

        override fun write(value: Int): Boolean {
            ops += "write"
            writes += value
            if (writeOk) level = value
            return writeOk
        }
    }

    private class Recorder : MediaStepper.Observer {
        val results = mutableListOf<StepResult>()
        override fun onStep(result: StepResult) {
            results += result
        }
    }

    @Test
    fun shortPress_readsAndWritesInOneChannelTurn() = runTest {
        val port = FakePort(level = 8)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = recorder)

        stepper.step(+1)

        assertEquals(listOf(9), port.writes)
        assertEquals(listOf("enter", "read", "write", "exit"), port.ops)
        val applied = recorder.results.single() as StepResult.Applied
        assertEquals(8, applied.from.value)
        assertEquals(9, applied.to.value)
        assertEquals(false, applied.ramping)
    }

    @Test
    fun twoQuickSteps_neverInterleave() = runTest {
        val port = FakePort(level = 10)
        val stepper = MediaStepper(port, backgroundScope, observer = Recorder())

        stepper.step(+1)
        stepper.step(+1)

        // 每一拍各自完整进出通道线程；第二拍读到的是第一拍写回的值
        assertEquals(listOf(11, 12), port.writes)
        assertEquals(
            listOf("enter", "read", "write", "exit", "enter", "read", "write", "exit"),
            port.ops,
        )
    }

    @Test
    fun stepAtUpperBound_doesNotWrite() = runTest {
        val port = FakePort(level = 30)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = recorder)

        stepper.step(+1)

        assertTrue(port.writes.isEmpty())
        assertTrue(recorder.results.isEmpty())
        assertEquals(listOf("enter", "read", "exit"), port.ops)
    }

    @Test
    fun writeFailure_keepsLevelAndReportsFailure() = runTest {
        val port = FakePort(level = 8, writeOk = false)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = recorder)

        stepper.step(+1)

        assertEquals(8, port.level) // 车机没接受，真实值不变
        val failed = recorder.results.single() as StepResult.WriteFailed
        assertEquals(8, failed.from.value)
        assertEquals(9, failed.attempted)
    }

    @Test
    fun unavailableChannel_reportsUnavailable_andWritesNothing() = runTest {
        val port = FakePort(available = false)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = recorder)

        stepper.step(-1)

        assertTrue(port.writes.isEmpty())
        val unavailable = recorder.results.single() as StepResult.Unavailable
        assertEquals(false, unavailable.ramping)
    }

    @Test
    fun respectsCarReportedBounds() = runTest {
        val port = FakePort(level = 15, min = 15, max = 30)
        val stepper = MediaStepper(port, backgroundScope, observer = Recorder())

        stepper.step(-1) // 已经在 min

        assertTrue(port.writes.isEmpty())
    }

    @Test
    fun ramp_ticksEveryInterval_untilStopped() = runTest {
        val port = FakePort(level = 8)
        val stepper = MediaStepper(port, backgroundScope, rampIntervalMs = 120, observer = Recorder())

        stepper.startRamp(+1)
        runCurrent()
        assertEquals(0, port.writes.size) // 第一拍在 delay 之后

        advanceTimeBy(121)
        assertEquals(listOf(9), port.writes)

        advanceTimeBy(240)
        assertEquals(listOf(9, 10, 11), port.writes)

        stepper.stopRamp()
        advanceTimeBy(1000)
        assertEquals(3, port.writes.size)
    }

    @Test
    fun rampTicks_reportedAsRamping() = runTest {
        val port = FakePort(level = 8)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, rampIntervalMs = 100, observer = recorder)

        stepper.startRamp(-1)
        advanceTimeBy(101)
        stepper.stopRamp()

        val applied = recorder.results.single() as StepResult.Applied
        assertEquals(true, applied.ramping)
    }

    @Test
    fun refresh_publishesCurrentLevel() = runTest {
        val port = FakePort(level = 12, min = 0, max = 30)
        val recorder = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = recorder)

        stepper.refresh()

        val refreshed = recorder.results.single() as StepResult.Refreshed
        assertEquals(MediaLevel(12, 0, 30), refreshed.level)
        assertTrue(port.writes.isEmpty())
    }
}
