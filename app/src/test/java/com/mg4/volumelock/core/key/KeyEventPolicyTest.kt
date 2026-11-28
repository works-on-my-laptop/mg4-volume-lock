package com.mg4.volumelock.core.key

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyEventPolicyTest {

    private fun down(code: Int, flags: Int = 0) =
        KeyPress(code = code, action = KeyPress.ACTION_DOWN, flags = flags, repeat = 0)

    private fun up(code: Int, flags: Int = 0) =
        KeyPress(code = code, action = KeyPress.ACTION_UP, flags = flags, repeat = 0)

    @Test
    fun shortDownUp_mapsToStepThenStop() {
        assertEquals(KeyIntent.STEP_UP, KeyEventPolicy.decide(down(KeyPress.KEY_VOLUME_UP)))
        assertEquals(KeyIntent.STEP_DOWN, KeyEventPolicy.decide(down(KeyPress.KEY_VOLUME_DOWN)))
        assertEquals(KeyIntent.STOP_RAMP, KeyEventPolicy.decide(up(KeyPress.KEY_VOLUME_UP)))
    }

    @Test
    fun longPressDown_mapsToRamp() {
        assertEquals(
            KeyIntent.RAMP_UP,
            KeyEventPolicy.decide(down(KeyPress.KEY_VOLUME_UP, KeyPress.FLAG_LONG_PRESS)),
        )
        assertEquals(
            KeyIntent.RAMP_DOWN,
            KeyEventPolicy.decide(down(KeyPress.KEY_VOLUME_DOWN, KeyPress.FLAG_LONG_PRESS)),
        )
    }

    @Test
    fun otherKeys_ignored() {
        assertEquals(KeyIntent.IGNORE, KeyEventPolicy.decide(down(516)))
        assertEquals(KeyIntent.IGNORE, KeyEventPolicy.decide(down(KeyPress.KEY_VOLUME_UP).copy(action = 2)))
    }
}
