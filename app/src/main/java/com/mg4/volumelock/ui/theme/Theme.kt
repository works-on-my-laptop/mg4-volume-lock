package com.mg4.volumelock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mg4.volumelock.ui.LocalUiMetrics
import com.mg4.volumelock.ui.UiMetrics

private fun volumeLockShapes(scale: Float): Shapes = Shapes(
    extraSmall = RoundedCornerShape((8f * scale).dp),
    small = RoundedCornerShape((16f * scale).dp),
    medium = RoundedCornerShape((24f * scale).dp),
    large = RoundedCornerShape((36f * scale).dp),
    extraLarge = RoundedCornerShape((56f * scale).dp),
)

/**
 * 在根布局测量窗口，提供相对度量与按短边比例缩放的字号 / 形状。
 */
@Composable
fun VolumeLockTheme(content: @Composable () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    val colorScheme = if (darkTheme) FidelityDarkColorScheme else FidelityLightColorScheme
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth <= 0.dp || maxHeight <= 0.dp) return@BoxWithConstraints
        val metrics = remember(maxWidth, maxHeight) { UiMetrics(width = maxWidth, height = maxHeight) }
        val baseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalUiMetrics provides metrics,
            // 按窗口约束缩放字号，以匹配同样随窗口缩放的布局。
            LocalDensity provides Density(density = baseDensity.density, fontScale = metrics.scale),
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = VolumeLockTypography,
                shapes = volumeLockShapes(metrics.scale),
                content = content,
            )
        }
    }
}
