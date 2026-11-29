package com.mg4.volumelock.core.log

/** 渲染好的一条事件：界面列表与 JSONL 共用这一份，不再各写一遍文案。 */
data class LogRecord(
    val ts: Long,
    val kind: LogKind,
    val message: String,
    val detail: String? = null,
    val error: Boolean = false,
)
