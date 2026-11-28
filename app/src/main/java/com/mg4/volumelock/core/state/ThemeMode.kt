package com.mg4.volumelock.core.state

/** 主题偏好：自动跟随系统 / 强制浅色 / 强制深色。 */
enum class ThemeMode(val storedValue: String, val label: String) {
    AUTO("auto", "自动"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色"),
    ;

    companion object {
        fun fromStored(value: String?): ThemeMode =
            entries.firstOrNull { it.storedValue == value } ?: AUTO
    }
}
