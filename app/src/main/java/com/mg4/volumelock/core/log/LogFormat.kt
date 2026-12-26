package com.mg4.volumelock.core.log

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 活动页里的一行：时间、原始事件码、文案和可选详情。 */
data class LogLine(
    val timestamp: String,
    val eventCode: String,
    val eventText: String,
    val detail: String?,
)

/**
 * 活动页的纯日志格式化：只拼时间与原文，不做中文映射、分组、标色或汇总。
 *
 * 输入保持 EventLogStore 的旧 → 新顺序，倒序与截取只发生在展示层。
 */
object LogFormat {

    /** 活动页最多显示的最近日志条数。 */
    private const val MAX_LINES: Int = 50

    private val TIMESTAMP: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd HH:mm:ss", Locale.US)

    /**
     * 单条日志保持事件码的磁盘写法；文案只来自 EventText。
     */
    fun format(record: LogRecord, zone: ZoneId): LogLine = LogLine(
        timestamp = Instant.ofEpochMilli(record.ts).atZone(zone).format(TIMESTAMP),
        eventCode = record.kind.stored,
        eventText = record.message,
        detail = record.detail,
    )

    /** 展示列表：最新在前，最多 [MAX_LINES] 条。 */
    fun displayLines(
        events: List<LogRecord>,
        zone: ZoneId,
    ): List<LogLine> = events.asReversed().take(MAX_LINES).map { format(it, zone) }
}
