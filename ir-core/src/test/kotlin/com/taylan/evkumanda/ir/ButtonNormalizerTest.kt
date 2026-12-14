package com.taylan.evkumanda.ir

import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonNormalizerTest {

    @Test
    fun `guc tusu esanlamlilari`() {
        listOf("Power", "POWER", "pwr", "On/Off", "on_off", "Power Toggle", " Standby ").forEach {
            assertEquals(it, ButtonNormalizer.POWER, ButtonNormalizer.normalize(it))
        }
        assertEquals(ButtonNormalizer.POWER_ON, ButtonNormalizer.normalize("On"))
        assertEquals(ButtonNormalizer.POWER_OFF, ButtonNormalizer.normalize("Power_off"))
    }

    @Test
    fun `ses tuslari`() {
        listOf("Vol_up", "VOL+", "Volume Up", "vol up").forEach {
            assertEquals(it, ButtonNormalizer.VOL_UP, ButtonNormalizer.normalize(it))
        }
        listOf("Vol_dn", "VOL-", "Volume_Down", "vol down").forEach {
            assertEquals(it, ButtonNormalizer.VOL_DOWN, ButtonNormalizer.normalize(it))
        }
    }

    @Test
    fun `isitici ve fan tuslari`() {
        assertEquals(ButtonNormalizer.TEMP_UP, ButtonNormalizer.normalize("Temp+"))
        assertEquals(ButtonNormalizer.OSC, ButtonNormalizer.normalize("Oscillate"))
        assertEquals(ButtonNormalizer.FAN, ButtonNormalizer.normalize("Speed"))
        assertEquals(ButtonNormalizer.INPUT, ButtonNormalizer.normalize("Source"))
    }

    @Test
    fun `taninmayan ad temizlenir`() {
        assertEquals("BASS_BOOST", ButtonNormalizer.normalize("Bass  Boost!"))
    }
}
