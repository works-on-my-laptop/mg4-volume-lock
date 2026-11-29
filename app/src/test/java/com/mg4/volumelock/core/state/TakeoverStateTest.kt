package com.mg4.volumelock.core.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 接管状态的全部组合：开关 × 通道就绪 × 曾经就绪 / 曾经失败。
 *
 * 这张表以前散在服务的两个方法里、没有任何测试；现在它是这个模块唯一的对外约定。
 */
class TakeoverStateTest {

    @Test
    fun startsOff() {
        val takeover = TakeoverState()
        assertEquals(LockState.OFF, takeover.state.value)
        assertFalse(takeover.enabled.value)
        assertFalse(takeover.shouldConsume)
    }

    @Test
    fun enabledBeforeFirstAttempt_isConnecting() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        assertEquals(LockState.CONNECTING, takeover.state.value)
        assertFalse(takeover.shouldConsume)
    }

    @Test
    fun channelReady_activatesAndConsumes() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markReady()
        assertEquals(LockState.ACTIVE, takeover.state.value)
        assertTrue(takeover.shouldConsume)
    }

    /** Q1 定案：开关开着但一直连不上，界面直接说「通道异常」，不无限转圈。 */
    @Test
    fun failedBeforeEverReady_isChannelDown_notConnecting() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markFailed()
        assertEquals(LockState.CHANNEL_DOWN, takeover.state.value)
        assertFalse(takeover.shouldConsume)
    }

    @Test
    fun lostAfterReady_isChannelDownAndStopsConsuming() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markReady()
        takeover.markLost()
        assertEquals(LockState.CHANNEL_DOWN, takeover.state.value)
        assertFalse(takeover.shouldConsume)
    }

    @Test
    fun reconnectsAfterLoss_backToActive() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markReady()
        takeover.markLost()
        takeover.markReady()
        assertEquals(LockState.ACTIVE, takeover.state.value)
        assertTrue(takeover.shouldConsume)
    }

    @Test
    fun recoversAfterFailure_backToActive() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markFailed()
        takeover.markReady()
        assertEquals(LockState.ACTIVE, takeover.state.value)
        assertTrue(takeover.shouldConsume)
    }

    @Test
    fun disabled_isAlwaysOff_andNeverConsumes() {
        val takeover = TakeoverState()
        takeover.markReady()
        assertEquals(LockState.OFF, takeover.state.value)
        assertFalse(takeover.shouldConsume)

        takeover.setEnabled(true)
        takeover.setEnabled(false)
        assertEquals(LockState.OFF, takeover.state.value)
        assertFalse(takeover.shouldConsume)
    }

    /** 关掉再打开：服务与通道都重建过，界面必须从「连接中」重新开始，不能拿上一次的结论。 */
    @Test
    fun switchCycleStartsFromConnectingAgain() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markReady()
        takeover.setEnabled(false)
        assertEquals(LockState.OFF, takeover.state.value)

        takeover.setEnabled(true)
        assertEquals(LockState.CONNECTING, takeover.state.value)
        assertFalse(takeover.shouldConsume)
    }

    @Test
    fun switchCycleAfterFailure_alsoStartsFromConnecting() {
        val takeover = TakeoverState()
        takeover.setEnabled(true)
        takeover.markFailed()
        takeover.setEnabled(false)
        takeover.setEnabled(true)
        assertEquals(LockState.CONNECTING, takeover.state.value)
    }
}
