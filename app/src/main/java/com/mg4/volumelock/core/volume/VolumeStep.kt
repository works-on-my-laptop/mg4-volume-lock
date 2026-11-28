package com.mg4.volumelock.core.volume

/** 音量步进与上下限钳制（只算媒体组，绝不碰导航组）。 */
object VolumeStep {

    /** direction: +1 加、-1 减。 */
    fun next(current: Int, direction: Int, min: Int, max: Int): Int {
        if (max <= min) return min
        return (current + direction).coerceIn(min, max)
    }
}
