package com.mg4.volumelock.ui

import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.volume.MediaLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusDisplayModelTest {
    @Test
    fun activeStateShowsVolumeAndSecondaryContainerHero() {
        val model = StatusDisplayModel.create(
            enabled = true,
            lockState = LockState.ACTIVE,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30, reportedMax = 30),
        )

        assertEquals("已生效", model.title)
        assertEquals("方向盘右侧滚轮只调媒体音量。", model.description)
        assertEquals(StatusHeroTone.SECONDARY_CONTAINER, model.tone)
        assertEquals(StatusHeroIcon.CHECK, model.icon)
        assertTrue(model.showVolumeCard)
        assertEquals("8", model.volumeValue)
        assertEquals("30", model.volumeMax)
        assertEquals("开启期间，下次启动车机时自动接管。", model.controlDescription)
    }

    @Test
    fun mediaLevelDoesNotInventAReportedMaximumByDefault() {
        assertNull(MediaLevel(value = 8, min = 0, max = 30).reportedMax)
    }

    @Test
    fun activeStateWithoutReportedMaximumShowsOnlyTheValue() {
        val model = StatusDisplayModel.create(
            enabled = true,
            lockState = LockState.ACTIVE,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30, reportedMax = null),
        )

        assertTrue(model.showVolumeCard)
        assertEquals("8", model.volumeValue)
        assertNull(model.volumeMax)
    }

    @Test
    fun activeStateWithoutMediaLevelKeepsTheCardWithoutAReading() {
        val model = StatusDisplayModel.create(
            enabled = true,
            lockState = LockState.ACTIVE,
            mediaLevel = null,
        )

        assertTrue(model.showVolumeCard)
        assertNull(model.volumeValue)
        assertNull(model.volumeMax)
    }

    @Test
    fun onlyActiveStateShowsTheVolumeCard() {
        val mediaLevel = MediaLevel(value = 8, min = 0, max = 30)

        LockState.entries.forEach { state ->
            val model = StatusDisplayModel.create(
                enabled = true,
                lockState = state,
                mediaLevel = mediaLevel,
            )

            assertEquals(state.name, state == LockState.ACTIVE, model.showVolumeCard)
            if (state != LockState.ACTIVE) {
                assertNull(model.volumeValue)
                assertNull(model.volumeMax)
            }
        }
    }

    @Test
    fun offStateHidesPreviousVolumeAndUsesNeutralHero() {
        val model = StatusDisplayModel.create(
            enabled = false,
            lockState = LockState.OFF,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30),
        )

        assertEquals("已关闭", model.title)
        assertEquals("方向盘滚轮按原厂方式调节音量。", model.description)
        assertEquals(StatusHeroTone.SURFACE_CONTAINER, model.tone)
        assertEquals(StatusHeroIcon.POWER, model.icon)
        assertFalse(model.showVolumeCard)
        assertNull(model.volumeValue)
        assertNull(model.volumeMax)
        assertEquals("打开后接管方向盘滚轮，并在下次启动车机时自动开启。", model.controlDescription)
    }

    @Test
    fun disabledSwitchOverridesAnActiveLockState() {
        val model = StatusDisplayModel.create(
            enabled = false,
            lockState = LockState.ACTIVE,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30, reportedMax = 30),
        )

        assertEquals("已关闭", model.title)
        assertEquals("方向盘滚轮按原厂方式调节音量。", model.description)
        assertEquals(StatusHeroTone.SURFACE_CONTAINER, model.tone)
        assertEquals(StatusHeroIcon.POWER, model.icon)
        assertFalse(model.showVolumeCard)
        assertNull(model.volumeValue)
        assertNull(model.volumeMax)
        assertEquals("打开后接管方向盘滚轮，并在下次启动车机时自动开启。", model.controlDescription)
    }

    @Test
    fun connectingStateShowsWaitingCopyAndNeutralHeroWithoutPreviousVolume() {
        val model = StatusDisplayModel.create(
            enabled = true,
            lockState = LockState.CONNECTING,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30),
        )

        assertEquals("连接中", model.title)
        assertEquals("正在连接车机音量通道。", model.description)
        assertEquals(StatusHeroTone.SURFACE_CONTAINER, model.tone)
        assertEquals(StatusHeroIcon.HISTORY, model.icon)
        assertTrue(model.showConnectingProgress)
        assertFalse(model.showVolumeCard)
        assertNull(model.volumeValue)
        assertNull(model.volumeMax)
        assertEquals("开启期间，下次启动车机时自动接管。", model.controlDescription)
    }

    @Test
    fun channelDownStateShowsFallbackCopyAndErrorHeroWithoutPreviousVolume() {
        val model = StatusDisplayModel.create(
            enabled = true,
            lockState = LockState.CHANNEL_DOWN,
            mediaLevel = MediaLevel(value = 8, min = 0, max = 30),
        )

        assertEquals("通道异常", model.title)
        assertEquals("车机音量通道不可用，滚轮已恢复原厂行为。", model.description)
        assertEquals(StatusHeroTone.ERROR_CONTAINER, model.tone)
        assertEquals(StatusHeroIcon.ERROR, model.icon)
        assertFalse(model.showConnectingProgress)
        assertFalse(model.showVolumeCard)
        assertNull(model.volumeValue)
        assertNull(model.volumeMax)
        assertEquals("开启期间，下次启动车机时自动接管。", model.controlDescription)
    }
}
