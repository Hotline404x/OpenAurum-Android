package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class BatteryTest {
    @Test fun reportedRangeIncludesEmptyAndFull() {
        assertEquals(0,charge(true,0f,3)?.percent)
        assertEquals(100,charge(true,1f,5)?.percent)
        assertEquals(Charge(76,2),charge(true,.759f,2))
    }
    @Test fun missingDoesNotBecomeZero() {
        assertNull(charge(false,1f,5))
        for (n in listOf(Float.NaN,Float.POSITIVE_INFINITY,-1f,1.1f))
            assertEquals(Charge(null,2),charge(true,n,2))
    }
    @Test fun onlySelectedInputMatches() {
        val d = Peripheral(12,"Mouse",10,20,setOf(Role.MOUSE))
        assertTrue(d.sameInput(12,10,20,"Mouse"))
        assertFalse(d.sameInput(13,10,20,"Mouse"))
        assertFalse(d.sameInput(12,11,20,"Mouse"))
        assertFalse(d.sameInput(12,10,21,"Mouse"))
        assertFalse(d.sameInput(12,10,20,"Keyboard"))
    }
}
