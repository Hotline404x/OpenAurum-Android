package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class AudioFixTest {
    @Test fun silenceRequiresOptInAndDndStillWins() {
        val options=AudioOptions()
        assertEquals(AudioStatus.READY,audioPolicy(options,false,false,false,5))
        assertEquals(AudioStatus.SILENT,audioPolicy(options,true,false,false,5))
        assertEquals(AudioStatus.READY,audioPolicy(options,true,true,false,5))
        assertEquals(AudioStatus.DND,audioPolicy(options,true,true,true,5))
        assertEquals(AudioStatus.MEDIA,audioPolicy(options,true,true,false,0))
        assertEquals(AudioStatus.OFF,audioPolicy(options.copy(enabled=false),false,true,false,5))
        assertEquals(AudioStatus.QUIET,audioPolicy(options.copy(volume=0),false,true,false,5))
    }
    @Test fun gainIsAudibleAtDefaultBoundedAndMonotonic() {
        for(cue in Cue.entries) {
            assertEquals(0f,effectGain(0,cue))
            assertTrue(effectGain(35,cue)>.35f*cue.gain)
            assertTrue(effectGain(100,cue) in 0f..1f)
            for(n in 1..100) assertTrue(effectGain(n,cue)>effectGain(n-1,cue))
        }
    }
    @Test fun redThemeRoundTripsWithPreviousThemesAndRgb() {
        val original=presets.getValue("Aurora")
        for(i in 0..5) {
            val backup=Backup(mapOf("V60" to original),original,87,false,"pt-BR",Appearance(theme=i),emptyMap())
            assertEquals(backup,Backup.read(backup.encode()))
        }
        val red=Appearance(theme=5)
        assertFalse(red.lightBars)
        val c=red.colors()
        assertTrue(c.primary.red>c.primary.green*2f)
        assertTrue(c.primary.red>c.primary.blue*2f)
        assertTrue(c.background.red<.1f && c.background.blue<.1f)
    }
}
