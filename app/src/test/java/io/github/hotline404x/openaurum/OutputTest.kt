package io.github.hotline404x.openaurum

import android.media.AudioDeviceInfo
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class OutputTest {
    @Test fun startupWaitsForBothSignalsAndNeverRepeats() {
        val startup=StartupCue()
        assertFalse(startup.take(true,true))
        startup.request()
        assertFalse(startup.take(false,true))
        assertFalse(startup.take(true,false))
        assertTrue(startup.take(true,true))
        assertFalse(startup.take(true,true))
        startup.request()
        startup.cancel()
        assertFalse(startup.take(true,true))
    }

    @Test fun referenceHasThreeIsolatedTonesAndNoClipping() {
        val frames=referencePcm()
        assertEquals(28800,frames.size)
        assertTrue(frames.max()>10000)
        assertTrue(frames.all { abs(it.toInt())<18000 })
        val frequencies=listOf(440,660,880)
        frequencies.forEachIndexed { slot,hz ->
            val start=slot*9600
            fun amplitude(f:Int):Double {
                val phase=2*PI*f/sampleRate
                val terms=1200 until 6000
                val re=terms.sumOf { frames[it+start]*cos(phase*it) }
                val im=terms.sumOf { frames[it+start]*sin(phase*it) }
                return 2*hypot(re,im)/terms.count()
            }
            assertTrue(amplitude(hz)>14000)
            frequencies.filter { it!=hz }.forEach { assertTrue(amplitude(it)<2) }
            assertTrue((8160 until 9600).all { frames[start+it].toInt()==0 })
        }
    }

    @Test fun reportSeparatesActualFrameProgressFromDestination() {
        val usb=OutputCheck(14400,28800,AudioDeviceInfo.TYPE_USB_HEADSET)
        assertTrue(usb.describe(true).contains("USB"))
        assertTrue(usb.describe(true).contains("50%"))
        assertTrue(usb.copy(route=AudioDeviceInfo.TYPE_BLUETOOTH_A2DP).describe(false).contains("Bluetooth"))
        assertTrue(usb.copy(played=0).describe(true).contains("parada"))
        assertTrue(usb.copy(route=0).describe(true).contains("não identificada"))
    }
}
