package com.taylan.evkumanda.domain.model

/** Cihaz ikon anahtarları. UI bunları Material ikonlarına eşler. */
object DeviceIcons {
    const val SPEAKER = "speaker"
    const val HEATER = "heater"
    const val FAN = "fan"
    const val TV = "tv"
    const val LIGHT = "light"
    const val PROJECTOR = "projector"
    const val AC = "ac"
    const val GARAGE = "garage"
    const val GATE = "gate"
    const val POOL = "pool"
    const val OTHER = "other"

    val all = listOf(SPEAKER, HEATER, FAN, TV, LIGHT, PROJECTOR, AC, GARAGE, GATE, POOL, OTHER)

    /** Yanlışlıkla tetiklenmesi istenmeyen cihazlar; yeni eklenirken onay varsayılan olarak açılır. */
    fun requiresConfirmationByDefault(icon: String) = icon in setOf(GARAGE, GATE, POOL)
}
