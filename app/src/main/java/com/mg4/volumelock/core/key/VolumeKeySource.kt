package com.mg4.volumelock.core.key

/**
 * 按键回调的注册口：接管会话只需要这一件事——开时注册、关时注销。
 *
 * 真实现是厂商输入扩展客户端（`InputExtClient`），测试用假实现记账。绑定服务、
 * 线程、Binder 事务都留在适配器里，不进会话。
 */
interface VolumeKeySource {

    /** 开：重新注册回调；关：注销回调，按键立刻回到原厂。 */
    fun setEnabled(enabled: Boolean)
}
