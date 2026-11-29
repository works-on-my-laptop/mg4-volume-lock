package com.mg4.volumelock.data

import android.content.Context
import android.util.Log
import com.mg4.volumelock.core.log.EventCodec
import com.mg4.volumelock.core.log.EventText
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.log.LogFileInfo
import com.mg4.volumelock.core.log.LogRecord
import com.mg4.volumelock.core.log.LogRetention
import com.mg4.volumelock.core.log.RecentEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.buffer
import okio.sink
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * 事件日志：一份渲染结果，三处落地——界面最近 50 条、logcat、JSONL（按天文件，2MB 轮转）。
 *
 * 调用方只说「发生了什么」（[LogEvent]），文案由 [EventText] 统一渲染；记完就更新
 * [events]，界面直接订阅，**没有人需要记得再推一次快照**。
 */
class EventLogStore(private val context: Context) {

    companion object {
        private const val TAG = "VolumeLock"
        private const val PRUNE_INTERVAL_MS = 60L * 60 * 1000
    }

    private val recent = RecentEvents(50)
    private val _events = MutableStateFlow<List<LogRecord>>(emptyList())

    /** 最近事件（旧 → 新）：记一条就变，界面直接订阅。 */
    val events: StateFlow<List<LogRecord>> = _events.asStateFlow()

    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "vlock-log") }
    private val dayFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
    @Volatile private var lastPruneAt = 0L

    fun log(event: LogEvent) {
        val record = EventText.render(event, System.currentTimeMillis())
        recent.add(record)
        _events.value = recent.snapshot()
        val line = "${record.kind.stored}: ${record.message}" + (record.detail?.let { " | $it" } ?: "")
        // 一律用 Log.e：车机把全局日志级别压到 Error（persist.log.tag=E），Info/Debug 会被丢掉。别改成 Log.i。
        Log.e(TAG, line)
        io.execute { append(record) }
    }

    private fun append(record: LogRecord) {
        runCatching {
            val dir = File(context.filesDir, "logs").apply { mkdirs() }
            val file = File(dir, "events-${dayFormat.format(Date(record.ts))}.jsonl")
            if (LogRetention.shouldRotate(file.length())) file.delete()
            file.sink(append = true).buffer().use { it.writeUtf8(EventCodec.encode(record)) }
            pruneIfDue(dir)
        }
    }

    /** 每小时最多扫一次：按保留策略删除过期/超量的日志文件。 */
    private fun pruneIfDue(dir: File) {
        val now = System.currentTimeMillis()
        if (now - lastPruneAt < PRUNE_INTERVAL_MS) return
        lastPruneAt = now
        val files = dir.listFiles { f -> f.isFile && f.name.startsWith("events-") && f.name.endsWith(".jsonl") }
            ?.map { LogFileInfo(it.name, it.length(), it.lastModified()) }
            ?: return
        LogRetention.filesToDelete(files, now).forEach { name -> runCatching { File(dir, name).delete() } }
    }

    fun shutdown() {
        io.shutdown()
    }
}
