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
import com.mg4.volumelock.core.state.TakeoverState
import com.mg4.volumelock.core.volume.MediaStepper
import com.mg4.volumelock.core.volume.StepResult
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
 * 前台服务：只做 Android 生命周期与接线——起来、绑通道、绑按键回调、关机。
 *
 * 判断「归不归我们管」交给 [TakeoverState]，步进交给 [MediaStepper]，文案交给 [EventLogStore]；
 * 本类自己不再持有开关、不推界面状态、不拼日志文案。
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
    private lateinit var takeover: TakeoverState
    private lateinit var channel: VolumeChannel
    private lateinit var input: InputExtClient
    private lateinit var stepper: MediaStepper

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
        stepper = MediaStepper(
            port = channel,
            scope = scope,
            observer = stepObserver,
        )
        input = InputExtClient(
            context = this,
            consumeDecider = { takeover.shouldConsume },
            onKey = ::onKeyPress,
            listener = inputListener,
        )

        logStore.log(LogEvent.ServiceRunning(running = true))
        channel.start()
        input.start()

        scope.launch {
            settings.enabled.collect(::applyEnabled)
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
        stepper.stopRamp()
        runCatching { input.shutdown() }
        runCatching { channel.shutdown() }
        scope.cancel()
        logStore.log(LogEvent.ServiceRunning(running = false))
        super.onDestroy()
    }

    // ---------- 开关 ----------

    private fun applyEnabled(value: Boolean) {
        if (takeover.enabled.value == value) return
        takeover.setEnabled(value)
        // 开关关闭 = 立刻停连调：不能等抬起（注销后那条 UP 永远不会来）
        if (!value) stepper.stopRamp()
        input.setEnabled(value)
        logStore.log(LogEvent.Switched(on = value))
        refreshNotification()
    }

    // ---------- 按键 ----------

    private fun onKeyPress(press: KeyPress) {
        when (KeyEventPolicy.decide(press)) {
            KeyIntent.STEP_UP -> stepper.step(+1)
            KeyIntent.STEP_DOWN -> stepper.step(-1)
            KeyIntent.RAMP_UP -> stepper.startRamp(+1)
            KeyIntent.RAMP_DOWN -> stepper.startRamp(-1)
            KeyIntent.STOP_RAMP -> stepper.stopRamp()
            KeyIntent.IGNORE -> Unit
        }
    }

    /** 步进结果只在这里落成界面读数与事件；别处不写媒体音量。 */
    private val stepObserver = MediaStepper.Observer { result ->
        when (result) {
            is StepResult.Applied -> {
                state.mediaLevel.value = result.to
                logStore.log(LogEvent.Stepped(result.from.value, result.to.value, result.ramping))
            }

            is StepResult.WriteFailed -> logStore.log(
                LogEvent.WriteRejected(result.from.value, result.attempted, result.ramping),
            )

            is StepResult.Unavailable -> logStore.log(LogEvent.ChannelUnavailable(result.ramping))

            is StepResult.Refreshed -> state.mediaLevel.value = result.level
        }
    }

    // ---------- 通道 / 输入回调 ----------

    private val channelListener = object : VolumeChannel.Listener {
        override fun onReadyChanged(ready: Boolean) {
            if (ready) takeover.markReady() else takeover.markLost()
            if (ready) stepper.refresh()
            logStore.log(LogEvent.ChannelChanged(ready))
            refreshNotification()
        }

        override fun onError(message: String) {
            takeover.markFailed()
            logStore.log(LogEvent.ChannelError(message))
        }
    }

    private val inputListener = object : InputExtClient.Listener {
        override fun onRegisteredChanged(registered: Boolean) {
            logStore.log(LogEvent.KeyCallbackChanged(registered))
        }

        override fun onError(message: String) {
            logStore.log(LogEvent.KeyChannelError(message))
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
