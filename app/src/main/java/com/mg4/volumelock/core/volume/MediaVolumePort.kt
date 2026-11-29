package com.mg4.volumelock.core.volume

/**
 * 媒体音量通道（端口）。
 *
 * 实现方保证：[onChannelThread] 里的整段代码在同一条通道线程上完整跑完，
 * 期间不会有另一拍按键或另一段读写插进来——步进的「读 → 算 → 写」因此是原子的。
 * [onChannelThread] 之外的调用不做线程保证。
 */
interface MediaVolumePort {

    /** 把一段活排到通道线程，整段执行完才轮到下一段。 */
    fun onChannelThread(block: () -> Unit)

    /** 读一次媒体组：当前值 + 范围。null 表示通道不可用。只在通道线程调用。 */
    fun read(): MediaLevel?

    /** 写一次媒体组，返回是否写成功。只在通道线程调用。 */
    fun write(value: Int): Boolean
}
