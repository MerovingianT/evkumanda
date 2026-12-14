package com.taylan.evkumanda.transport.phoneir

import android.content.Context
import android.hardware.ConsumerIrManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** [ConsumerIrManager] soyutlaması; testlerde sahtesi kullanılır. */
interface IrEmitter {
    fun hasEmitter(): Boolean

    /** Desteklenen taşıyıcı frekans aralıkları (Hz). Bilinmiyorsa boş liste. */
    fun carrierFrequencies(): List<IntRange>

    /** Bloklayıcıdır. [pattern] mikro-saniye cinsinden, "açık" ile başlar. */
    fun transmit(frequencyHz: Int, pattern: IntArray)
}

@Singleton
class AndroidIrEmitter @Inject constructor(
    @ApplicationContext context: Context,
) : IrEmitter {
    private val manager: ConsumerIrManager? = context.getSystemService(ConsumerIrManager::class.java)

    override fun hasEmitter(): Boolean = runCatching { manager?.hasIrEmitter() == true }.getOrDefault(false)

    override fun carrierFrequencies(): List<IntRange> =
        runCatching {
            manager?.carrierFrequencies?.map { it.minFrequency..it.maxFrequency }.orEmpty()
        }.getOrDefault(emptyList())

    override fun transmit(frequencyHz: Int, pattern: IntArray) {
        val m = manager ?: error("IR verici yok")
        m.transmit(frequencyHz, pattern)
    }
}
