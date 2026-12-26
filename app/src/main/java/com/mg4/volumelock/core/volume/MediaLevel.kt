package com.mg4.volumelock.core.volume

/**
 * 媒体组的一次读数：当前值 + 车机上报的范围（MG4 实测 min=0 max=30）。
 *
 * [max] 是步进用的上限，读不到车机上报时保留兜底值；
 * [reportedMax] 只在车机真的上报了上限时有值，界面据此显示分母；
 * 没显式给出时保持 null，不把 [max] 的兜底值冒充成车机上报。
 */
data class MediaLevel(
    val value: Int,
    val min: Int,
    val max: Int,
    val reportedMax: Int? = null,
)
