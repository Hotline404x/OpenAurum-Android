package io.github.hotline404x.openaurum

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AudioScenesTest {
    @Test fun allMotifsAreShortDistinctPcmWithNoClipping() {
        val hashes=mutableSetOf<Int>()
        for(style in Timbre.entries) for(cue in Cue.entries) {
            val bytes=soundWave(cue,style)
            assertTrue(hashes.add(bytes.contentHashCode()))
            assertEquals("RIFF",String(bytes,0,4))
            assertEquals("WAVE",String(bytes,8,4))
            val b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(24000,b.getInt(24))
            assertEquals(1,b.getShort(22).toInt())
            assertEquals(16,b.getShort(34).toInt())
            assertEquals(bytes.size-44,b.getInt(40))
            assertTrue(bytes.size in 1000..24044)
            val samples=(44 until bytes.size step 2).map { b.getShort(it).toInt() }
            assertTrue(samples.all { it in -20501..20501 })
            assertTrue(samples.max()>5000)
            assertEquals(0,samples.first())
            assertTrue(kotlin.math.abs(samples.last())<30)
        }
        assertEquals(27,hashes.size)
    }

    @Test fun silenceBeatsManualPreviewAndIntroHasItsOwnToggle() {
        val state=AudioOptions(startup=false)
        assertFalse(state.allowed(Cue.START,false,true))
        assertTrue(state.allowed(Cue.START,true,true))
        for(cue in Cue.entries) {
            assertFalse(state.allowed(cue,true,false))
            assertFalse(state.copy(enabled=false).allowed(cue,true,true))
            assertFalse(state.copy(volume=0).allowed(cue,true,true))
        }
        val gate=CueGate()
        assertTrue(gate.accept(Cue.CONNECT,0))
        assertFalse(gate.accept(Cue.CONNECT,190))
        assertTrue(gate.accept(Cue.DISCONNECT,200))
        assertTrue(gate.accept(Cue.CONNECT,210))
        assertTrue(gate.accept(Cue.CLICK,225))
        assertFalse(gate.accept(Cue.CLICK,241))
        assertTrue(gate.accept(Cue.ERROR,250))
    }

    @Test fun originalGradientsAndCopies() {
        val reference=listOf(140f to 9f,320f to 5f,180f to 3f)
        for((index,id) in perKeyScenes.withIndex()) {
            val (base,step)=reference[index]
            assertEquals(keys.associateWith { hue(base+(it%21)*step) },presets.getValue(id).paint)
        }
        assertEquals(Lighting(5,0x0088ff,9,0),presets["Ocean"])
        assertEquals("Aurora · cópia 2",sceneCopy("Aurora", listOf("Aurora · cópia"),true))
        assertEquals(presets.size,presets.values.toSet().size)
    }

    @Test fun allScenesUseNormalModeCommandsAndOnlyMappedKeys() {
        for((name,scene) in presets) {
            val memory=ByteArray(392)
            val tx=LightingSession { packet, op ->
                assertTrue(name,op in listOf(22,19,20,11))
                assertEquals(64,packet.size)
                val address=(packet[3].toInt() and 255)+(packet[4].toInt() shl 8)
                val response=packet.clone().apply { this[0]=0xaa.toByte() }
                if(op==19) memory.copyInto(response,8,address,address+56)
                if(op==20) {
                    assertEquals(16,scene.mode)
                    assertTrue(address%3==0 && address/3 in keys)
                    packet.copyInto(memory,address,8,11)
                }
                response
            }.apply(scene)
            assertEquals(name,scene.mode,tx[7].toInt())
            if(scene.mode in 1..15) assertEquals(name,scene.speed,tx[9].toInt())
            assertEquals(scene,decode(scene.json()))
        }
    }

    @Test fun preferencesFavoritesAndLegacyBackups() {
        val base=Backup(emptyMap(),Lighting(),0,false,"",Appearance(),emptyMap())
        val b=base.copy(audio=AudioOptions(false,15,false,Timbre.AERO),favorites=setOf("Oceano","Aurora"))
        assertEquals(b,Backup.read(b.encode()))
        val legacy=JSONObject(b.encode()).put("version",1)
        listOf("soundOn","soundLevel","soundIntro","soundStyle","favoriteScenes").forEach {legacy.remove(it)}
        assertEquals(base,Backup.read(legacy.toString()))
        for((k,v) in listOf("soundStyle" to "bad","soundLevel" to 101,"soundOn" to 1,
            "favoriteScenes" to org.json.JSONArray(listOf("unknown")))) {
            assertTrue(runCatching {Backup.read(JSONObject(b.encode()).put(k,v).toString())}.isFailure)
        }
    }
}
