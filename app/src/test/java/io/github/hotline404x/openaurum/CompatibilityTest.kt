package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class CompatibilityTest {
    @Test fun genericLightingIsRestrictedToExternalRgbKeyboardLights() {
        assertTrue(eligibleAndroidRgb(true, true, 1, 2, true, true))
        assertFalse(eligibleAndroidRgb(false, true, 1, 2, true, true))
        assertFalse(eligibleAndroidRgb(true, false, 1, 2, true, true))
        assertFalse(eligibleAndroidRgb(true, true, 1, 2, false, true))
        assertFalse(eligibleAndroidRgb(true, true, 1, 2, true, false))
        assertFalse(eligibleAndroidRgb(true, true, 0x36AE, 0xFE9C, true, true))
    }

    @Test fun referenceHasNoConfirmedControl() {
        val entry = viaCatalog(sequenceOf("keychron\tKeychron Q1\t3434\t0100", "malformed")).single()
        assertEquals(Compatibility.REFERENCE, entry.status)
        assertTrue(entry.matches("Keychron 3434:0100"))
        assertTrue(entry.matches("Q1 VIA 34340100"))
        assertFalse(entry.matches("Aurum"))
    }
}
