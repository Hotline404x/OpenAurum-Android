package io.github.hotline404x.openaurum

import org.junit.Assert.assertEquals
import org.junit.Test

class WheelTest {
    @Test fun centerAndEdge() {
        assertEquals(0xffffff, wheelColor(0f, 0f, 10f))
        assertEquals(0xff0000, wheelColor(10f, 0f, 10f))
        assertEquals(0x00ffff, wheelColor(-10f, 0f, 10f))
    }

    @Test fun verticalDragMatchesSweepDirection() {
        assertEquals(hue(270f), wheelColor(0f, -10f, 10f))
        assertEquals(hue(90f), wheelColor(0f, 10f, 10f))
    }

    @Test fun saturationTracksDistanceAndClampsOutside() {
        assertEquals(hue(0f, .5f), wheelColor(5f, 0f, 10f))
        assertEquals(wheelColor(6f, 8f, 10f), wheelColor(60f, 80f, 10f))
    }
}
