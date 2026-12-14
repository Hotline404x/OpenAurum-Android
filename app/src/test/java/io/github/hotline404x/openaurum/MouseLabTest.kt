package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class MouseLabTest {
    private val mouse = Peripheral(12,"SIGMACHIP USB Mouse",0x1c4f,0x0048,setOf(Role.MOUSE))
    private val receiver = DeviceInfo(1002,mouse.vid,mouse.pid,mouse.roles,"SiGma",null)
    @Test fun receiverIdentityAndAmbiguity() {
        val one = inventory(listOf(receiver),listOf(mouse)).single()
        assertEquals(mouse,one.mouse)
        assertFalse(one.driver.sensorDpi)
        assertFalse(one.driver.lighting)
        assertEquals("SiGma",one.manufacturer)
        assertNull(one.product)
        val multiple=inventory(listOf(receiver, receiver.copy(id=1003)),listOf(mouse,mouse.copy(id=14)))
        assertEquals(4,multiple.size)
        assertTrue(multiple.none { it.usb && it.mouse!=null })
        assertTrue(multiple.none { it.driver.lighting })
        assertTrue(receiver.copy(vid=0x36AE,pid=0xfe9c).driver.lighting)
        assertFalse(receiver.copy(vid=0x36AE,pid=0xfe9c,usb=false).driver.lighting)
    }
    @Test fun sameButtonIsNotCountedTwiceAndExtraButtonsWork() {
        val s = MouseStats(12)
        s.frame(13,1,2)
        s.frame(12,10,1)
        s.frame(12,11,1)
        s.frame(12,15,0)
        s.frame(12,35,1)
        s.frame(12,50,33)
        assertEquals(3,s.clicks)
        assertEquals(1,s.quickPairs)
        assertEquals(1,s.counts[5])
        assertEquals(3,s.cps(80))
        assertEquals(0,s.cps(1050))
        s.button(1100,8,true)
        s.frame(12,1100,41)
        assertEquals(1,s.counts[3])
        s.frame(12,1120,0,2f,1f)
        assertEquals(2f,s.up,0f)
        assertTrue(s.intensity(1200,3,true) in .1f.. .9f)
        assertEquals(0f,s.intensity(1500,3,true),0f)
    }
    @Test fun ratesExpireAndMotionIsIsolated() {
        val s=MouseStats(12)
        s.move(13,1010,20f,20f)
        for(t in listOf(1010L,1020L,1140L)) {
            s.move(12,t,0f,2f)
            s.frame(12,t,0)
        }
        assertEquals(3,s.rate(1190))
        assertEquals(0,s.rate(2200))
        assertEquals(3,s.moves(1190))
        assertEquals(1,s.gaps)
        assertEquals(6f,s.y,0f)
        repeat(600) { s.move(12,1200L+it,1f,0f) }
        assertEquals(600f,s.trailX(s.points-1),0f)
    }
    @Test fun calibrationAndUncertainty() {
        assertEquals(12.5,centimeters("12,5"))
        assertNull(centimeters("NaN"))
        val d=DpiMeasurement(12,12.5)
        d.add(12,0f,3937f)
        assertEquals(800,d.estimate())
        d.add(12,0f,-3000f)
        assertNull(d.estimate())
        val r=summarize(listOf(780.0,820.0),10.0)!!
        assertEquals(800,r.dpi)
        assertEquals(29,r.margin)
        assertNull(summarize(emptyList(),10.0))
    }
}
