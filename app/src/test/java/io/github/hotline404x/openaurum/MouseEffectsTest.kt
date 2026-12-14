package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class MouseEffectsTest {
    @Test fun estimatesUsingCentimetersEvenWhenAxesRotate() {
        for (cm in listOf(5, 10, 20)) {
            val counts = 800f * cm / 2.54f
            val m = DpiMeasurement(12, cm)
            repeat(10) { m.add(12, -counts * 0.06f, counts * 0.08f) }
            assertEquals(800, m.estimate())
        }
    }

    @Test fun ignoresOtherDevicesAndCancelledMotion() {
        val m = DpiMeasurement(12, 10)
        m.add(13, 4000f, 0f)
        m.add(12, Float.NaN, 0f)
        m.add(12, 25f, -2f)
        m.add(12, -25f, 2f)
        assertNull(m.estimate())
        assertThrows(IllegalArgumentException::class.java) { DpiMeasurement(12, 0) }
    }

    @Test fun goalIsSeparateFromMeasurement() {
        assertEquals(1600, dpiTarget("1600"))
        for (text in listOf("0","", "-12","DPI", "1000000")) assertNull(dpiTarget(text))
    }

    @Test fun localizedEffectsCoverAllModes() {
        assertEquals(17, modes.size)
        assertEquals(17, modes.indices.map { effectName(it, true) }.toSet().size)
        for (mode in modes.indices) {
            assertEquals(modes[mode], effectName(mode, false))
            assertTrue(effectDescription(mode, true).isNotBlank())
            assertTrue(effectDescription(mode, false).isNotBlank())
        }
    }

    @Test fun singleColorSpinCannotSendEvenOnePacket() {
        val spin = Lighting(mode = 3, color = 0x8938df, rainbow = true, spinPreview = true)
        assertFalse(spin.multi)
        assertTrue(spin.previewOnly)
        assertTrue(spin.copy(spinPreview = false).multi)
        assertTrue(Lighting(mode = 4).multi)
        var calls = 0
        assertThrows(IllegalArgumentException::class.java) {
            LightingSession { packet, _ -> calls++; packet }.apply(spin)
        }
        assertEquals(0, calls)
        val wave = spin.horizontalWave()
        assertEquals(5, wave.mode)
        assertFalse(wave.previewOnly)
        assertFalse(wave.multi)
        assertEquals(spin.color, wave.color)
    }
}
