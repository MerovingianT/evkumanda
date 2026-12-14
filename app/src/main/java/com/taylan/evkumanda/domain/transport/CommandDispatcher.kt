package com.taylan.evkumanda.domain.transport

import com.taylan.evkumanda.domain.model.Command
import javax.inject.Inject
import javax.inject.Singleton

/** Bir komutu, verilen taşıyıcı kimliğine göre doğru [Transport]'a iletir. */
@Singleton
class CommandDispatcher @Inject constructor(
    private val registry: TransportRegistry,
) {
    suspend fun dispatch(transportId: String, command: Command): Result<Unit> {
        val transport = registry.find(transportId)
            ?: return Result.failure(TransportException(TransportException.Reason.TRANSPORT_NOT_FOUND, transportId))
        if (!transport.supports(command)) {
            return Result.failure(TransportException(TransportException.Reason.UNSUPPORTED_COMMAND))
        }
        return try {
            transport.send(command)
        } catch (e: TransportException) {
            Result.failure(e)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(TransportException(TransportException.Reason.SEND_FAILED, e.message, e))
        }
    }
}
