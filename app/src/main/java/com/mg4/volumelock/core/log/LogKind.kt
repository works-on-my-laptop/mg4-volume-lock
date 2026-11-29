package com.mg4.volumelock.core.log

/**
 * 事件种类：界面据此决定用不用错误色，JSONL 按 [stored] 落盘。
 *
 * [stored] 是磁盘上的历史值——只许新增，不许改，改了旧日志就对不上。
 */
enum class LogKind(val stored: String) {
    KEY_STEP("key_step"),
    RAMP("ramp"),
    CHANNEL("channel"),
    SERVICE("service"),
    SWITCH("switch"),
    ;

    companion object {
        fun fromStored(value: String?): LogKind? = entries.firstOrNull { it.stored == value }
    }
}
