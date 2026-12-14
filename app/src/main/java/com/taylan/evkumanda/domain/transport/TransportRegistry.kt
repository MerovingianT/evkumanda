package com.taylan.evkumanda.domain.transport

import javax.inject.Inject
import javax.inject.Singleton

/** Hilt'in topladığı tüm taşıyıcıları tutar ve `transportId` ile bulur. */
@Singleton
class TransportRegistry @Inject constructor(
    transports: Set<@JvmSuppressWildcards Transport>,
) {
    private val byId = transports.associateBy { it.id }

    val all: List<Transport> = transports.sortedBy { it.displayName }

    fun find(transportId: String): Transport? = byId[transportId]
}
