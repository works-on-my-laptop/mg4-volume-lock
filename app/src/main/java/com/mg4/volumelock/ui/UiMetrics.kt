package com.mg4.volumelock.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/** 布局换算使用的参考尺寸。 */
internal const val DESIGN_WIDTH = 2560f
internal const val DESIGN_HEIGHT = 1233f

internal fun widthRatioFor(width: Float): Float = width / DESIGN_WIDTH

internal fun heightRatioFor(height: Float): Float = height / DESIGN_HEIGHT

/**
 * 短边比例：字体、图标、圆角等需要保持形状的尺寸按它换算，避免被宽高比拉变形。
 */
internal fun shortSideRatio(widthRatio: Float, heightRatio: Float): Float =
    min(widthRatio, heightRatio)

/**
 * 将参考尺寸换算到当前窗口。横向用 [w]，纵向用 [h]，
 * 字体、图标等需要保持比例的尺寸用 [s]。
 */
@Immutable
internal data class UiMetrics(
    val width: Dp,
    val height: Dp,
) {
    val widthRatio: Float = widthRatioFor(width.value)
    val heightRatio: Float = heightRatioFor(height.value)
    val scale: Float = shortSideRatio(widthRatio, heightRatio)

    fun w(design: Float): Dp = width * (design / DESIGN_WIDTH)

    fun h(design: Float): Dp = height * (design / DESIGN_HEIGHT)

    fun s(design: Float): Dp = (design * scale).dp
}

internal val LocalUiMetrics = staticCompositionLocalOf<UiMetrics> {
    error("UiMetrics 未提供：页面必须位于 VolumeLockTheme 内")
}
