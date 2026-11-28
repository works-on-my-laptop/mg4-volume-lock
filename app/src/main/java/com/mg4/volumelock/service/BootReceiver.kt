package com.mg4.volumelock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mg4.volumelock.App
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * 开机/升级后：只有上次开关为「开」才自启服务；读不到（首次安装）视为关。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val app = context.applicationContext as? App ?: return
        val enabled = runBlocking { app.container.settings.enabled.first() }
        app.container.logStore.log(
            kind = "service",
            message = if (enabled) "开机自启：开关为开" else "开机不自启：开关为关或未设置",
            detail = "action=$action",
        )
        if (enabled) VolumeKeyService.start(context)
    }
}
