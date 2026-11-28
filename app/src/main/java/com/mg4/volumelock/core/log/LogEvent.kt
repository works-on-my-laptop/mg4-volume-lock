package com.mg4.volumelock.core.log

/** 一条事件日志（界面与 JSONL 共用）。 */
data class LogEvent(
    val ts: Long,
    val kind: String,
    val message: String,
    val detail: String? = null,
    val error: Boolean = false,
) {
    companion object {
        const val KIND_KEY_STEP = "key_step"
        const val KIND_RAMP = "ramp"
        const val KIND_CHANNEL = "channel"
        const val KIND_SERVICE = "service"
        const val KIND_SWITCH = "switch"
    }
}
