package com.mg4.volumelock.android.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Parcel
import android.os.RemoteException
import com.mg4.volumelock.core.volume.MediaLevel
import com.mg4.volumelock.core.volume.MediaVolumePort
import com.mg4.volumelock.core.volume.StepPlan
import com.mg4.volumelock.core.volume.StepResult
import com.mg4.volumelock.core.volume.VolumeStep

/**
 * audioext 音量通道：CoreServiceManager -> IBinderPool -> IVolumeService。
 *
 * 事实依据（实测）：
 *  - 必须先 bind com.zone.service.coreservicemanagerservice/.ServiceManagerService
 *  - tx19 bindCoreService(listener) -> serviceID（-1 表示无权限）
 *  - tx16 getServiceBinder("TPS_<id>", "PolyService", "") -> IBinderPool
 *  - IBinderPool tx1 queryBinder(1) -> IVolumeService
 *
 * 所有 transact 都跑在专用 HandlerThread 上，不占主线程；断线自动重连。
 */
class VolumeChannel(
    private val context: Context,
    private val listener: Listener,
) : MediaVolumePort {

    interface Listener {
        fun onReadyChanged(ready: Boolean)
        fun onError(message: String)
    }

    companion object {
        const val GROUP_MEDIA = 1
        const val GROUP_NAV = 4 // 只读，永不写

        private const val CORE_PKG = "com.zone.service.coreservicemanagerservice"
        private const val CORE_CLS = "com.zone.service.coreservicemanagerservice.ServiceManagerService"
        private const val D_CORE = "com.zone.api.coreservice.ICoreServiceManager"
        private const val D_CONN = "com.zone.api.coreservice.IBinderConnectionListener"
        private const val D_POOL = "com.zone.api.caraudioext.IBinderPool"
        private const val D_VOL = "com.zone.api.caraudioext.volume.IVolumeService"
        private const val RETRY_MS = 3000L
    }

    private val thread = HandlerThread("vlock-channel").apply { start() }
    private val handler = Handler(thread.looper)

    @Volatile private var volume: IBinder? = null
    @Volatile private var connecting = false
    @Volatile private var stopped = false

    private var deathRecipient: IBinder.DeathRecipient? = null

    // 媒体组范围：握手成功时读一次，之后复用；只在通道线程读写
    private var boundsMin = 0
    private var boundsMax = 30

    // 车机实际上报的上限；读不到时为 null。步进仍用 boundsMax 兜底。
    private var reportedMax: Int? = null

    val isReady: Boolean get() = volume != null

    fun start() {
        stopped = false
        handler.post { connect() }
    }

    fun shutdown() {
        stopped = true
        connecting = false
        val v = volume
        volume = null
        deathRecipient?.let { runCatching { v?.unlinkToDeath(it, 0) } }
        deathRecipient = null
        runCatching { context.unbindService(connection) }
        thread.quitSafely()
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null) { scheduleRetry("core binder null"); return }
            handler.post { handshake(service) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            handler.post { drop("core disconnected") }
        }
    }

    private fun connect() {
        if (stopped || volume != null || connecting) return
        connecting = true
        val intent = Intent().apply { component = ComponentName(CORE_PKG, CORE_CLS) }
        val ok = runCatching { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
            .getOrElse { false }
        if (!ok) {
            connecting = false
            scheduleRetry("bind core failed")
        }
    }

    private fun handshake(core: IBinder) {
        try {
            val id = bindCoreService(core)
            if (id == -1) { connecting = false; drop("bindCoreService 返回 -1（无权限）"); return }
            val pool = getServiceBinder(core, "TPS$id")
                ?: run { connecting = false; drop("getServiceBinder 为空"); return }
            val vol = queryVolumeBinder(pool)
                ?: run { connecting = false; drop("queryBinder(1) 为空"); return }
            volume = vol
            connecting = false
            linkDeath(vol)
            readBounds()
            listener.onReadyChanged(true)
        } catch (t: Throwable) {
            connecting = false
            listener.onError(t.message ?: t.javaClass.simpleName)
            drop("握手失败: ${t.message}")
        }
    }

    private fun bindCoreService(core: IBinder): Int {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(D_CORE)
            data.writeStrongBinder(ConnListener())
            core.transact(19, data, reply, 0)
            reply.readException()
            return reply.readInt()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun getServiceBinder(core: IBinder, serviceName: String): IBinder? {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(D_CORE)
            data.writeString(serviceName)
            data.writeString("PolyService")
            data.writeString("") // BuildConfig.FLAVOR == ""
            core.transact(16, data, reply, 0)
            reply.readException()
            return reply.readStrongBinder()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun queryVolumeBinder(pool: IBinder): IBinder? {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(D_POOL)
            data.writeInt(1)
            pool.transact(1, data, reply, 0)
            reply.readException()
            return reply.readStrongBinder()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun linkDeath(binder: IBinder) {
        deathRecipient = IBinder.DeathRecipient {
            handler.post { drop("volume binder 已死亡") }
        }.also { runCatching { binder.linkToDeath(it, 0) } }
    }

    private fun drop(reason: String) {
        if (volume != null) {
            volume = null
            listener.onReadyChanged(false)
        }
        scheduleRetry(reason)
    }

    private fun scheduleRetry(reason: String) {
        if (stopped) return
        if (reason.isNotEmpty()) listener.onError(reason)
        handler.postDelayed({ connect() }, RETRY_MS)
    }

    // ---- MediaVolumePort：读、算、写排在同一段通道线程里，中间插不进第二拍 ----

    /** 媒体组范围（tx4 / tx3），握手后读一次。只在通道线程调用。 */
    private fun readBounds() {
        boundsMin = readIntBlocking(GROUP_MEDIA, 4) ?: 0
        val max = readIntBlocking(GROUP_MEDIA, 3)
        boundsMax = max ?: 30
        reportedMax = max
    }

    override fun step(direction: Int, onResult: (StepResult) -> Unit) {
        handler.post {
            // 到头了就是 null：不写、不记事件，也就不回报
            runStep(direction)?.let(onResult)
        }
    }

    override fun sample(onResult: (StepResult) -> Unit) {
        handler.post {
            // 读不到就不回报：通道没了这件事由就绪/错误回调说，
            // 别在这里编一条「本次按键未生效」——这次根本没有按键。
            readMediaLevel()?.let { level -> onResult(StepResult.Refreshed(level)) }
        }
    }

    /** 一次步进全在这一段通道线程里：读 → plan → 写 → 结果。 */
    private fun runStep(direction: Int): StepResult? {
        val current = readMediaLevel()
        return when (val plan = VolumeStep.plan(current, direction)) {
            StepPlan.NoChannel -> StepResult.Unavailable
            StepPlan.NoChange -> null
            is StepPlan.Write -> {
                if (writeVolumeBlocking(GROUP_MEDIA, plan.next)) {
                    StepResult.Applied(plan.from, plan.from.copy(value = plan.next))
                } else {
                    StepResult.WriteFailed(plan.from, plan.next)
                }
            }
        }
    }

    /** 读一次媒体组：值 + 车机上报的范围；读不到返回 null。只在通道线程调用。 */
    private fun readMediaLevel(): MediaLevel? {
        val level = readVolumeBlocking(GROUP_MEDIA)
        if (level < 0) return null
        return MediaLevel(level, boundsMin, boundsMax, reportedMax = reportedMax)
    }

    /** 读一个整数；通道不在或设备读失败都返回 null，由调用方决定兜底。 */
    private fun readIntBlocking(group: Int, transaction: Int): Int? {
        val v = volume ?: return null
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(D_VOL)
            data.writeInt(group)
            data.writeString(context.packageName)
            v.transact(transaction, data, reply, 0)
            reply.readException()
            reply.readInt()
        } catch (t: Throwable) {
            null
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun readVolumeBlocking(group: Int): Int {
        val v = volume ?: return -1
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(D_VOL)
            data.writeInt(group)
            data.writeString(context.packageName)
            v.transact(5, data, reply, 0)
            reply.readException()
            reply.readInt()
        } catch (t: Throwable) {
            -1
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun writeVolumeBlocking(group: Int, level: Int): Boolean {
        val v = volume ?: return false
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(D_VOL)
            data.writeInt(group)
            data.writeInt(level)
            data.writeInt(0) // flags 恒为 0
            data.writeString(context.packageName)
            v.transact(2, data, reply, 0)
            reply.readException()
            reply.readInt() != 0
        } catch (t: Throwable) {
            false
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private class ConnListener : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            when (code) {
                1 -> { data.enforceInterface(D_CONN); data.readString(); data.readStrongBinder(); data.readString(); return true }
                2, 3 -> { data.enforceInterface(D_CONN); return true }
                0x5f4e5446 -> { reply?.writeString(D_CONN); return true }
            }
            return super.onTransact(code, data, reply, flags)
        }
    }
}