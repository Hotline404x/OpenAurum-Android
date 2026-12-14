package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class HexColorTest {
    @Test fun acceptsAndroidArgbAndIgnoresOpacity() {
        for (code in listOf("#FF8938DF", "008938df", "  #7f8938Df  ", "8938df", "#8938DF")) {
            assertEquals(0x8938df, parseHexColor(code))
        }
    }

    @Test fun preservesZeroesAndFullRgbRange() {
        for (color in listOf(0, 1, 0x004400, 0x00ffff, 0xff0000, 0xffffff)) {
            assertEquals(color, parseHexColor(hexColor(color)))
        }
        assertEquals("#000001", hexColor(1))
        assertEquals("#8938DF", hexColor(0x8938df))
        assertEquals(0xffffff, parseHexColor("#FFFFFFFF"))
    }

    @Test fun rejectsPartialInputInvalidAlphaAndExtraCharacters() {
        for (code in listOf("", "#", "abc", "#12345", "#1234567", "123456789", "##8938DF",
            "0x8938DF", "#ZZ8938DF", "89 38DF", "+12345", "-12345", "89ZZDF", "１２３４５６")) {
            assertNull(code, parseHexColor(code))
        }
    }

    @Test fun selectedColorFitsLightingAndPerKeyPaint() {
        val color = requireNotNull(parseHexColor("#FF8938DF"))
        val light = Lighting(color = color, mode = 16, paint = mapOf(111 to color))
        assertEquals(0x8938df, light.rgb(111))
    }
}
