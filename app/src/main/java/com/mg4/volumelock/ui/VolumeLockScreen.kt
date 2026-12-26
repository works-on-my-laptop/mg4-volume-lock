package com.mg4.volumelock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mg4.volumelock.R

/** 页面切换由 ViewModel 状态驱动，次页按返回键回到状态页。 */
@Composable
fun VolumeLockScreen(viewModel: VolumeLockViewModel) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    BackHandler(enabled = page != AppPage.STATUS) { viewModel.selectPage(AppPage.STATUS) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppMasthead(currentPage = page, onSelectPage = viewModel::selectPage)
            val metrics = LocalUiMetrics.current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = metrics.w(96f),
                        top = metrics.h(56f),
                        end = metrics.w(96f),
                        bottom = metrics.h(72f),
                    ),
            ) {
                when (page) {
                    AppPage.STATUS -> StatusPage(viewModel)
                    AppPage.ACTIVITY -> ActivityPage(viewModel)
                    AppPage.HELP -> HelpPage()
                    AppPage.ABOUT -> AboutPage()
                }
            }
        }
    }
}

@Composable
private fun AppMasthead(currentPage: AppPage, onSelectPage: (AppPage) -> Unit) {
    val metrics = LocalUiMetrics.current
    Column(modifier = Modifier.fillMaxWidth().height(metrics.h(168f))) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = metrics.w(96f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.w(24f)),
            ) {
                Surface(
                    modifier = Modifier.size(metrics.s(80f)),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(metrics.s(40f)),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.w(12f)),
            ) {
                AppPage.entries.forEach { destination ->
                    MastheadNavItem(
                        destination = destination,
                        selected = destination == currentPage,
                        onClick = { onSelectPage(destination) },
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = metrics.s(2f),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun MastheadNavItem(
    destination: AppPage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val metrics = LocalUiMetrics.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = CircleShape

    Surface(
        modifier = Modifier
            .height(metrics.h(88f))
            .focusRing(
                interactionSource = interactionSource,
                color = MaterialTheme.colorScheme.primary,
                shape = shape,
            )
            .clip(shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            ),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = metrics.w(36f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.w(16f)),
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = null,
                modifier = Modifier.size(metrics.s(36f)),
            )
            Text(
                text = destination.label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private val AppPage.icon: ImageVector
    get() = when (this) {
        AppPage.STATUS -> Icons.AutoMirrored.Filled.VolumeUp
        AppPage.ACTIVITY -> Icons.Filled.History
        AppPage.HELP -> Icons.AutoMirrored.Filled.Help
        AppPage.ABOUT -> Icons.Filled.Info
    }
