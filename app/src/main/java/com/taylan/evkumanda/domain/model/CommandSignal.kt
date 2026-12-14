package com.taylan.evkumanda.domain.model

import com.taylan.evkumanda.ir.decoder.IrRawDecoder
import com.taylan.evkumanda.ir.decoder.SignalKey

/** Kod veritabanındaki `signal_key` ile eşleşen kimlik; IR olmayan komutlar için null. */
fun Command.signalKey(): String? = when (this) {
    is Command.IrProtocol -> SignalKey.parsed(protocol, address, command)
    is Command.IrRaw -> IrRawDecoder.decode(pattern)?.let { SignalKey.parsed(it.protocol, it.address, it.command) }
        ?: IrRawDecoder.rawSignature(frequencyHz, pattern)
    else -> null
}
