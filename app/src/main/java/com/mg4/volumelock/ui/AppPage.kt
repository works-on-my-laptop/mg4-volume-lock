package com.mg4.volumelock.ui

/** 顶层页面，按顶部导航顺序排列。 */
enum class AppPage(val label: String) {
    STATUS("状态"),
    ACTIVITY("最近事件"),
    HELP("使用说明"),
    ABOUT("关于"),
    ;

    companion object {
        val startDestination: AppPage = STATUS
    }
}
