package com.taylan.evkumanda.domain.model

import com.taylan.evkumanda.ir.IrProtocolType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Bir eylemin fiziksel karşılığı. Nasıl gönderileceğine [com.taylan.evkumanda.domain.transport.Transport] karar verir.
 * JSON'da `type` alanıyla ayırt edilir (Room'da da aynı biçimde saklanır).
 */
@Serializable
sealed interface Command {

    /** Bilinen protokol: kodlayıcı ile zamanlama dizisine çevrilir. */
    @Serializable
    @SerialName("ir_protocol")
    data class IrProtocol(
        val protocol: IrProtocolType,
        val address: Long,
        val command: Long,
    ) : Command

    /** Ham IR: frekans + mikro-saniye cinsinden açık/kapalı süreleri. */
    @Serializable
    @SerialName("ir_raw")
    data class IrRaw(
        val frequencyHz: Int,
        val pattern: IntArray,
    ) : Command {
        override fun equals(other: Any?): Boolean =
            other is IrRaw && other.frequencyHz == frequencyHz && other.pattern.contentEquals(pattern)

        override fun hashCode(): Int = 31 * frequencyHz + pattern.contentHashCode()
    }

    /** RF kodu (Faz 2, köprü üzerinden). */
    @Serializable
    @SerialName("rf")
    data class Rf(
        val frequencyMhz: Double,
        val payload: ByteArray,
    ) : Command {
        override fun equals(other: Any?): Boolean =
            other is Rf && other.frequencyMhz == frequencyMhz && other.payload.contentEquals(payload)

        override fun hashCode(): Int = 31 * frequencyMhz.hashCode() + payload.contentHashCode()
    }

    /** Röle tetikleme (Faz 3). */
    @Serializable
    @SerialName("relay")
    data class Relay(
        val channel: Int,
        val mode: RelayMode,
        val pulseMs: Int = 1000,
    ) : Command
}

@Serializable
enum class RelayMode { PULSE, ON, OFF, TOGGLE }

/** Room/JSON `type` sütunu için kısa ad. */
val Command.typeKey: String
    get() = when (this) {
        is Command.IrProtocol -> "ir_protocol"
        is Command.IrRaw -> "ir_raw"
        is Command.Rf -> "rf"
        is Command.Relay -> "relay"
    }
