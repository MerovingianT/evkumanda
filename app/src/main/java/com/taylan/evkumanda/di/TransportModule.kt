package com.taylan.evkumanda.di

import com.taylan.evkumanda.domain.transport.Transport
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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
}
