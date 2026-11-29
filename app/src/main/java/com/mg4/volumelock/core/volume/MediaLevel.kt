package com.mg4.volumelock.core.volume

/** 媒体组的一次读数：当前值 + 车机上报的范围（MG4 实测 min=0 max=30）。 */
data class MediaLevel(
    val value: Int,
    val min: Int,
    val max: Int,
)
