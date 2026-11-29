package com.mg4.volumelock.android.input

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Parcel
import android.view.KeyEvent
import com.mg4.volumelock.core.key.KeyPress
import com.mg4.volumelock.core.key.VolumeKeySource

/**
 * 车机 inputextservice 客户端：注册方向盘 512/513，优先级 0x6000000（严格高于 poly 的 0x5000000）。
 *
 * 关键约束：
 *  - 回调里必须极快 return，消费判定用 [consumeDecider] 的瞬时快照；
 *  - 判定为消费时才把事件体转交 [onKey]（再 post 到后台）；不消费就不动，交还原厂；
 *  - inputext 不注入 repeat，长按只有一条 flags=128 的 DOWN。
 */
class InputExtClient(
    private val context: Context,
    private val consumeDecider: () -> Boolean,
    private val onKey: (KeyPress) -> Unit,
    private val listener: Listener,
) : VolumeKeySource {

    interface Listener {
        fun onRegisteredChanged(registered: Boolean)
        fun onError(message: String)
    }

    companion object {
        const val PRIORITY = 0x6000000
        private const val TYPE_BOTH = 3 // 短按 + 长按
        private const val DISPLAY_ID = 0
        private const val MSG_PKG = "com.zone.service.midwareservice"
        private const val MSG_CLS = "com.zone.service.inputext.InputExtService"
        private const val D_SVC = "com.zone.api.inputextmanager.IInputExtService"
        private const val D_CB = "com.zone.api.inputextmanager.IKeyEventCallback"
        private val CODES = intArrayOf(KeyPress.KEY_VOLUME_UP, KeyPress.KEY_VOLUME_DOWN)
    }

    private val thread = HandlerThread("vlock-input").apply { start() }
    private val handler = Handler(thread.looper)

    @Volatile private var service: IBinder? = null
    @Volatile private var registered = false
    @Volatile private var stopping = false
    private var callback: KeyCallback? = null

    fun start() {
        stopping = false
        handler.post { bind() }
    }

    fun shutdown() {
        stopping = true
        val binder = service
        callback?.let { cb -> if (binder != null) runCatching { unregisterInternal(binder, cb) } }
        service = null
        registered = false
        runCatching { context.unbindService(connection) }
        thread.quitSafely()
    }

    /** 开关变化时用：关闭需要注销回调，打开需要重新注册。 */
    override fun setEnabled(enabled: Boolean) {
        handler.post {
            val binder = service
            val cb = callback
            if (binder == null || cb == null) return@post
            if (enabled && !registered) {
                runCatching { registerInternal(binder, cb) }
                    .onSuccess { registered = true; listener.onRegisteredChanged(true) }
                    .onFailure { listener.onError("注册失败: ${it.message}") }
            } else if (!enabled && registered) {
                runCatching { unregisterInternal(binder, cb) }
                registered = false
                listener.onRegisteredChanged(false)
            }
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null) { listener.onError("inputext binder 为空"); return }
            handler.post {
                service = binder
                val cb = KeyCallback()
                callback = cb
                runCatching { registerInternal(binder, cb) }
                    .onSuccess { registered = true; listener.onRegisteredChanged(true) }
                    .onFailure { listener.onError("注册失败: ${it.message}") }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            handler.post {
                service = null
                registered = false
                listener.onRegisteredChanged(false)
                if (!stopping) handler.postDelayed({ bind() }, 3000)
            }
        }
    }

    private fun bind() {
        if (stopping || service != null) return
        val intent = Intent().apply { component = ComponentName(MSG_PKG, MSG_CLS) }
        val ok = runCatching { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
            .getOrElse { false }
        if (!ok) {
            listener.onError("bind inputextservice 失败")
            handler.postDelayed({ bind() }, 3000)
        }
    }

    private fun writePolicies(data: Parcel) {
        data.writeInt(CODES.size)
        for (code in CODES) {
            data.writeInt(1) // present
            data.writeInt(code)
            data.writeInt(TYPE_BOTH)
            data.writeInt(PRIORITY)
            data.writeInt(-1) // flag
        }
    }

    private fun registerInternal(binder: IBinder, cb: KeyCallback) {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(D_SVC)
            data.writeStrongBinder(cb)
            writePolicies(data)
            data.writeInt(DISPLAY_ID)
            binder.transact(4, data, reply, 0)
            reply.readException()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun unregisterInternal(binder: IBinder, cb: KeyCallback) {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(D_SVC)
            data.writeStrongBinder(cb)
            writePolicies(data)
            binder.transact(5, data, reply, 0)
            reply.readException()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    /** 被 inputextservice 反向调用的本地 Binder；跑在 binder 线程，必须极快返回。 */
    private inner class KeyCallback : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            when (code) {
                1 -> {
                    data.enforceInterface(D_CB)
                    val event = if (data.readInt() != 0) KeyEvent.CREATOR.createFromParcel(data) else null
                    val eat = consumeDecider()
                    if (eat && event != null) {
                        val press = KeyPress(
                            code = event.keyCode,
                            action = event.action,
                            flags = event.flags,
                            repeat = event.repeatCount,
                        )
                        handler.post { onKey(press) }
                    }
                    reply?.writeNoException()
                    reply?.writeInt(if (eat) 1 else 0)
                    return true
                }
                2 -> {
                    data.enforceInterface(D_CB)
                    if (data.readInt() != 0) KeyEvent.CREATOR.createFromParcel(data)
                    data.readInt()
                    return true
                }
                0x5f4e5446 -> { reply?.writeString(D_CB); return true }
            }
            return super.onTransact(code, data, reply, flags)
        }
    }
}
