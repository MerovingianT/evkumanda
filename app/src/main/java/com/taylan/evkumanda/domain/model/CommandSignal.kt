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

/** Flipper `.ir` sinyalini uygulama komutuna çevirir. */
fun com.taylan.evkumanda.ir.parser.IrSignal.toCommand(): Command = when (this) {
    is com.taylan.evkumanda.ir.parser.IrSignal.Parsed -> Command.IrProtocol(protocol, address, command)
    is com.taylan.evkumanda.ir.parser.IrSignal.Raw -> Command.IrRaw(frequencyHz, pattern)
}
