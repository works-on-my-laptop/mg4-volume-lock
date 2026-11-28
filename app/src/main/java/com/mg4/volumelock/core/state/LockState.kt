package com.mg4.volumelock.core.state

/** 界面状态（业务语义，UI 只做映射）。 */
enum class LockState {
    /** 开关关闭：按键为原厂行为 */
    OFF,

    /** 已开启，通道连接中 */
    CONNECTING,

    /** 已生效 */
    ACTIVE,

    /** 通道异常：按键已回落原厂 */
    CHANNEL_DOWN,
}
