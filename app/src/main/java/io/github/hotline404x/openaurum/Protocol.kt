package io.github.hotline404x.openaurum

import kotlin.math.round

/**
 * Adapted from OpenAurum by its-danilo, GPL-3.0:
 * openaurum/protocol.py at 5d6a43f9840c139a7e28599c8043260920f754dd.
 */
object Protocol {
    const val VENDOR_ID = 0x36ae
    const val PRODUCT_ID = 0xfe9c
    const val REPORT_SIZE = 64
    const val INTERFACE_ID = 2

    fun info(): ByteArray = report(0x06, 0x05)
    fun currentMode(): ByteArray = report(0x06, 0x0a)
    fun storedStatic() = stored(1)
    fun stored(mode: Int): ByteArray {
        require(mode in modes.indices)
        return report(0x06, 0x16, 0, 0, 0, 1, 0, mode)
    }

    fun staticColor(settings: ByteArray, red: Int, green: Int, blue: Int): ByteArray {
        require(settings.size >= 16 && settings[0].toInt() and 0xff == 0xaa &&
            settings[1].toInt() and 0xff == 0x16 && settings[7].toInt() and 0xff == 1)
        val brightness = settings[8].toInt() and 0xff
        val speed = settings[9].toInt() and 0xff
        val mono = settings[11].toInt() and 0xff
        require(brightness <= 4 && speed <= 2 && mono <= 1)
        val hsv = rgbToHsv(red, green, blue)
        return report(0x06, 0x0b, 0x0b, 0, 0, 1, 0,
            1, brightness, speed, 1, 1, 0, hsv[0], hsv[1], hsv[2])
    }

    fun matches(reply: ByteArray, command: Int): Boolean =
        reply.size >= 2 && reply[0].toInt() and 0xff == 0xaa &&
            reply[1].toInt() and 0xff == command

    fun accepted(reply: ByteArray, command: ByteArray): Boolean =
        matches(reply, 0x0b) && reply.size >= 16 &&
            reply.copyOfRange(7, 16).contentEquals(command.copyOfRange(7, 16))

    private fun report(vararg values: Int): ByteArray =
        ByteArray(REPORT_SIZE) { if (it < values.size) values[it].toByte() else 0 }

    internal fun rgbToHsv(red: Int, green: Int, blue: Int): IntArray {
        require(red in 0..255 && green in 0..255 && blue in 0..255)
        val r = red / 255.0
        val g = green / 255.0
        val b = blue / 255.0
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        // Same arithmetic order as Python colorsys.rgb_to_hsv, including rounding ties.
        val h = if (delta == 0.0) 0.0 else {
            val rc = (max - r) / delta
            val gc = (max - g) / delta
            val bc = (max - b) / delta
            val sector = when (max) {
                r -> bc - gc
                g -> 2.0 + rc - bc
                else -> 4.0 + gc - rc
            }
            (sector / 6.0).let { if (it < 0) it + 1 else it }
        }
        val s = if (max == 0.0) 0.0 else delta / max
        return intArrayOf(round(h * 255).toInt() % 256, round(s * 255).toInt(), round(max * 255).toInt())
    }
}
