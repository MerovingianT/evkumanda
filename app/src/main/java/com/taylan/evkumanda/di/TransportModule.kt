package com.taylan.evkumanda.di

import com.taylan.evkumanda.domain.transport.Transport
import com.taylan.evkumanda.transport.phoneir.AndroidIrEmitter
import com.taylan.evkumanda.transport.phoneir.IrEmitter
import com.taylan.evkumanda.transport.phoneir.PhoneIrTransport
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

/**
 * Taşıyıcı kayıtları. Yeni bir taşıyıcı eklemek için buraya şu biçimde bir bağlama ekle:
 *
 * ```
 * @Binds @IntoSet abstract fun broadlink(t: BroadlinkTransport): Transport
 * ```
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class TransportModule {
    @Multibinds
    abstract fun transports(): Set<Transport>

    @Binds
    @IntoSet
    abstract fun phoneIr(t: PhoneIrTransport): Transport

    @Binds
    abstract fun irEmitter(e: AndroidIrEmitter): IrEmitter
}
