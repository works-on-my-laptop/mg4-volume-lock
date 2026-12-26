package com.mg4.volumelock.ui

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

/**
 * 焦点环绘制在组件边界外，因此不会占用布局空间。
 */
@Composable
internal fun Modifier.focusRing(
    interactionSource: InteractionSource,
    color: Color,
    shape: Shape = RectangleShape,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    if (!focused) return this

    val metrics = LocalUiMetrics.current
    val width = metrics.s(4f)
    val offset = metrics.s(6f)
    return this.then(
        Modifier.drawWithCache {
            val strokePx = width.toPx()
            val expandPx = offset.toPx() + strokePx / 2f
            val outline = shape.createOutline(
                size = Size(size.width + expandPx * 2f, size.height + expandPx * 2f),
                layoutDirection = layoutDirection,
                density = this,
            )
            val path = Path()
            when (outline) {
                is Outline.Rounded -> path.addRoundRect(outline.roundRect)
                is Outline.Rectangle -> path.addRect(outline.rect)
                is Outline.Generic -> path.addPath(outline.path)
                else -> Unit
            }
            val stroke = Stroke(width = strokePx)
            onDrawWithContent {
                drawContent()
                translate(left = -expandPx, top = -expandPx) {
                    drawPath(path = path, color = color, style = stroke)
                }
            }
        },
    )
}
