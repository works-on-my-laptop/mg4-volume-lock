package com.mg4.volumelock.core.key

/**
 * 按键事件 → 意图。
 *
 * 实测：inputext 不注入 repeat；长按是
 *   DOWN(flags=0) → DOWN(flags=128) → UP(flags=128)
 * 所以：短按走一步、长按确认启动连调、UP 停止连调。
 */
object KeyEventPolicy {

    fun decide(event: KeyPress): KeyIntent {
        if (event.code != KeyPress.KEY_VOLUME_UP && event.code != KeyPress.KEY_VOLUME_DOWN) {
            return KeyIntent.IGNORE
        }
        return when (event.action) {
            KeyPress.ACTION_UP -> KeyIntent.STOP_RAMP
            KeyPress.ACTION_DOWN -> {
                val up = event.code == KeyPress.KEY_VOLUME_UP
                if (event.flags and KeyPress.FLAG_LONG_PRESS != 0) {
                    if (up) KeyIntent.RAMP_UP else KeyIntent.RAMP_DOWN
                } else {
                    if (up) KeyIntent.STEP_UP else KeyIntent.STEP_DOWN
                }
            }
            else -> KeyIntent.IGNORE
        }
    }
}
