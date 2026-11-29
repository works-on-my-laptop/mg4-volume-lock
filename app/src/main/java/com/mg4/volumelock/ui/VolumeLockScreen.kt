package com.mg4.volumelock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mg4.volumelock.core.log.LogRecord
import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.state.ThemeMode
import com.mg4.volumelock.core.volume.MediaLevel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 内容区高度低于此值时，左列改为整列滚动（低配小屏车机）
private const val COMPACT_HEIGHT_DP = 700

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeLockScreen(viewModel: VolumeLockViewModel) {
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val mediaLevel by viewModel.mediaLevel.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("音量锁") },
                actions = {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(end = 16.dp)) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                            ) { Text(mode.label) }
                        }
                    }
                    TextButton(onClick = { showAbout = true }) { Text("关于") }
                },
            )
        },
    ) { innerPadding ->
        if (showAbout) AboutDialog(onDismiss = { showAbout = false })
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            // 布局始终双列，只按窗口高度决定左列是否整列滚动（低配小屏车机窗口较矮）
            val compactHeight = maxHeight < COMPACT_HEIGHT_DP.dp
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val leftModifier = if (compactHeight) {
                    Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier.weight(1.25f).fillMaxHeight()
                }
                Column(
                    modifier = leftModifier,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SwitchCard(
                        lockState = lockState,
                        enabled = enabled,
                        mediaLevel = mediaLevel,
                        onToggle = viewModel::setEnabled,
                    )
                    HelpCard(
                        modifier = if (compactHeight) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth().weight(1f)
                        },
                        scrollBody = !compactHeight,
                    )
                }
                LogCard(
                    events = events,
                    lockState = lockState,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

private fun statusText(state: LockState): String = when (state) {
    LockState.OFF -> "已关闭 · 按键为原厂行为"
    LockState.CONNECTING -> "连接中… 稍候"
    LockState.ACTIVE -> "已生效 · 只调媒体音量"
    LockState.CHANNEL_DOWN -> "通道异常 · 按键已回落原厂"
}

@Composable
private fun SwitchCard(
    lockState: LockState,
    enabled: Boolean,
    mediaLevel: MediaLevel?,
    onToggle: (Boolean) -> Unit,
) {
    val container: Color = when (lockState) {
        LockState.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
        LockState.CHANNEL_DOWN -> MaterialTheme.colorScheme.errorContainer
        LockState.CONNECTING -> MaterialTheme.colorScheme.surfaceContainerHigh
        LockState.OFF -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content: Color = when (lockState) {
        LockState.ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
        LockState.CHANNEL_DOWN -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText(lockState),
                        style = MaterialTheme.typography.titleMedium,
                        color = content,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (lockState != LockState.OFF) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "当前媒体音量",
                        style = MaterialTheme.typography.labelSmall,
                        color = content,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = mediaLevel?.value?.toString() ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = content,
                        modifier = Modifier.alignByBaseline(),
                    )
                    // 上限只跟车机上报的值走；读不到就只显示数值，不编一个 30 出来
                    mediaLevel?.let { level ->
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "/ ${level.max}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = content,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpCard(modifier: Modifier = Modifier, scrollBody: Boolean = false) {
    val hints = listOf(
        "开启后，方向盘右侧滚轮只调媒体音量。",
        "导航音量不会被改动，导航播报时也一样。",
        "首次安装默认关闭；开启状态会记住，下次开机自动生效。",
    )
    val limits = listOf(
        "通话中按键仍只调媒体音量，通话音量请用中控或手机调节。",
        "关闭开关或通道异常时，按键自动回到原厂行为。",
        "只影响方向盘右侧滚轮；中控与车机自带的音量控件不受影响。",
        "系统 OTA 后若通道失效，功能会静默回落到原厂行为。",
    )
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Column(
            modifier = if (scrollBody) {
                Modifier.fillMaxSize().padding(16.dp)
            } else {
                Modifier.fillMaxWidth().padding(16.dp)
            },
        ) {
            Text("使用说明", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            if (scrollBody) {
                // 基准窗口：正文在卡内滚动，标题与底部提示固定
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    HelpSections(hints, limits)
                }
            } else {
                HelpSections(hints, limits)
            }
            Text(
                text = "每次按键与通道状态都会记进「最近事件」。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun HelpSections(hints: List<String>, limits: List<String>) {
    SectionLabel("使用提示")
    Bullets(hints)
    Spacer(Modifier.height(20.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Spacer(Modifier.height(16.dp))
    SectionLabel("边界与限制")
    Bullets(limits)
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Bullets(items: List<String>) {
    Column(
        modifier = Modifier.padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEach { item ->
            Row {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Text(text = item, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

@Composable
private fun LogCard(
    events: List<LogRecord>,
    lockState: LockState,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("最近事件", style = MaterialTheme.typography.titleMedium)
                if (events.isNotEmpty()) {
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "共 ${events.size} 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (events.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (lockState == LockState.OFF) "开关关闭，暂无事件" else "暂无事件",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LogListScrollable(events, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun LogListScrollable(events: List<LogRecord>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val ordered = events // 旧 → 新

    // 新事件到达：若追加前用户就停在底部，则跟到最新；上滑阅读时不打扰
    LaunchedEffect(events.size) {
        if (ordered.isEmpty()) return@LaunchedEffect
        val info = listState.layoutInfo
        val firstVisible = info.visibleItemsInfo.firstOrNull()?.index ?: 0
        val wasAtBottom = info.visibleItemsInfo.isEmpty() ||
            firstVisible + info.visibleItemsInfo.size >= ordered.size - 2
        if (wasAtBottom) {
            listState.animateScrollToItem(ordered.lastIndex)
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 12.dp, bottom = 56.dp),
        ) {
            items(ordered) { event -> LogRow(event) }
        }

        VerticalScrollbar(
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            visibleItems = listState.layoutInfo.visibleItemsInfo.size,
            totalItems = listState.layoutInfo.totalItemsCount,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
        )

        if (listState.canScrollForward) {
            FilledTonalButton(
                onClick = { scope.launch { listState.animateScrollToItem(ordered.lastIndex) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
            ) {
                Text("回到最新")
            }
        }
    }
}

@Composable
private fun VerticalScrollbar(
    firstVisibleItemIndex: Int,
    visibleItems: Int,
    totalItems: Int,
    modifier: Modifier = Modifier,
) {
    if (totalItems <= 0 || visibleItems >= totalItems) return
    val thumbColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier.width(4.dp)) {
        val trackHeight = size.height
        if (trackHeight <= 0f) return@Canvas
        val thumbHeight = (trackHeight * visibleItems / totalItems.toFloat()).coerceAtLeast(24.dp.toPx())
        val maxScroll = (totalItems - visibleItems).coerceAtLeast(1)
        val progress = (firstVisibleItemIndex.toFloat() / maxScroll).coerceIn(0f, 1f)
        val offset = (trackHeight - thumbHeight) * progress
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(0f, offset),
            size = Size(size.width, thumbHeight),
            cornerRadius = CornerRadius(size.width / 2f),
        )
    }
}

@Composable
private fun LogRow(event: LogRecord) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timeFormat.format(Date(event.ts)),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(72.dp),
            )
            Text(
                text = event.message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (event.error) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (event.error) FontWeight.Medium else FontWeight.Normal,
            )
        }
        event.detail?.let { detail ->
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 72.dp, top = 2.dp),
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}