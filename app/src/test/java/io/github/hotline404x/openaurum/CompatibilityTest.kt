package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class CompatibilityTest {
    @Test fun genericLightingIsRestrictedToExternalRgbKeyboardLights() {
        assertTrue(eligibleAndroidLight(true, true, 1, 2, true, true))
        assertFalse(eligibleAndroidLight(false, true, 1, 2, true, true))
        assertFalse(eligibleAndroidLight(true, false, 1, 2, true, true))
        assertFalse(eligibleAndroidLight(true, true, 1, 2, false, true))
        assertFalse(eligibleAndroidLight(true, true, 1, 2, true, false))
        assertFalse(eligibleAndroidLight(true, true, 0x36AE, 0xFE9C, true, true))
    }

    @Test fun monochromeLevelUsesAlphaOnly() {
        assertEquals(0x80000000.toInt(), androidBrightnessFrame(Lighting(level = 5), 0f))
        assertEquals(0, androidBrightnessFrame(Lighting(mode = 0), 0f))
        val breathing = Lighting(mode = 2)
        assertTrue((androidBrightnessFrame(breathing, 0f) ushr 24) > (androidBrightnessFrame(breathing, .5f) ushr 24))
    }

    @Test fun referenceHasNoConfirmedControl() {
        val entry = viaCatalog(sequenceOf("keychron\tKeychron Q1\t3434\t0100", "malformed")).single()
        assertEquals(Compatibility.REFERENCE, entry.status)
        assertTrue(entry.matches("Keychron 3434:0100"))
        assertTrue(entry.matches("Q1 VIA 34340100"))
        assertFalse(entry.matches("Aurum"))
    }
}
