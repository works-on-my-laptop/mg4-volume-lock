package com.mg4.volumelock.core.log

/** 界面用的最近事件环形缓冲：最多保留 [capacity] 条（布局定稿：最近 50 条）。 */
class RecentEvents(private val capacity: Int = 50) {

    private val items = ArrayDeque<LogRecord>(capacity)

    @Synchronized
    fun add(event: LogRecord) {
        items.addLast(event)
        while (items.size > capacity) items.removeFirst()
    }

    @Synchronized
    fun snapshot(): List<LogRecord> = items.toList()
}
