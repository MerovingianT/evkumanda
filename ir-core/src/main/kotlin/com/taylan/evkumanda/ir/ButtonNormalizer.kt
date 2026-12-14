package com.taylan.evkumanda.ir

/**
 * Serbest tuş adlarını ("Power", "pwr", "On/Off", "Vol_dn"...) standart adlara çevirir.
 * Tanınmayan adlar büyük harfe çevrilmiş ve temizlenmiş halleriyle döner.
 */
object ButtonNormalizer {

    const val POWER = "POWER"
    const val POWER_ON = "POWER_ON"
    const val POWER_OFF = "POWER_OFF"
    const val VOL_UP = "VOL_UP"
    const val VOL_DOWN = "VOL_DOWN"
    const val MUTE = "MUTE"
    const val INPUT = "INPUT"
    const val MODE = "MODE"
    const val TEMP_UP = "TEMP_UP"
    const val TEMP_DOWN = "TEMP_DOWN"
    const val FAN = "FAN"
    const val FAN_UP = "FAN_UP"
    const val FAN_DOWN = "FAN_DOWN"
    const val TIMER = "TIMER"
    const val OSC = "OSC"
    const val PLAY_PAUSE = "PLAY_PAUSE"
    const val PLAY = "PLAY"
    const val PAUSE = "PAUSE"
    const val STOP = "STOP"
    const val NEXT = "NEXT"
    const val PREV = "PREV"
    const val CH_UP = "CH_UP"
    const val CH_DOWN = "CH_DOWN"
    const val BLUETOOTH = "BLUETOOTH"
    const val SLEEP = "SLEEP"
    const val BRIGHT_UP = "BRIGHT_UP"
    const val BRIGHT_DOWN = "BRIGHT_DOWN"
    const val BASS_UP = "BASS_UP"
    const val BASS_DOWN = "BASS_DOWN"
    const val UP = "UP"
    const val DOWN = "DOWN"
    const val LEFT = "LEFT"
    const val RIGHT = "RIGHT"
    const val OK = "OK"
    const val MENU = "MENU"
    const val BACK = "BACK"
    const val HOME = "HOME"

    /** Taramada kullanılan güç tuşları (öncelik sırasıyla). */
    val POWER_BUTTONS = listOf(POWER, POWER_ON, POWER_OFF)

