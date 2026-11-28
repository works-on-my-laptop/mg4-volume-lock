package com.mg4.volumelock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.mg4.volumelock.App
import com.mg4.volumelock.service.VolumeKeyService
import com.mg4.volumelock.ui.theme.VolumeLockTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as App).container
        // 只有上次开关为「开」才拉起服务；关着就不跑前台服务
        lifecycleScope.launch {
            if (container.settings.enabled.first()) VolumeKeyService.start(this@MainActivity)
        }
        setContent {
            val viewModel: VolumeLockViewModel = viewModel(
                factory = VolumeLockViewModel.factory(container.state, container.settings, applicationContext),
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            VolumeLockTheme(themeMode = themeMode) {
                VolumeLockScreen(viewModel)
            }
        }
    }
}