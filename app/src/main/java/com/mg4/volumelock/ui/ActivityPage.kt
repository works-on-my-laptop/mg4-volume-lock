package com.mg4.volumelock.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mg4.volumelock.core.log.LogFormat
import com.mg4.volumelock.core.log.LogLine
import java.time.ZoneId

/** 最近事件页：固定表头的三列原始日志，最新在前；不分页、不分组、不标色。 */
@Composable
internal fun ActivityPage(
    viewModel: VolumeLockViewModel,
    modifier: Modifier = Modifier,
) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    val zone = ZoneId.systemDefault()
    val lines = remember(events, zone) { LogFormat.displayLines(events, zone) }
    val metrics = LocalUiMetrics.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(metrics.h(36f)),
    ) {
        PageHeader(
            title = AppPage.ACTIVITY.label,
            description = "原始日志 · 最新在前",
        )
        LogPanel(
            lines = lines,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun LogPanel(
    lines: List<LogLine>,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current
    val shape = MaterialTheme.shapes.large
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .focusRing(
                interactionSource = interactionSource,
                color = MaterialTheme.colorScheme.primary,
                shape = shape,
            )
            .clip(shape)
            .focusable(interactionSource = interactionSource),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            stickyHeader(key = "header") { LogHeader() }
            itemsIndexed(lines) { index, line ->
                LogRow(line)
                if (index < lines.lastIndex) {
                    HorizontalDivider(
                        thickness = metrics.s(2f),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LogHeader() {
    val metrics = LocalUiMetrics.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderCell(text = "时间", weight = 22f)
                HeaderCell(text = "事件", weight = 34f)
                HeaderCell(text = "详情", weight = 44f)
            }
            HorizontalDivider(
                thickness = metrics.s(2f),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float) {
    val metrics = LocalUiMetrics.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = metrics.w(48f), vertical = metrics.h(24f)),
    )
}

@Composable
private fun LogRow(line: LogLine) {
    val metrics = LocalUiMetrics.current
    val monoStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val cellPadding = Modifier.padding(horizontal = metrics.w(48f), vertical = metrics.h(24f))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = line.timestamp,
            style = monoStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(22f).then(cellPadding),
        )
        Column(
            modifier = Modifier.weight(34f).then(cellPadding),
        ) {
            Text(
                text = line.eventCode,
                style = monoStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = line.eventText,
                style = monoStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = line.detail.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(44f).then(cellPadding),
        )
    }
}
