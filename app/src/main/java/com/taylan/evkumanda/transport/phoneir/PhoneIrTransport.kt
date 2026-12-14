package com.taylan.evkumanda.transport.phoneir

import android.util.Log
import com.taylan.evkumanda.di.IoDispatcher
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.transport.Capability
import com.taylan.evkumanda.domain.transport.Transport
import com.taylan.evkumanda.domain.transport.TransportException
import com.taylan.evkumanda.ir.encoder.IrEncoders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Telefonun dahili IR vericisi. */
@Singleton
class PhoneIrTransport @Inject constructor(
    private val emitter: IrEmitter,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
) : Transport {

    override val id: String = ID
    override val displayName: String = "Telefon IR"
    override val capabilities: Set<Capability> = setOf(Capability.IR_SEND)

    private val mutex = Mutex()
    private var lastTransmitEndMs = 0L

    /** RC5/RC6 toggle durumu: aynı komut kısa süre içinde tekrar gelirse (basılı tutma) toggle değişmez. */
    private val toggles = HashMap<Command.IrProtocol, Pair<Long, Boolean>>()

    override fun supports(command: Command): Boolean =
        command is Command.IrProtocol || command is Command.IrRaw

    override suspend fun isAvailable(): Boolean = emitter.hasEmitter()

    fun carrierFrequencies(): List<IntRange> = emitter.carrierFrequencies()

    override suspend fun send(command: Command): Result<Unit> {
        if (!emitter.hasEmitter()) {
            return Result.failure(TransportException(TransportException.Reason.NO_IR_EMITTER))
        }
        return mutex.withLock {
            val (frequency, pattern) = when (command) {
                is Command.IrProtocol -> {
                    val encoder = IrEncoders.forProtocol(command.protocol)
                    val toggle = if (IrEncoders.usesToggle(command.protocol)) nextToggle(command) else false
                    encoder.frequencyHz to encoder.encode(command.address, command.command, toggle)
                }
                is Command.IrRaw -> command.frequencyHz to command.pattern
                else -> return@withLock Result.failure(TransportException(TransportException.Reason.UNSUPPORTED_COMMAND))
            }
            if (pattern.isEmpty()) return@withLock Result.success(Unit)

            val freq = PatternUtils.pickFrequency(frequency, emitter.carrierFrequencies())
            if (freq != frequency) Log.i(TAG, "Frekans $frequency Hz desteklenmiyor, $freq Hz kullanılıyor")

            runCatching {
                for (chunk in PatternUtils.split(pattern)) {
                    val wait = MIN_GAP_MS - (clock.nowMs() - lastTransmitEndMs)
                    if (wait > 0) delay(wait)
                    withContext(io) { emitter.transmit(freq, chunk) }
                    lastTransmitEndMs = clock.nowMs()
                }
            }.fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(TransportException(TransportException.Reason.SEND_FAILED, it.message, it)) },
            )
        }
    }

    private fun nextToggle(command: Command.IrProtocol): Boolean {
        val now = clock.nowMs()
        val previous = toggles[command]
        val toggle = when {
            previous == null -> false
            now - previous.first <= HELD_WINDOW_MS -> previous.second
            else -> !previous.second
        }
        toggles[command] = now to toggle
        return toggle
    }

    companion object {
        const val ID = "phone_ir"
        const val MIN_GAP_MS = 40L
        const val HELD_WINDOW_MS = 250L
        private const val TAG = "PhoneIrTransport"
    }
}

/** Test edilebilir zaman kaynağı. */
fun interface Clock {
    fun nowMs(): Long
}
