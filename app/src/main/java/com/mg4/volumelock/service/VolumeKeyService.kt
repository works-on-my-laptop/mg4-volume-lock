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
import com.mg4.volumelock.core.log.LogEvent
import com.mg4.volumelock.core.session.TakeoverFact
import com.mg4.volumelock.core.session.TakeoverSession
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.core.volume.MediaLevel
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
 * 前台服务：只做 Android 的生命周期与接线——起来、绑通道、绑按键回调、关机。
 *
 * 顺序与判断都交给 [TakeoverSession]：服务只把适配器报来的事实转发给它，再把它的
 * 出口接到事件日志、界面读数与通知上。本类不再持有连调、不推界面状态、不拼文案。
 *
 * 行为不变量：只写 groupId=1、flags=0、回调零 IO、通道异常静默回落。
 */
class VolumeKeyService : Service() {

    companion object {
        private const val CHANNEL_ID = "vlock_service"
        private const val NOTIFICATION_ID = 1001

        private const val ACTION_START = "com.mg4.volumelock.action.START"
        private const val ACTION_SET_ENABLED = "com.mg4.volumelock.action.SET_ENABLED"
        private const val EXTRA_ENABLED = "enabled"

        fun start(context: Context) {
            val intent = Intent(context, VolumeKeyService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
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
    private lateinit var takeover: TakeoverState
    private lateinit var channel: VolumeChannel
    private lateinit var input: InputExtClient
    private lateinit var session: TakeoverSession

    override fun onCreate() {
        super.onCreate()
        container = (application as App).container
        settings = container.settings
        logStore = container.logStore
        state = container.state
        takeover = container.takeover

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        channel = VolumeChannel(this, channelListener)
        input = InputExtClient(
            context = this,
            consumeDecider = { takeover.shouldConsume },
            onKey = { press -> session.onKeyPress(press) },
            listener = inputListener,
        )
        session = TakeoverSession(
            port = channel,
            keys = input,
            takeover = takeover,
            scope = scope,
            sink = sink,
        )

        logStore.log(LogEvent.ServiceRunning(running = true))
        channel.start()
        input.start()

        scope.launch {
            settings.enabled.collect { value -> session.setEnabled(value) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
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
        // 先停连调，再拆通道：反过来连调会往一条正在断的通道里写
        session.stop()
        runCatching { input.shutdown() }
        runCatching { channel.shutdown() }
        scope.cancel()
        logStore.log(LogEvent.ServiceRunning(running = false))
        super.onDestroy()
    }

    // ---------- 会话的出口 ----------

    private val sink = object : TakeoverSession.Sink {
        override fun event(event: LogEvent) = logStore.log(event)

        override fun level(level: MediaLevel) {
            state.mediaLevel.value = level
        }

        override fun takeoverChanged() = refreshNotification()
    }

    // ---------- 适配器的入口 ----------

    private val channelListener = object : VolumeChannel.Listener {
        override fun onReadyChanged(ready: Boolean) {
            session.on(TakeoverFact.ChannelReady(ready))
        }

        override fun onError(message: String) {
            session.on(TakeoverFact.ChannelFailed(message))
        }
    }

    private val inputListener = object : InputExtClient.Listener {
        override fun onRegisteredChanged(registered: Boolean) {
            session.on(TakeoverFact.KeysRegistered(registered))
        }

        override fun onError(message: String) {
            session.on(TakeoverFact.KeyChannelFailed(message))
        }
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
            .setContentText(if (takeover.enabled.value) "已开启 · 只调媒体音量" else "已关闭 · 按键为原厂行为")
            .setOngoing(true)
            .build()

    private fun refreshNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }
}
