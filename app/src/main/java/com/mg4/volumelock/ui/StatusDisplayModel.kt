package com.mg4.volumelock.ui

import com.mg4.volumelock.core.state.LockState
import com.mg4.volumelock.core.volume.MediaLevel

/** Hero 卡片的色调档位；Composable 据此选 M3 role。 */
enum class StatusHeroTone {
    SECONDARY_CONTAINER,
    SURFACE_CONTAINER,
    ERROR_CONTAINER,
}

/** Hero 卡片的图标档位；Composable 据此选标准 Material 图标。 */
enum class StatusHeroIcon {
    CHECK,
    POWER,
    HISTORY,
    ERROR,
}

/**
 * 状态页的全部展示判断，纯 Kotlin，可在 JVM 单测里覆盖。
 * 开关关闭时，即使 [LockState] 因两条流短暂不同步仍是 ACTIVE，也一律按
 * [LockState.OFF] 渲染 hero 与音量卡，保证关闭后不会显示旧读数。
 */
data class StatusDisplayModel(
    val title: String,
    val description: String,
    val tone: StatusHeroTone,
    val icon: StatusHeroIcon,
    val showConnectingProgress: Boolean,
    val showVolumeCard: Boolean,
    val volumeValue: String?,
    val volumeMax: String?,
    val controlDescription: String,
) {
    companion object {
        fun create(
            enabled: Boolean,
            lockState: LockState,
            mediaLevel: MediaLevel?,
        ): StatusDisplayModel {
            val effectiveState = if (enabled) lockState else LockState.OFF
            val hero = when (effectiveState) {
                LockState.ACTIVE -> Hero(
                    title = "已生效",
                    description = "方向盘右侧滚轮只调媒体音量。",
                    tone = StatusHeroTone.SECONDARY_CONTAINER,
                    icon = StatusHeroIcon.CHECK,
                )

                LockState.OFF -> Hero(
                    title = "已关闭",
                    description = "方向盘滚轮按原厂方式调节音量。",
                    tone = StatusHeroTone.SURFACE_CONTAINER,
                    icon = StatusHeroIcon.POWER,
                )

                LockState.CONNECTING -> Hero(
                    title = "连接中",
                    description = "正在连接车机音量通道。",
                    tone = StatusHeroTone.SURFACE_CONTAINER,
                    icon = StatusHeroIcon.HISTORY,
                )

                LockState.CHANNEL_DOWN -> Hero(
                    title = "通道异常",
                    description = "车机音量通道不可用，滚轮已恢复原厂行为。",
                    tone = StatusHeroTone.ERROR_CONTAINER,
                    icon = StatusHeroIcon.ERROR,
                )
            }
            val showVolumeCard = effectiveState == LockState.ACTIVE
            val activeLevel = mediaLevel.takeIf { showVolumeCard }
            return StatusDisplayModel(
                title = hero.title,
                description = hero.description,
                tone = hero.tone,
                icon = hero.icon,
                showConnectingProgress = effectiveState == LockState.CONNECTING,
                showVolumeCard = showVolumeCard,
                volumeValue = activeLevel?.value?.toString(),
                volumeMax = activeLevel?.reportedMax?.toString(),
                controlDescription = if (enabled) {
                    "开启期间，下次启动车机时自动接管。"
                } else {
                    "打开后接管方向盘滚轮，并在下次启动车机时自动开启。"
                },
            )
        }

        private data class Hero(
            val title: String,
            val description: String,
            val tone: StatusHeroTone,
            val icon: StatusHeroIcon,
        )
    }
}
