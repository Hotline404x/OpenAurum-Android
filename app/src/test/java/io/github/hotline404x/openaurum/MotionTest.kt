package io.github.hotline404x.openaurum

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.junit.Assert.*
import org.junit.Test

class MotionTest {
    @Test fun changesAreIndependentOfDeviceOrder() {
        val previous = setOf("usb/1", "input/2")
        assertNull(deviceChange(previous, setOf("input/2", "usb/1")))
        assertEquals(Change.Added, deviceChange(previous, previous + "usb/3"))
        assertEquals(Change.Removed, deviceChange(previous, previous - "usb/1"))
        assertEquals(Change.Replaced, deviceChange(previous, setOf("usb/3", "input/2")))
    }

    @Test fun sharedPaletteMatchesExistingPreview() {
        for (value in listOf(0xffffff, 0, 0xff61b2, 0x33aa77)) {
            for (level in 0..10) {
                val amount = Lighting(level = level).factor.toFloat()
                val colors = keyColors(rgb(value), amount)
                val rim = lerp(Color(0xff181b25), rgb(value), amount)
                assertEquals(rim, colors.rim)
                assertEquals(lerp(Color(0xff10121b), rim, .36f), colors.fill)
            }
        }
    }
}
