package com.taylan.evkumanda.ir

/**
 * Desteklenen IR protokolleri. [flipperName], Flipper `.ir` dosyalarındaki `protocol:` değeridir.
 * Adres/komut anlamları Flipper Zero firmware'iyle birebir aynıdır; böylece Flipper-IRDB kayıtları
 * doğrudan kullanılabilir.
 */
enum class IrProtocolType(val flipperName: String, val frequencyHz: Int) {
    NEC("NEC", 38_000),
    NEC_EXT("NECext", 38_000),
    NEC42("NEC42", 38_000),
    NEC42_EXT("NEC42ext", 38_000),
    SAMSUNG32("Samsung32", 38_000),
    RC5("RC5", 36_000),
    RC5X("RC5X", 36_000),
    RC6("RC6", 36_000),
    SIRC("SIRC", 40_000),
    SIRC15("SIRC15", 40_000),
    SIRC20("SIRC20", 40_000),
    KASEIKYO("Kaseikyo", 38_000),
    RCA("RCA", 38_000),
    PIONEER("Pioneer", 40_000),
    ;

    companion object {
        private val byName = entries.associateBy { it.flipperName.lowercase() }

        fun fromFlipperName(name: String): IrProtocolType? = byName[name.trim().lowercase()]
    }
}
