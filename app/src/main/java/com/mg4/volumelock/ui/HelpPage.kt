package com.mg4.volumelock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** 使用说明页：开启与关闭、调节音量、使用边界三张卡。 */
@Composable
internal fun HelpPage(modifier: Modifier = Modifier) {
    val metrics = LocalUiMetrics.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(metrics.h(36f)),
    ) {
        PageHeader(
            title = AppPage.HELP.label,
            description = "方向盘右侧滚轮只调媒体音量，导航播报音量保持不变。",
        )
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
        ) {
            HelpSection(
                title = "开启与关闭",
                icon = Icons.Filled.PowerSettingsNew,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                HelpRule("首次开启", "在状态页打开「自动接管」，等到页面显示「已生效」。")
                HelpRule("随车启动", "开关保持开启时，下次启动车机会自动接管。关闭开关后恢复原厂行为。")
            }
            HelpSection(
                title = "调节音量",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                HelpRule("查看音量", "滚轮不会弹出音量条。当前媒体音量可在状态页查看。")
                HelpRule("调节通话", "通话时滚轮仍调媒体音量。请用中控或手机调节通话音量。")
            }
            HelpSection(
                title = "使用边界",
                icon = Icons.Filled.Info,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                HelpRule("中控照常使用", "接管只影响方向盘右侧滚轮。车机自带的音量控件照常使用。")
                HelpRule("通道异常", "车机更新等原因导致通道不可用时，滚轮自动恢复原厂行为。")
            }
        }
    }
}

@Composable
private fun HelpSection(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val metrics = LocalUiMetrics.current
    val shape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = metrics.w(36f), vertical = metrics.h(36f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.w(20f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(metrics.s(40f)),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Spacer(Modifier.height(metrics.h(28f)))
            content()
        }
    }
}

@Composable
private fun HelpRule(title: String, text: String) {
    val metrics = LocalUiMetrics.current

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = metrics.s(2f),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = metrics.h(24f)),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(metrics.h(12f)))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
