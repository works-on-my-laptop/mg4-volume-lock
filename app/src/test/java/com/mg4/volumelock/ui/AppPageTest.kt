package com.mg4.volumelock.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AppPageTest {
    @Test
    fun destinationsExposeTheApprovedLabelsInOrder() {
        assertEquals(
            listOf("状态", "最近事件", "使用说明", "关于"),
            AppPage.entries.map(AppPage::label),
        )
    }

    @Test
    fun appStartsOnTheStatusPage() {
        assertEquals(AppPage.STATUS, AppPage.startDestination)
    }
}
