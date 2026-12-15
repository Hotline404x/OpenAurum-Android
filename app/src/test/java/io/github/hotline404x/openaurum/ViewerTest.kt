package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class ViewerTest {
    @Test fun legendAndAdaptiveResolution() {
        assertEquals(2f,legendScale(Cap(30,"A")),.001f)
        assertTrue(legendScale(Cap(57,"Space",6.25f))<1f)
        val auto=Graphics(quality=2,adaptive=true)
        assertEquals(1680,bufferWidth(auto,2200,false))
        assertEquals(1080,bufferWidth(auto,2200,true))
        assertEquals(900,bufferWidth(auto,900,true))
        assertEquals(2200,bufferWidth(Graphics(quality=4),2200,true))
    }
    @Test fun everyLayoutHasSelectableKeysAndNoOverlap() {
        for(size in LayoutSize.entries) for(region in Standard.entries) {
            val p=layoutRows(size,region).positions()
            val scans=p.map { it.cap.scan }
            assertTrue(p.size<112)
            assertEquals(if(region==Standard.ANSI) 1 else 2, scans.count { it==28 })
            assertEquals(region==Standard.ABNT2,89 in scans)
            assertEquals(region!=Standard.ANSI,86 in scans)
            assertEquals(size in listOf(LayoutSize.FULL,LayoutSize.NINETY_SIX),82 in scans)
            assertEquals(size.ordinal>=2,88 in scans)
            assertEquals(scans.size,scans.distinct().size+if(region==Standard.ANSI)0 else 1)
            for(a in p) for(b in p) if(a!==b) {
                assertTrue("$size $region $a $b",a.y+a.cap.height<=b.y || b.y+b.cap.height<=a.y ||
                    a.x+a.cap.width<=b.x+.001f || b.x+b.cap.width<=a.x+.001f)
            }
        }
    }
    @Test fun positionsFollowV60LightingIndices() {
        assertEquals(rows.flatten().map { it.index },layoutRows(LayoutSize.COMPACT,Standard.ABNT2).positions().map { it.led })
        assertEquals(64,scanToLed[30])
        assertEquals(30,fallbackScan(29))
        assertEquals(44,fallbackScan(54))
        assertEquals(103,fallbackScan(19))
        assertEquals(88,fallbackScan(142))
        assertEquals(0,fallbackScan(0))
    }
    @Test fun simultaneousTravelReturnsIndependently() {
        var a=0f
        var b=0f
        repeat(10) { a=stepTravel(a,true,.016f);b=stepTravel(b,true,.016f) }
        assertTrue(a>.99f && b>.99f)
        repeat(20) { a=stepTravel(a,false,.016f);b=stepTravel(b,true,.016f) }
        assertTrue(a<.01f && b>.99f)
    }
    @Test fun meshUsesIndependentCapsAtAllDetailLevels() {
        for(size in listOf(LayoutSize.COMPACT,LayoutSize.FULL)) {
            val p=layoutRows(size,Standard.ABNT2).positions()
            var previous=0
            for(detail in 0..3) {
                val mesh=KeyMesh(p,detail)
                val start=System.nanoTime()
                val data=mesh.build()
                println("$size $detail triangles=${data.limit()/30} buildUs=${(System.nanoTime()-start)/1000}")
                assertTrue(data.limit()>previous)
                previous=data.limit()
                assertEquals(0,data.limit()%(3*STRIDE))
                val tops=mutableSetOf<Int>()
                for(i in 0 until data.limit() step STRIDE) {
                    if(data[i+9]==2f) tops.add(data[i+8].toInt())
                    for(j in 0 until STRIDE) assertTrue(data[i+j].isFinite())
                }
                assertEquals((1..p.size).toSet(),tops)
            }
        }
    }
}
