package com.taylan.evkumanda.domain.model

/**
 * Klimalar gibi her tuşta tüm durumu (sıcaklık, mod, fan, swing) tek uzun mesajda gönderen cihazlar.
 *
 * Faz 1 kapsamında DEĞİL — yalnızca mimaride yer ayrılmıştır. İleride:
 *  - Cihazın güncel durumu ([State]) saklanır,
 *  - Her değişiklikte [encode] tam durumu bir [Command] (genelde [Command.IrRaw]) olarak üretir,
 *  - Marka/model başına ayrı kodlayıcı gerekir.
 */
interface StatefulIrDevice<State> {
    val modelKey: String
    fun initialState(): State
    fun encode(state: State): Command
}
