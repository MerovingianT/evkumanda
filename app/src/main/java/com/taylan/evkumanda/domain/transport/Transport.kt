package com.taylan.evkumanda.domain.transport

import com.taylan.evkumanda.domain.model.Command

/**
 * Bir komutu fiziksel olarak ileten katman. Yeni donanım = yeni Transport sınıfı;
 * UI, veritabanı ve senaryolar değişmez. Hilt ile `@IntoSet` olarak kaydedilir.
 */
interface Transport {
    /** Kalıcı kimlik: "phone_ir", "broadlink:AA:BB:..", "shelly:192.168.1.40" */
    val id: String
    val displayName: String
    val capabilities: Set<Capability>

    fun supports(command: Command): Boolean
    suspend fun isAvailable(): Boolean
    suspend fun send(command: Command): Result<Unit>

    /** Öğrenme destekleyen taşıyıcılar için; desteklemiyorsa null döner. */
    suspend fun learn(timeoutMs: Long): Result<Command>? = null
}

/** Taşıyıcıdan gelen, kullanıcıya gösterilebilir hata. */
class TransportException(val reason: Reason, message: String? = null, cause: Throwable? = null) :
    Exception(message ?: reason.name, cause) {
    enum class Reason {
        NO_IR_EMITTER,
        TRANSPORT_NOT_FOUND,
        TRANSPORT_UNAVAILABLE,
        UNSUPPORTED_COMMAND,
        UNREACHABLE,
        SEND_FAILED,
    }
}
