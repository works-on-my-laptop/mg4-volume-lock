package com.mg4.volumelock.core.key

/** 方向盘音量键事件（纯数据，不依赖 android.view.KeyEvent）。 */
data class KeyPress(
    val code: Int,
    val action: Int,
    val flags: Int,
    val repeat: Int,
) {
    companion object {
        const val ACTION_DOWN = 0
        const val ACTION_UP = 1

        /** 长按确认标记：实测长按会再发一条带此 flag 的 DOWN。 */
        const val FLAG_LONG_PRESS = 128

        const val KEY_VOLUME_UP = 512
        const val KEY_VOLUME_DOWN = 513
    }
}
