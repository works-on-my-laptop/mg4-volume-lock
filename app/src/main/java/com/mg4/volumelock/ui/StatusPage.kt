package com.mg4.volumelock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mg4.volumelock.R
import com.mg4.volumelock.ui.theme.VolumeNumberTextStyle
import kotlin.math.min

/** 状态页：接管状态、当前媒体音量与自动接管开关；音量只在已生效时出现。 */
@Composable
internal fun StatusPage(viewModel: VolumeLockViewModel) {
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val mediaLevel by viewModel.mediaLevel.collectAsStateWithLifecycle()
    val model = StatusDisplayModel.create(
        enabled = enabled,
        lockState = lockState,
        mediaLevel = mediaLevel,
    )
    val metrics = LocalUiMetrics.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(metrics.h(24f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
        ) {
            if (model.showVolumeCard) {
                StatusPanel(
                    model = model,
                    modifier = Modifier.weight(1.38f).fillMaxHeight(),
                )
                VolumePanel(
                    model = model,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            } else {
                StatusPanel(
                    model = model,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        ControlPanel(
            enabled = enabled,
            description = model.controlDescription,
            onEnabledChange = viewModel::setEnabled,
        )
    }
}

@Composable
private fun StatusPanel(
    model: StatusDisplayModel,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current
    val containerColor: Color
    val contentColor: Color
    when (model.tone) {
        StatusHeroTone.SECONDARY_CONTAINER -> {
            containerColor = MaterialTheme.colorScheme.secondaryContainer
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        }

        StatusHeroTone.SURFACE_CONTAINER -> {
            containerColor = MaterialTheme.colorScheme.surfaceContainer
            contentColor = MaterialTheme.colorScheme.onSurface
        }

        StatusHeroTone.ERROR_CONTAINER -> {
            containerColor = MaterialTheme.colorScheme.errorContainer
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        }
    }
    val shape = MaterialTheme.shapes.extraLarge

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (model.tone != StatusHeroTone.SECONDARY_CONTAINER) {
                AcousticMark(
                    color = contentColor,
                    alpha = 0.19f * 0.52f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = metrics.w(216f), y = -metrics.h(144f))
                        .size(metrics.s(760f)),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.w(72f), vertical = metrics.h(64f)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
                ) {
                    Surface(
                        modifier = Modifier.size(metrics.s(88f)),
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.11f),
                        contentColor = contentColor,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = model.icon.vector,
                                contentDescription = null,
                                modifier = Modifier.size(metrics.s(48f)),
                            )
                        }
                    }
                    Text(
                        text = "接管状态",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Column {
                    Text(
                        text = model.title,
                        style = MaterialTheme.typography.displayLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(metrics.h(24f)))
                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.widthIn(max = metrics.w(1250f)),
                    )
                    if (model.showConnectingProgress) {
                        Spacer(Modifier.height(metrics.h(32f)))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .width(metrics.w(416f))
                                .height(metrics.h(8f)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumePanel(
    model: StatusDisplayModel,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current
    val shape = MaterialTheme.shapes.extraLarge
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = contentColor,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AcousticMark(
                color = contentColor,
                alpha = 0.19f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = metrics.w(216f), y = -metrics.h(144f))
                    .size(metrics.s(760f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = metrics.w(72f), vertical = metrics.h(64f)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.heightIn(min = metrics.h(88f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(metrics.s(40f)),
                    )
                    Text(
                        text = "当前媒体音量",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
                ) {
                    Text(
                        text = model.volumeValue ?: "—",
                        style = VolumeNumberTextStyle,
                        modifier = Modifier.alignByBaseline(),
                    )
                    if (model.volumeMax != null) {
                        Text(
                            text = "/ ${model.volumeMax}",
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlPanel(
    enabled: Boolean,
    description: String,
    onEnabledChange: (Boolean) -> Unit,
) {
    val metrics = LocalUiMetrics.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = metrics.h(202f))
                .padding(horizontal = metrics.w(72f), vertical = metrics.h(32f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.w(40f)),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "自动接管",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(metrics.h(8f)))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AutoTakeoverSwitch(
                enabled = enabled,
                onEnabledChange = onEnabledChange,
            )
        }
    }
}

@Composable
private fun AutoTakeoverSwitch(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    val metrics = LocalUiMetrics.current
    val interactionSource = remember { MutableInteractionSource() }
    val switchLabel = stringResource(R.string.switch_label)
    val switchScale = min(
        metrics.w(148f).value / 52f,
        metrics.h(88f).value / 32f,
    )

    Box(
        modifier = Modifier
            .size(width = metrics.w(148f), height = metrics.h(88f))
            .focusRing(
                interactionSource = interactionSource,
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
            )
            .clip(CircleShape)
            .toggleable(
                value = enabled,
                onValueChange = onEnabledChange,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            )
            .semantics { contentDescription = switchLabel },
        contentAlignment = Alignment.Center,
    ) {
        Switch(
            checked = enabled,
            onCheckedChange = null,
            thumbContent = if (enabled) {
                {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                null
            },
            colors = SwitchDefaults.colors(),
            modifier = Modifier
                .scale(switchScale)
                .clearAndSetSemantics {},
        )
    }
}

/** 装饰声波环：不参与语义，随内容色半透明绘制，裁在面板形状内。 */
@Composable
private fun AcousticMark(
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val metrics = LocalUiMetrics.current
    val stroke = metrics.s(3f)
    Canvas(modifier = modifier) {
        val strokePx = stroke.toPx()
        listOf(0f, 76f, 152f).forEach { insetDesign ->
            val inset = metrics.s(insetDesign).toPx()
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = (size.minDimension - inset * 2f - strokePx) / 2f,
                center = center,
                style = Stroke(width = strokePx),
            )
        }
    }
}

private val StatusHeroIcon.vector: ImageVector
    get() = when (this) {
        StatusHeroIcon.CHECK -> Icons.Filled.Check
        StatusHeroIcon.POWER -> Icons.Filled.PowerSettingsNew
        StatusHeroIcon.HISTORY -> Icons.Filled.History
        StatusHeroIcon.ERROR -> Icons.Filled.Error
    }
