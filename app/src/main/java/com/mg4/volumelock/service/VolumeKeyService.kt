package com.mg4.volumelock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mg4.volumelock.App
import com.mg4.volumelock.android.audio.VolumeChannel
import com.mg4.volumelock.android.input.InputExtClient
import com.mg4.volumelock.core.key.KeyEventPolicy
import com.mg4.volumelock.core.key.KeyIntent
import com.mg4.volumelock.core.key.KeyPress
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.volume.VolumeRamp
import com.mg4.volumelock.core.volume.VolumeStep
import com.mg4.volumelock.data.AppState
import com.mg4.volumelock.data.EventLogStore
import com.mg4.volumelock.data.SettingsRepository
import com.mg4.volumelock.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 前台服务：持有音量通道与按键客户端，把「消费按键 → 只写媒体组」串起来。
 *
 * 行为不变量见 AGENTS.md §4：只写 groupId=1、flags=0、回调零 IO、通道异常静默回落。
 */
class VolumeKeyService : Service() {

    companion object {
        private const val CHANNEL_ID = "vlock_service"
        private const val NOTIFICATION_ID = 1001

        private const val ACTION_START = "com.mg4.volumelock.action.START"
        private const val ACTION_STOP = "com.mg4.volumelock.action.STOP"
        private const val ACTION_SET_ENABLED = "com.mg4.volumelock.action.SET_ENABLED"
        private const val EXTRA_ENABLED = "enabled"

        fun start(context: Context) {
            val intent = Intent(context, VolumeKeyService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VolumeKeyService::class.java))
        }

        fun setEnabled(context: Context, enabled: Boolean) {
            val intent = Intent(context, VolumeKeyService::class.java)
                .setAction(ACTION_SET_ENABLED)
                .putExtra(EXTRA_ENABLED, enabled)
            context.startForegroundService(intent)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private lateinit var container: AppContainer
    private lateinit var settings: SettingsRepository
    private lateinit var logStore: EventLogStore
    private lateinit var state: AppState
    private lateinit var channel: VolumeChannel
    private lateinit var input: InputExtClient
    private lateinit var ramp: VolumeRamp

    @Volatile private var enabled = false
    @Volatile private var everReady = false
    private var mediaMin = 0
    private var mediaMax = 30

    override fun onCreate() {
        super.onCreate()
        container = (application as App).container
        settings = container.settings
        logStore = container.logStore
        state = container.state

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        channel = VolumeChannel(this, channelListener)
        input = InputExtClient(
            context = this,
            consumeDecider = { enabled && channel.isReady },
            onKey = ::onKeyPress,
            listener = inputListener,
        )
        ramp = VolumeRamp(intervalMs = 120) { direction -> step(direction, ramping = true) }

        logStore.log(LogEvent.KIND_SERVICE, "服务启动", "前台服务已创建")
        channel.start()
        input.start()

        scope.launch {
            settings.enabled.collect(::applyEnabled)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_SET_ENABLED -> {
                val value = intent.getBooleanExtra(EXTRA_ENABLED, false)
                scope.launch {
                    settings.setEnabled(value)
                    // 关闭 = 注销回调 + 停前台服务（不留常驻通知）；再打开时会被重新拉起
                    if (!value) stopSelf()
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ramp.stop()
        runCatching { input.shutdown() }
        runCatching { channel.shutdown() }
        scope.cancel()
        logStore.log(LogEvent.KIND_SERVICE, "服务停止")
        super.onDestroy()
    }

    // ---------- 开关 ----------

    private fun applyEnabled(value: Boolean) {
        if (state.enabled.value == value && this.enabled == value) return
        enabled = value
        state.enabled.value = value
        input.setEnabled(value)
        state.lockState.value = when {
            !value -> LockState.OFF
            channel.isReady -> LockState.ACTIVE
            everReady -> LockState.CHANNEL_DOWN
            else -> LockState.CONNECTING
        }
        logStore.log(LogEvent.KIND_SWITCH, if (value) "开关打开" else "开关关闭", "按键${if (value) "由本应用接管" else "交还原厂"}")
        refreshNotification()
        updateEvents()
    }

    // ---------- 按键 ----------

    private fun onKeyPress(press: KeyPress) {
        when (KeyEventPolicy.decide(press)) {
            KeyIntent.STEP_UP -> step(+1, ramping = false)
            KeyIntent.STEP_DOWN -> step(-1, ramping = false)
            KeyIntent.RAMP_UP -> ramp.start(scope, +1)
            KeyIntent.RAMP_DOWN -> ramp.start(scope, -1)
            KeyIntent.STOP_RAMP -> ramp.stop()
            KeyIntent.IGNORE -> Unit
        }
    }

    private fun step(direction: Int, ramping: Boolean) {
        channel.readVolume(VolumeChannel.GROUP_MEDIA) { current ->
            if (current < 0) return@readVolume
            val next = VolumeStep.next(current, direction, mediaMin, mediaMax)
            if (next == current) return@readVolume
            channel.writeVolume(VolumeChannel.GROUP_MEDIA, next) { ok ->
                state.mediaVolume.value = next
                logStore.log(
                    kind = if (ramping) LogEvent.KIND_RAMP else LogEvent.KIND_KEY_STEP,
                    message = "音量 $current → $next（媒体）",
                    detail = if (ramping) "长按连调" else "短按 · 步长 1",
                    error = !ok,
                )
                updateEvents()
            }
        }
    }

    // ---------- 通道 / 输入回调 ----------

    private val channelListener = object : VolumeChannel.Listener {
        override fun onReadyChanged(ready: Boolean) {
            everReady = everReady || ready
            state.lockState.value = when {
                !enabled -> LockState.OFF
                ready -> LockState.ACTIVE
                else -> LockState.CHANNEL_DOWN
            }
            if (ready) {
                readBounds()
                channel.readVolume(VolumeChannel.GROUP_MEDIA) { current ->
                    if (current >= 0) state.mediaVolume.value = current
                }
            }
            logStore.log(
                LogEvent.KIND_CHANNEL,
                if (ready) "音量通道就绪" else "音量通道断开，按键回落原厂",
                error = !ready,
            )
            refreshNotification()
            updateEvents()
        }

        override fun onError(message: String) {
            logStore.log(LogEvent.KIND_CHANNEL, "通道错误", message, error = true)
            updateEvents()
        }
    }

    private val inputListener = object : InputExtClient.Listener {
        override fun onRegisteredChanged(registered: Boolean) {
            logStore.log(
                LogEvent.KIND_CHANNEL,
                if (registered) "按键回调已注册" else "按键回调已注销",
                "codes=512,513",
            )
            updateEvents()
        }

        override fun onError(message: String) {
            logStore.log(LogEvent.KIND_CHANNEL, "按键通道错误", message, error = true)
            updateEvents()
        }
    }

    private fun readBounds() {
        channel.readBounds(VolumeChannel.GROUP_MEDIA) { min, max ->
            mediaMin = min
            mediaMax = max
            logStore.log(LogEvent.KIND_CHANNEL, "媒体组范围", "min=$min max=$max")
            updateEvents()
        }
    }

    private fun updateEvents() {
        state.events.value = logStore.snapshot()
    }

    // ---------- 通知 ----------

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "音量锁", NotificationManager.IMPORTANCE_LOW)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("音量锁")
            .setContentText(if (enabled) "已开启 · 只调媒体音量" else "已关闭 · 按键为原厂行为")
            .setOngoing(true)
            .build()

    private fun refreshNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }
}