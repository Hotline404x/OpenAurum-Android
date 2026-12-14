package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class FastPreviewTest {
    @Test fun allChannelsMatchNumericValues() {
        val out = CharArray(7)
        for (value in 0..255) {
            for ((index, shift) in listOf(16, 8, 0).withIndex()) {
                val color = value shl shift
                val count = formatReadout(color, shift, out)
                assertEquals("RGB"[index] + " " + value, String(out, 0, count))
                val hex = formatReadout(color, -1, out)
                assertEquals("#%06X".format(color), String(out, 0, hex))
            }
        }
    }

    @Test fun previewMatchesEveryPhysicalPosition() {
        assertEquals(63, boardCells.map { it.key.index }.toSet().size)
        for (cell in boardCells) {
            val y = cell.y + .5f
            assertEquals(cell.key, boardKeyAt(cell.left, y))
            assertEquals(cell.key, boardKeyAt(cell.left + cell.key.width - .001f, y))
        }
        assertEquals(76, boardKeyAt(14.5f, 1.5f)?.index)
        assertEquals(76, boardKeyAt(14.5f, 2.5f)?.index)
        assertNull(boardKeyAt(-1f, 0f))
        assertNull(boardKeyAt(15f, 4f))
        assertNull(boardKeyAt(0f, 5f))
    }
}
