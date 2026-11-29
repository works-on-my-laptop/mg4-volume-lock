package com.mg4.volumelock.core.session

/**
 * 适配器报告给接管会话的事实：通道就绪与否、连不上、按键回调注册与否、按键通道报错。
 *
 * 只描述发生了什么，不带结论——「所以界面该显示哪个状态、按键归不归我们」由
 * [TakeoverSession] 一处推出来，适配器不参与判断。
 */
sealed interface TakeoverFact {

    /** 音量通道就绪 / 断开。 */
    data class ChannelReady(val ready: Boolean) : TakeoverFact

    /** 音量通道绑不上、握手失败、或 binder 死亡。 */
    data class ChannelFailed(val reason: String) : TakeoverFact

    /** 按键回调注册 / 注销。 */
    data class KeysRegistered(val registered: Boolean) : TakeoverFact

    /** 按键通道报错（绑不上输入扩展、注册失败）。 */
    data class KeyChannelFailed(val reason: String) : TakeoverFact
}
