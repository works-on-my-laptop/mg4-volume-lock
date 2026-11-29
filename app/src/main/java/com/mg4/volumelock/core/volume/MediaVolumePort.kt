package com.mg4.volumelock.core.volume

/**
 * 媒体组端口：调用方只有「走一步」和「读一次」两个动作，拿不到裸的读与写。
 *
 * 实现方保证：一次 [step] 的「读 → 按 [VolumeStep.plan] 决定写不写 → 写」在同一段通道事务里
 * 跑完，中间插不进第二拍按键。所以「两拍按键读到同一个旧值」这种事从结构上就发生不了，
 * 不再靠调用方记得把读和写排进同一段。
 *
 * [onResult] 跑在实现方的线程上：不要在里面做耗时的事，也不要阻塞。
 */
interface MediaVolumePort {

    /** 走一步。[onResult] 只在真有事发生时调用（写了、写失败、或通道读不到）；到头了就不回报。 */
    fun step(direction: Int, onResult: (StepResult) -> Unit)

    /** 只读一次，用于通道刚就绪时刷新界面读数。读不到就不回报（通道没了由就绪/错误回调负责说）。 */
    fun sample(onResult: (StepResult) -> Unit)
}
