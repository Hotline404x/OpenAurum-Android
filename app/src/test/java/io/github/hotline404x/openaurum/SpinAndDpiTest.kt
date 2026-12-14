package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class SpinAndDpiTest {
    @Test fun onlyCompareRepeatedEstimates() {
        val low=Estimate(401,7,4)
        val high=Estimate(3176,40,3)
        val tests=listOf(low,high,Estimate(3200,32,1))
        assertEquals(StageComparison(0,false,true),compareStages(tests,400))
        assertEquals(StageComparison(1,false,true),compareStages(tests,3200))
        assertEquals(StageComparison(0,false,false),compareStages(tests,800))
        assertNull(compareStages(tests.takeLast(1),3200))
        assertTrue(compareStages(tests+Estimate(3210,40,3),3200)!!.ambiguous)
    }

    @Test fun frameIncludesOnlyRequestedColorAndKnownKeys() {
        val spin=Lighting(3,0xff0000,level=8,speed=2,rainbow=true,spinPreview=true)
        val frame=spin.stillSpin(0f)
        assertEquals(16,frame.mode)
        assertFalse(frame.previewOnly)
        assertFalse(frame.multi)
        assertEquals(8,frame.level)
        assertEquals(keys.toSet(),frame.paint.keys)
        assertTrue(frame.paint.values.all { (it and 0xffff)==0 })
        assertTrue(frame.paint.values.toSet().size>5)
        assertEquals(frame,spin.stillSpin(1f))
        assertNotEquals(frame,spin.stillSpin(.5f))
        assertEquals(frame,decode(frame.json()))
        assertTrue(spin.previewOnly)
    }

    @Test fun onlyAValidPreviewCanBeFrozen() {
        val spin = Lighting(3,spinPreview=true)
        for(p in listOf(-1f, 1.1f, Float.NaN))
            assertThrows(IllegalArgumentException::class.java) { spin.stillSpin(p) }
        assertThrows(IllegalArgumentException::class.java) { Lighting(3).stillSpin(0f) }
        assertThrows(IllegalArgumentException::class.java) { Lighting(1).stillSpin(0f) }
        assertTrue(keys.all { spin.copy(level=0).stillSpin(.5f).rgb(it)==0 })
    }
}
