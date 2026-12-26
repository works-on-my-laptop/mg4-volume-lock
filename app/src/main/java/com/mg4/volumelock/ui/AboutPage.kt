package com.mg4.volumelock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.mg4.volumelock.BuildConfig
import com.mg4.volumelock.R

/** 关于页：品牌横幅与版本 / 构建 / 提交 / 许可信息格。 */
@Composable
internal fun AboutPage() {
    val metrics = LocalUiMetrics.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(metrics.h(36f)),
    ) {
        PageHeader(title = AppPage.ABOUT.label)
        AboutBanner()
        InfoGrid()
    }
}

@Composable
private fun AboutBanner() {
    val metrics = LocalUiMetrics.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.w(64f), vertical = metrics.h(54f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.w(32f)),
        ) {
            Surface(
                modifier = Modifier.size(metrics.s(140f)),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(metrics.s(72f)),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "音量锁",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(metrics.h(8f)))
                Text(
                    text = "用方向盘滚轮单独调节媒体音量",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoGrid() {
    val metrics = LocalUiMetrics.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.h(24f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
        ) {
            InfoCell(
                label = "版本",
                value = "${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            InfoCell(
                label = "构建时间",
                value = BuildConfig.BUILD_TIME,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
        ) {
            InfoCell(
                label = "提交",
                value = BuildConfig.GIT_COMMIT,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            InfoCell(
                label = "开源许可",
                value = stringResource(R.string.about_license),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun InfoCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(metrics.s(2f), MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = metrics.w(48f), vertical = metrics.h(36f)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(metrics.h(16f)))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
