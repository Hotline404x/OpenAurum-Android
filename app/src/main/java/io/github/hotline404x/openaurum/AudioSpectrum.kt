package io.github.hotline404x.openaurum

import kotlin.math.*

internal data class AudioBands(val bass: Float = 0f, val mid: Float = 0f, val treble: Float = 0f, val beat: Float = 0f)

internal class AudioSpectrum(private val size: Int, private val rate: Int) {
    init { require(size >= 64 && size.countOneBits() == 1 && rate > 0) }

    private val real = DoubleArray(size)
    private val imag = DoubleArray(size)
    private val window = DoubleArray(size) { .5 - .5 * cos(2 * PI * it / (size - 1)) }
    private val cosTable = DoubleArray(size / 2) { cos(-2 * PI * it / size) }
    private val sinTable = DoubleArray(size / 2) { sin(-2 * PI * it / size) }
    private val bits = size.countTrailingZeroBits()
    private var baseline = 0f
    private var envelope = 0f
    private var cooldown = 0

    fun measure(pcm: ShortArray): AudioBands {
        require(pcm.size == size)
        for (i in 0 until size) {
            val slot = Integer.reverse(i) ushr (32 - bits)
            real[slot] = pcm[i] * window[i] / 32768.0
            imag[slot] = 0.0
        }
        var length = 2
        while (length <= size) {
            val half = length / 2
            val stride = size / length
            for (base in 0 until size step length) for (i in 0 until half) {
                val a = base + i
                val b = a + half
                val c = cosTable[i * stride]
                val s = sinTable[i * stride]
                val re = real[b] * c - imag[b] * s
                val im = real[b] * s + imag[b] * c
                real[b] = real[a] - re
                imag[b] = imag[a] - im
                real[a] += re
                imag[a] += im
            }
            length *= 2
        }
        var low = 0.0
        var middle = 0.0
        var high = 0.0
        for (i in 1 until size / 2) {
            val frequency = i * rate.toDouble() / size
            val power = real[i] * real[i] + imag[i] * imag[i]
            when {
                frequency < 40 -> Unit
                frequency < 250 -> low += power
                frequency < 2000 -> middle += power
                frequency <= 12000 -> high += power
            }
        }
        fun band(power: Double) = (4 * sqrt(power) / size).toFloat().coerceIn(0f, 1f)
        val bass = band(low)
        if (cooldown > 0) cooldown -= size
        if (cooldown <= 0 && bass > .035f && bass > baseline * 1.38f + .012f) {
            envelope = 1f
            cooldown = rate / 5
        } else envelope *= exp(-size.toFloat() / rate * 9f)
        baseline += (bass - baseline) * .13f
        return AudioBands(bass, band(middle), band(high), envelope)
    }
}

internal enum class MusicEffect(val title: String) {
    BASS("Bass Pulse"), SPECTRUM("Spectrum"), BEAT("Beat Sync"), AURORA("Aurora Music"), OCEAN("Ocean Music")
}

internal data class MusicSettings(
    val effect: MusicEffect = MusicEffect.BASS,
    val sensitivity: Float = 1.6f,
    val intensity: Float = .75f,
    val color: Int = 0x39dfca
)

internal fun musicColor(settings: MusicSettings, bands: AudioBands, position: Float): Int {
    val positionInBoard = position.coerceIn(0f, 1f)
    val (rgb, raw) = when (settings.effect) {
        MusicEffect.BASS -> settings.color to bands.bass
        MusicEffect.SPECTRUM -> when {
            positionInBoard < 1f / 3f -> 0xff477b to bands.bass
            positionInBoard < 2f / 3f -> settings.color to bands.mid
            else -> 0x8173ff to bands.treble
        }
        MusicEffect.BEAT -> settings.color to (bands.beat * bands.bass * 2f)
        MusicEffect.AURORA -> (if (positionInBoard < .48f) 0x44efb5 else 0x965cff) to
            (bands.bass * (1f - positionInBoard) + bands.treble * positionInBoard + bands.mid * .4f)
        MusicEffect.OCEAN -> (if (positionInBoard < .55f) 0x255fff else 0x24dfdc) to
            (bands.bass * .75f + bands.mid * positionInBoard)
    }
    val amount = (raw * settings.sensitivity).coerceIn(0f, 1f) * settings.intensity
    fun channel(shift: Int) = (((rgb shr shift and 255) * amount).roundToInt().coerceIn(0, 255)) shl shift
    return channel(16) or channel(8) or channel(0)
}
