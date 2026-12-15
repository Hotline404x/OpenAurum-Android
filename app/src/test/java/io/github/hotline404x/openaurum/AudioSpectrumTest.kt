package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AudioSpectrumTest {
    private val rate = 48_000
    private val window = 2_048

    private fun tone(hz: Int) = ShortArray(window) {
        (14_000 * sin(2 * PI * hz * it / rate)).toInt().toShort()
    }

    @Test fun fftSeparatesTheThreeBands() {
        val bass = AudioSpectrum(window, rate).measure(tone(120))
        val mids = AudioSpectrum(window, rate).measure(tone(1000))
        val highs = AudioSpectrum(window, rate).measure(tone(6000))
        assertTrue(bass.bass > .3f && bass.mid < .02f && bass.treble < .02f)
        assertTrue(mids.mid > .3f && mids.bass < .02f && mids.treble < .02f)
        assertTrue(highs.treble > .3f && highs.bass < .02f && highs.mid < .02f)
    }

    @Test fun onsetTriggersAndEnvelopeDecaysInSilence() {
        val spectrum = AudioSpectrum(window, rate)
        val silence = ShortArray(window)
        assertEquals(AudioBands(), spectrum.measure(silence))
        assertEquals(1f, spectrum.measure(tone(120)).beat, .001f)
        var last = spectrum.measure(silence)
        repeat(20) { last = spectrum.measure(silence) }
        assertTrue(last.beat < .01f)
        assertEquals(0f, last.bass, .001f)
    }

    @Test fun everyEffectGoesDarkOnSilenceAndZeroIntensity() {
        val signal = AudioBands(.8f, .5f, .4f, 1f)
        for (effect in MusicEffect.entries) {
            val settings = MusicSettings(effect)
            assertEquals(0, musicColor(settings, AudioBands(), .5f))
            assertEquals(0, musicColor(settings.copy(intensity = 0f), signal, .5f))
            assertNotEquals(0, musicColor(settings, signal, .5f))
        }
        assertEquals(0, musicColor(MusicSettings(MusicEffect.SPECTRUM), AudioBands(bass = 1f), .9f))
    }
}
