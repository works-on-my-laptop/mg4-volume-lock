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

    /**
     * 只记账的端口：媒体组怎么变、判定怎么推，是 [VolumeStep] 与端口的活。
     * 这里要测的是步进器的节奏与投递，所以假端口只回答「你喊了几次、喊的什么」。
     */
    private class FakePort(
        var reply: StepResult = StepResult.Unavailable,
        var sampleReply: StepResult = StepResult.Unavailable,
    ) : MediaVolumePort {

        val steps = mutableListOf<Int>()
        var samples = 0

        override fun step(direction: Int, onResult: (StepResult) -> Unit) {
            steps += direction
            onResult(reply)
        }

        override fun sample(onResult: (StepResult) -> Unit) {
            samples += 1
            onResult(sampleReply)
        }
    }

    private class Recorder : MediaStepper.Observer {
        val seen = mutableListOf<Pair<StepResult, Boolean>>()

        override fun onStep(result: StepResult, ramping: Boolean) {
            seen += result to ramping
        }
    }

    private val level8 = MediaLevel(8, 0, 30)
    private val level9 = MediaLevel(9, 0, 30)

    @Test
    fun shortPress_forwardsOneStep_andMarksItNotRamping() = runTest {
        val applied = StepResult.Applied(level8, level9)
        val port = FakePort(reply = applied)
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.step(+1)

        assertEquals(listOf(1), port.steps)
        assertEquals(listOf<Pair<StepResult, Boolean>>(applied to false), observer.seen)
    }

    @Test
    fun stepDown_forwardsNegativeDirection() = runTest {
        val port = FakePort()
        val stepper = MediaStepper(port, backgroundScope, observer = Recorder())

        stepper.step(-1)

        assertEquals(listOf(-1), port.steps)
    }

    @Test
    fun twoQuickPresses_bothReachThePort() = runTest {
        val port = FakePort()
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.step(+1)
        stepper.step(+1)

        assertEquals(listOf(1, 1), port.steps)
        assertEquals(2, observer.seen.size)
    }

    @Test
    fun writeFailure_isForwardedAsIs() = runTest {
        val failed = StepResult.WriteFailed(level8, 9)
        val port = FakePort(reply = failed)
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.step(+1)

        assertEquals(failed, observer.seen.single().first)
        assertEquals(false, observer.seen.single().second)
    }

    @Test
    fun unavailableChannel_isForwardedAsIs() = runTest {
        val port = FakePort(reply = StepResult.Unavailable)
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.step(-1)

        assertEquals(StepResult.Unavailable, observer.seen.single().first)
    }

    @Test
    fun ramp_ticksEveryInterval_untilStopped() = runTest {
        val port = FakePort()
        val stepper = MediaStepper(port, backgroundScope, rampIntervalMs = 120, observer = Recorder())

        stepper.startRamp(+1)
        runCurrent()
        assertEquals(0, port.steps.size) // 第一拍在 delay 之后

        advanceTimeBy(121)
        assertEquals(listOf(1), port.steps)

        advanceTimeBy(240)
        assertEquals(listOf(1, 1, 1), port.steps)

        stepper.stopRamp()
        advanceTimeBy(1000)
        assertEquals(3, port.steps.size)
    }

    @Test
    fun rampTicks_areMarkedRamping() = runTest {
        val port = FakePort(reply = StepResult.Applied(level9, level8))
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, rampIntervalMs = 100, observer = observer)

        stepper.startRamp(-1)
        advanceTimeBy(101)
        stepper.stopRamp()

        assertEquals(listOf(-1), port.steps)
        assertEquals(true, observer.seen.single().second)
    }

    @Test
    fun refresh_samplesOnce_andForwardsWhatThePortReads() = runTest {
        val refreshed = StepResult.Refreshed(MediaLevel(12, 0, 30))
        val port = FakePort(sampleReply = refreshed)
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.refresh()

        assertEquals(1, port.samples)
        assertTrue(port.steps.isEmpty())
        assertEquals(listOf<Pair<StepResult, Boolean>>(refreshed to false), observer.seen)
    }

    /** 端口读不到时不回报：刷新不是按键，不该在事件里留一条「本次按键未生效」。 */
    @Test
    fun refresh_whenPortSaysNothing_reportsNothing() = runTest {
        val port = object : MediaVolumePort {
            override fun step(direction: Int, onResult: (StepResult) -> Unit) = Unit
            override fun sample(onResult: (StepResult) -> Unit) = Unit
        }
        val observer = Recorder()
        val stepper = MediaStepper(port, backgroundScope, observer = observer)

        stepper.refresh()

        assertTrue(observer.seen.isEmpty())
    }
}
