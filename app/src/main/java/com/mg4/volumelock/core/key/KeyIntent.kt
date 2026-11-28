package com.mg4.volumelock.core.key

/** 一个按键事件该做什么（由纯逻辑判定，便于单测）。 */
enum class KeyIntent {
    STEP_UP,
    STEP_DOWN,
    RAMP_UP,
    RAMP_DOWN,
    STOP_RAMP,
    IGNORE,
}
