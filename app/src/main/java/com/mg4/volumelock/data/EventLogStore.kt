package com.mg4.volumelock.data

import android.content.Context
import android.util.Log
import com.mg4.volumelock.core.log.EventCodec
import com.mg4.volumelock.core.log.LogFileInfo
import com.mg4.volumelock.core.log.LogRetention
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.log.RecentEvents
import okio.buffer
import okio.sink
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * 事件日志：logcat(E) + JSONL（按天文件，2MB 轮转）+ 界面用的最近 50 条环形缓冲。
 * 编码走 EventCodec（kotlinx.serialization JSON tree），不手写转义。
 */
class EventLogStore(private val context: Context) {

    companion object {
        private const val TAG = "VolumeLock"
        private const val PRUNE_INTERVAL_MS = 60L * 60 * 1000
    }

    private val recent = RecentEvents(50)
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "vlock-log") }
    private val dayFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
    @Volatile private var lastPruneAt = 0L

    fun log(kind: String, message: String, detail: String? = null, error: Boolean = false) {
        val event = LogEvent(System.currentTimeMillis(), kind, message, detail, error)
        recent.add(event)
        if (error) {
            Log.e(TAG, "$kind: $message${detail?.let { " | $it" } ?: ""}")
        } else {
            Log.e(TAG, "$kind: $message${detail?.let { " | $it" } ?: ""}")
        }
        io.execute { append(event) }
    }

    fun snapshot(): List<LogEvent> = recent.snapshot()

    private fun append(event: LogEvent) {
        runCatching {
            val dir = File(context.filesDir, "logs").apply { mkdirs() }
            val file = File(dir, "events-${dayFormat.format(Date(event.ts))}.jsonl")
            if (LogRetention.shouldRotate(file.length())) file.delete()
            file.sink(append = true).buffer().use { it.writeUtf8(EventCodec.encode(event)) }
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