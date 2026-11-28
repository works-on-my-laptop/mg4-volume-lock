package com.mg4.volumelock.core.state

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsumePolicyTest {

    @Test
    fun consumesOnlyWhenEnabledAndChannelReady() {
        assertTrue(ConsumePolicy.shouldConsume(enabled = true, channelReady = true))
        assertFalse(ConsumePolicy.shouldConsume(enabled = true, channelReady = false))
        assertFalse(ConsumePolicy.shouldConsume(enabled = false, channelReady = true))
        assertFalse(ConsumePolicy.shouldConsume(enabled = false, channelReady = false))
    }
}
