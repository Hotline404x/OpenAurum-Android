package io.github.hotline404x.openaurum

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ExpansionTest {
    private val backup=Backup(presets,Lighting(3,spinPreview=true),73,true,"pt-BR",
        Appearance(3,0xff33ff,true,true,65,40),mapOf("dpiGoal_7247_72" to "1600"))

    @Test fun roundTripAllPresetsAndPreferences() {
        assertEquals(17,presets.size)
        assertEquals(backup, Backup.read(backup.encode()))
        assertEquals(backup.copy(profiles=emptyMap(),goals=emptyMap()),
            Backup.read(backup.copy(profiles=emptyMap(),goals=emptyMap()).encode()))
    }
    @Test fun rejectInvalidBackups() {
        fun bad(edit:JSONObject.()->Unit) {
            val text=JSONObject(backup.encode()).apply(edit).toString()
            assertTrue(runCatching {Backup.read(text)}.isFailure)
        }
        bad { put("demo",0) }
        bad { put("scale",131) }
        bad { put("theme",5) }
        bad { put("gradient","true") }
        bad { put("cmd",1) }
        bad { getJSONObject("draft").put("level",11) }
        bad { getJSONObject("goals").put("dpiGoal_99999_1","800") }
        bad { getJSONObject("profiles").getJSONObject("Gamer").getJSONObject("keys").put("1",0) }
        bad { getJSONObject("profiles").put(" ",getJSONObject("draft")) }
        for(text in listOf(backup.encode()+"{}", "[".repeat(50000), "a".repeat(backupLimit+1)))
            assertTrue(runCatching {Backup.read(text)}.isFailure)
    }
    @Test fun gradientUsesPhysicalPositionAndKnownKeys() {
        val g=gradient(setOf(21,22,23,5000),0xff0000,0xff)
        assertEquals(mapOf(21 to 0xff0000,22 to 0x800080,23 to 0xff),g)
        assertEquals(keys.toSet(),presets.getValue("Cyberpunk").paint.keys)
        assertEquals(4,presets.getValue("Gamer").paint.size)
        assertTrue(presets.values.none {it.previewOnly})
    }
    @Test fun simultaneousPressesIgnoreRepeats() {
        val h=HeldKeys()
        for(k in listOf(17,30,30,31)) h.update(k,0,0)
        h.update(31,0,1)
        h.update(30,1,0)
        assertEquals(3,h.presses)
        assertEquals(3,h.peak)
        assertEquals(2,h.down.size)
        h.clear()
        assertEquals(0,h.presses)
        assertTrue(h.down.isEmpty())
    }
    @Test fun journalShowsOnlyCompletedOutput() {
        val j=UsbJournal("start")
        j.add("TX plan #1 expected=64 06 05 00")
        j.add("EP requestWait=OUT expected=64 actual=63")
        assertNull(j.lastCommand)
        j.add("TX plan #1 expected=64 06 0B 0B")
        j.add("EP requestWait=OUT expected=64 actual=64")
        assertEquals("06 0B",j.lastCommand)
        j.add("TX plan #1 expected=64 06 0A 00")
        j.add("SET_REPORT 21 09 0200 index=2 expected=64 actual=64")
        assertEquals("06 0A",j.lastCommand)
        j.clear()
        assertNull(j.lastCommand)
    }
}
