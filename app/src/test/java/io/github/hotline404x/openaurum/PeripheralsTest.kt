package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class PeripheralsTest {
    @Test fun identifyKeyboardOnlyByKnownInputIds() {
        val semico = Peripheral(13, "SEMICO", 0x1a2c, 0x6004, setOf(Role.KEYBOARD))
        assertEquals(LayoutSize.FULL, semico.layoutSize())
        assertEquals(LayoutSize.COMPACT, semico.copy(vid = 0x36ae, pid = 0xfe9c).layoutSize())
        assertNull(semico.copy(roles = setOf(Role.MOUSE)).layoutSize())
        assertNull(semico.copy(pid = 0x6005).layoutSize())
    }

    @Test fun compactKeysAndPulses() {
        assertEquals(63, compactRows.flatten().map { it.scan }.distinct().size)
        assertEquals("A", compactRows.flatten().single { it.scan == 30 }.label)
        assertEquals(2, compactRows.flatten().count { it.scan == 28 })
        val pulses = mutableListOf<Int>()
        val held = HeldKeys { pulses.add(it) }
        held.update(30, 0, 0)
        held.update(30, 0, 1)
        held.update(30, 1, 0)
        assertEquals(listOf(30), pulses)
        assertTrue(held.down.isEmpty())
    }

    @Test fun onlyCurrentPressesRemainUntilReleaseOrFocusLoss() {
        val held = HeldKeys()
        held.update(30, 0, 0)
        held.update(42, 0, 0)
        held.update(30, 1, 0)
        assertEquals(setOf(42), held.down)
        held.clear()
        held.update(42, 0, 1)
        assertFalse(held.update(999, 0, 0))
        assertTrue(held.down.isEmpty())
    }

    @Test fun scaleUsesAvailableSpaceAndRespectsBounds() {
        assertEquals(70, scalePercent(12, 360, 640))
        assertEquals(130, scalePercent(160, 640, 360))
        assertEquals(90, scalePercent(0, 800, 360))
        assertEquals(100, scalePercent(0, 380, 800))
        assertEquals(120, scalePercent(120, 800, 320))
    }

    @Test fun classifyInterfacesWithoutGuessingNonBootHid() {
        assertEquals(Role.HID, interfaceRole(3, 0, 1))
        assertEquals(Role.HUB, interfaceRole(9, 0, 0))
        assertEquals(Role.OTHER, interfaceRole(8, 1, 1))
        val roles = setOf(interfaceRole(3,1,1), interfaceRole(3,1,2), interfaceRole(3,0,0))
        assertEquals("Teclado + Mouse", roles.label(true))
    }

    @Test fun mixedListsOnlyAllowOneExactTarget() {
        val v60 = 0x36ae to 0xfe9c
        for (size in listOf(4, 7)) {
            val others = List(size - 1) { 0x36ae to it }
            fun target(list: List<Pair<Int,Int>>) = list.singleOrNull { matchesV60(it.first, it.second) }
            assertNull(target(others + (0 to 0xfe9c)))
            assertEquals(v60, target(others + v60))
            assertNull(target(others + v60 + v60))
        }
    }

    @Test fun fullBoardIncludesFunctionKeysArrowsAndNumpad() {
        val scans = fullRows.flatten().map { it.scan }.toSet() - 0
        assertTrue(scans.containsAll((59..68) + listOf(87,88,103,105,106,108,96,98,121) + (71..83)))
        assertEquals(107, scans.size)
        fullRows.forEach { assertTrue(it.sumOf { k -> k.width.toDouble() } <= 22.701) }
    }
}
