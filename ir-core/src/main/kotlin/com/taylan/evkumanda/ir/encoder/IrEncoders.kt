package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType

/** Protokol → kodlayıcı eşlemesi. */
object IrEncoders {
    private val encoders: Map<IrProtocolType, IrEncoder> = IrProtocolType.entries.associateWith { create(it) }

    fun forProtocol(protocol: IrProtocolType): IrEncoder = encoders.getValue(protocol)

    private fun create(p: IrProtocolType): IrEncoder = when (p) {
        IrProtocolType.NEC, IrProtocolType.NEC_EXT, IrProtocolType.NEC42, IrProtocolType.NEC42_EXT -> NecEncoder(p)
        IrProtocolType.SAMSUNG32 -> Samsung32Encoder()
        IrProtocolType.RC5, IrProtocolType.RC5X -> Rc5Encoder(p)
        IrProtocolType.RC6 -> Rc6Encoder()
        IrProtocolType.SIRC, IrProtocolType.SIRC15, IrProtocolType.SIRC20 -> SircEncoder(p)
        IrProtocolType.KASEIKYO -> KaseikyoEncoder()
        IrProtocolType.RCA -> RcaEncoder()
        IrProtocolType.PIONEER -> PioneerEncoder()
    }

    /** Toggle biti kullanan protokoller (her basışta değişir). */
    fun usesToggle(protocol: IrProtocolType): Boolean =
        protocol == IrProtocolType.RC5 || protocol == IrProtocolType.RC5X || protocol == IrProtocolType.RC6
}
