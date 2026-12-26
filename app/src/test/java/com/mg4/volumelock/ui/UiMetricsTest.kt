package com.mg4.volumelock.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class UiMetricsTest {
    @Test
    fun referenceWindowMatchesDesignUnits() {
        assertEquals(1f, widthRatioFor(2560f), 0.0001f)
        assertEquals(1f, heightRatioFor(1233f), 0.0001f)
        assertEquals(1f, shortSideRatio(1f, 1f), 0.0001f)
    }

    @Test
    fun wideWindowUsesHeightRatioAsShortSide() {
        val widthRatio = widthRatioFor(2560f)
        val heightRatio = heightRatioFor(1080f)

        assertEquals(1f, widthRatio, 0.0001f)
        assertEquals(0.8759f, heightRatio, 0.0001f)
        assertEquals(heightRatio, shortSideRatio(widthRatio, heightRatio), 0.0001f)
    }

    @Test
    fun narrowWindowUsesWidthRatioAsShortSide() {
        val widthRatio = widthRatioFor(1280f)
        val heightRatio = heightRatioFor(1233f)

        assertEquals(0.5f, widthRatio, 0.0001f)
        assertEquals(0.5f, shortSideRatio(widthRatio, heightRatio), 0.0001f)
    }

    @Test
    fun zeroWindowDoesNotProduceInvalidRatio() {
        assertEquals(0f, widthRatioFor(0f), 0.0001f)
        assertEquals(0f, shortSideRatio(0f, 1f), 0.0001f)
    }
}
