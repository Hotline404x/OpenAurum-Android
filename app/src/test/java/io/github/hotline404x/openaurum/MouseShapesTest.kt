package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class MouseShapesTest {
    @Test fun menuOnlyListsMiceAndKeepsReceiverIdsSeparate() {
        val m = Peripheral(12, "Mouse", 0x1c4f, 0x0048, setOf(Role.MOUSE))
        val usb = DeviceInfo(1003, m.vid, m.pid, m.roles)
        val keyboard = Peripheral(22,"Keyboard",1,2,setOf(Role.KEYBOARD))
        val v60 = usb.copy(id=1005,vid=0x36ae,pid=0xfe9c)
        val all = inventory(listOf(usb, v60),listOf(m,keyboard))
        val one = mouseEntries(all).single()
        assertEquals(m, one.mouse)
        assertEquals(mouseEntries(inventory(emptyList(), listOf(m))).single().mouseKey, one.mouseKey)
        assertTrue(mouseEntries(inventory(emptyList(), listOf(keyboard))).isEmpty())
        val duplicates = mouseEntries(inventory(listOf(usb,usb.copy(id=1004)),listOf(m,m.copy(id=13))))
        assertEquals(4, duplicates.map { it.mouseKey }.distinct().size)
        assertEquals(listOf(12,13),duplicates.mapNotNull { it.mouse?.id })
        assertTrue(duplicates.filter { it.usb }.all { it.mouse==null })
    }

    @Test fun everyStampIsUniqueAndStaysOnTheBoard() {
        val seen = mutableSetOf<Set<Int>>()
        KeyShape.entries.forEach { shape ->
            for (offset in shape.offsets) {
                val selection = shape.selection(offset)
                assertTrue(selection.isNotEmpty())
                assertTrue(seen.add(selection))
                assertTrue(selection.all { it in keys })
                if (shape != KeyShape.FRAME) {
                    assertFalse(111 in selection)
                    assertEquals(shape.pattern.sumOf { row -> row.count { it=='#' } }, selection.size)
                }
            }
            assertTrue(runCatching { shape.selection(shape.offsets.last+1) }.isFailure)
        }
        assertEquals(36,seen.size)
    }

    @Test fun heartUsesPhysicalRowsAndCanBeEdited() {
        val heart = KeyShape.HEART.selection()
        assertEquals(listOf("5","6","8","9","R","T","Y","U","I","O","G","H","J","K","N"),
            rows.flatten().filter { it.index in heart }.map { it.label })
        val modified = heart - 26 + 21
        val base = Lighting(color=0x123456,paint=mapOf(111 to 0xabcd00))
        val result = base.paintSelection(modified.associateWith { 0xff0022 },false)
        assertEquals(16,result.mode)
        assertEquals(0xff0022,result.paint[21])
        assertEquals(0xabcd00,result.paint[111])
        assertEquals(0x123456,result.paint[26])
        assertEquals(result,decode(result.json()))
        assertEquals(1,base.mode)
    }

    @Test fun isolatedGradientBlacksOnlyUnselectedKeys() {
        val selected = KeyShape.OUTLINE.selection(-1)
        val colors = gradient(selected, 0xff0000, 0xff)
        val result = Lighting().paintSelection(colors,true)
        assertEquals(keys.toSet(),result.paint.keys)
        for(k in keys) assertEquals(colors[k] ?: 0,result.rgb(k))
        assertTrue(runCatching { result.paintSelection(mapOf(999 to 1),true) }.isFailure)
        assertTrue(runCatching { result.paintSelection(emptyMap(),true) }.isFailure)
    }
}