    private val synonyms: Map<String, String> = buildMap {
        fun map(target: String, vararg keys: String) = keys.forEach { put(it, target) }
        map(POWER, "POWER", "PWR", "ON_OFF", "ONOFF", "POWER_TOGGLE", "STANDBY", "POWER_ON_OFF", "POWER_ONOFF",
            "TOGGLE", "POWER_STANDBY", "ON_STANDBY", "POWERTOGGLE", "POWER_BUTTON", "PWR_ON_OFF", "STAND_BY")
        map(POWER_ON, "ON", "POWER_ON", "PWR_ON", "POWERON", "TURN_ON", "DISCRETE_ON")
        map(POWER_OFF, "OFF", "POWER_OFF", "PWR_OFF", "POWEROFF", "TURN_OFF", "DISCRETE_OFF")
        map(VOL_UP, "VOL_UP", "VOL+", "VOLUME_UP", "VOLUP", "V+", "VOLUME+", "VOL_PLUS", "VOLUME_PLUS", "VOL_U")
        map(VOL_DOWN, "VOL_DN", "VOL_DOWN", "VOL-", "VOLUME_DOWN", "VOLDN", "VOLDOWN", "V-", "VOLUME-", "VOL_MINUS",
            "VOLUME_MINUS", "VOLUME_DN", "VOL_D")
        map(MUTE, "MUTE", "MUTING", "SOUND_OFF", "AUDIO_MUTE", "MUTE_TOGGLE")
        map(INPUT, "INPUT", "SOURCE", "SRC", "INPUT_SELECT", "SOURCE_SELECT", "SELECT_INPUT", "INPUT_SOURCE")
        map(MODE, "MODE", "FUNCTION", "FUNC")
        map(TEMP_UP, "TEMP_UP", "TEMP+", "TEMPERATURE_UP", "TEMP_PLUS", "HEAT_UP", "WARMER")
        map(TEMP_DOWN, "TEMP_DOWN", "TEMP_DN", "TEMP-", "TEMPERATURE_DOWN", "TEMP_MINUS", "HEAT_DOWN", "COOLER")
        map(FAN, "FAN", "FAN_SPEED", "SPEED", "WIND_SPEED", "FAN_MODE", "WIND")
        map(FAN_UP, "FAN_UP", "SPEED_UP", "SPEED+", "FAN+", "FAN_SPEED_UP")
        map(FAN_DOWN, "FAN_DOWN", "FAN_DN", "SPEED_DOWN", "SPEED_DN", "SPEED-", "FAN-", "FAN_SPEED_DOWN")
        map(TIMER, "TIMER", "TIME", "TIMER_SET", "SET_TIMER")
        map(OSC, "OSC", "OSCILLATE", "OSCILLATION", "ROTATE", "ROTATION", "SWING", "SWIVEL")
        map(PLAY_PAUSE, "PLAY_PAUSE", "PLAY_PAUS", "PLAYPAUSE", "PLAY/PAUSE", "PAUSE_PLAY")
        map(PLAY, "PLAY")
        map(PAUSE, "PAUSE")
        map(STOP, "STOP")
        map(NEXT, "NEXT", "SKIP", "NEXT_TRACK", "SKIP_FWD", "SKIP_FORWARD", "FORWARD_SKIP", "TRACK+", ">>|")
        map(PREV, "PREV", "PREVIOUS", "PREV_TRACK", "SKIP_BACK", "SKIP_REV", "TRACK-", "|<<")
        map(CH_UP, "CH_UP", "CH+", "CHANNEL_UP", "CH_NEXT", "CHAN_UP", "P+")
        map(CH_DOWN, "CH_DOWN", "CH_DN", "CH-", "CHANNEL_DOWN", "CH_PREV", "CHAN_DOWN", "P-")
        map(BLUETOOTH, "BLUETOOTH", "BT", "BT_PAIR", "PAIR", "PAIRING")
        map(SLEEP, "SLEEP", "SLEEP_MODE", "NIGHT")
        map(BRIGHT_UP, "BRIGHT_UP", "BRIGHTNESS_UP", "BRIGHTER", "BRIGHT+", "BRIGHTNESS+", "LIGHT_UP", "DIM_UP")
        map(BRIGHT_DOWN, "BRIGHT_DOWN", "BRIGHT_DN", "BRIGHTNESS_DOWN", "BRIGHTNESS_DN", "DIMMER", "DIM",
            "BRIGHT-", "BRIGHTNESS-", "LIGHT_DOWN", "DIM_DOWN")
        map(BASS_UP, "BASS_UP", "BASS+", "BASS_PLUS")
        map(BASS_DOWN, "BASS_DOWN", "BASS_DN", "BASS-", "BASS_MINUS")
        map(UP, "UP", "ARROW_UP", "CURSOR_UP")
        map(DOWN, "DOWN", "ARROW_DOWN", "CURSOR_DOWN")
        map(LEFT, "LEFT", "ARROW_LEFT", "CURSOR_LEFT")
        map(RIGHT, "RIGHT", "ARROW_RIGHT", "CURSOR_RIGHT")
        map(OK, "OK", "ENTER", "SELECT", "CONFIRM")
        map(MENU, "MENU", "SETUP", "SETTINGS")
        map(BACK, "BACK", "RETURN", "EXIT")
        map(HOME, "HOME")
    }

    /** "On/Off " → "ON_OFF"; "Vol+" → "VOL+". */
    fun sanitize(name: String): String =
        name.trim().uppercase()
            .replace('/', '_')
            .replace(Regex("[^A-Z0-9+\\-|<>]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')

    fun normalize(name: String): String {
        val key = sanitize(name)
        synonyms[key]?.let { return it }
        synonyms[key.replace("_", "")]?.let { return it }
        return key
    }
}
