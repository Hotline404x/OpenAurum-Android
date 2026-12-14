package io.github.hotline404x.openaurum

import kotlin.math.pow
import kotlin.math.round

data class Lighting(
    val mode: Int = 1,
    val color: Int = 0x39dfca,
    val level: Int = 10,
    val speed: Int = 1,
    val rainbow: Boolean = false,
    val paint: Map<Int, Int> = emptyMap(),
    val spinPreview: Boolean = false
) {
    init {
        require(mode in modes.indices && level in 0..10 && speed in 0..2)
        require(color in 0..0xffffff && paint.all { it.key in keys && it.value in 0..0xffffff })
    }
    val previewOnly get() = mode == 3 && spinPreview
    val multi get() = !previewOnly && (mode in 3..4 || rainbow && mode in 1..15)
    fun horizontalWave() = copy(mode = 5, rainbow = false, spinPreview = false)
    val factor: Double get() {
        if (level == 0) return 0.0
        val minimum = when (mode) {
            16 -> 5
            2, 5, 10, 15 -> 35
            1, 9, 13, 14 -> 12
            else -> 16
        }
        return round(minimum * (255.0 / minimum).pow((level - 1) / 9.0)) / 255
    }
    fun rgb(key: Int): Int {
        val source = paint[key] ?: color
        return listOf(16, 8, 0).sumOf { shift ->
            round((source shr shift and 255) * factor).toInt() shl shift
        }
    }
}

// Only the documented read, mode selection and single-key commands are exposed.
class LightingSession(private val exchange: (ByteArray, Int) -> ByteArray) {
    private fun send(vararg fields: Int): ByteArray {
        val bytes = ByteArray(64)
        fields.forEachIndexed { index, value -> bytes[index] = value.toByte() }
        return exchange(bytes, fields[1]).also {
            require(Protocol.matches(it, fields[1])) { "HID ACK" }
        }
    }

    fun apply(light: Lighting): ByteArray {
        require(!light.previewOnly) { "Single-color Spin is preview only" }
        val m = light.mode
        val stored = send(6, 22, 0, 0, 0, 1, 0, m)
        require(stored.size >= 16 && stored[7].toInt() == m)
        val fields = IntArray(9) { stored[it + 7].toInt() and 255 }
        require(fields[1] <= 4 && fields[2] <= 2 && fields[4] <= 1) { "HID settings" }
        if (m == 16) {
            val original = readTable()
            val changed = keys.filter { original[it] != light.rgb(it) }
            for (key in changed) {
                val addr = key * 3
                val rgb = light.rgb(key)
                val values = intArrayOf(addr and 255, addr shr 8, 0, 0, 0, rgb shr 16, rgb shr 8 and 255, rgb and 255)
                val reply = send(6, 20, 3, *values)
                require(reply.size >= 11 && values.indices.all { (reply[it + 3].toInt() and 255) == values[it] }) { "HID key ACK" }
            }
            if (changed.isNotEmpty()) {
                val result = readTable()
                check(keys.all { result[it] == light.rgb(it) }) { "RGB readback" }
            }
        } else if (m != 0) {
            fields[1] = if (light.multi) round(light.level * 0.4).toInt()
                else if (light.level == 0) 0 else maxOf(1, round(light.level * 0.4).toInt())
            fields[2] = light.speed
            fields[3] = 1
            fields[4] = if (light.multi) 0 else 1
            if (!light.multi) {
                val c = light.color
                val hsv = Protocol.rgbToHsv(c shr 16, c shr 8 and 255, c and 255)
                fields[5] = 0
                fields[6] = hsv[0]
                fields[7] = hsv[1]
                fields[8] = round(hsv[2] * light.factor).toInt()
            }
        }
        val command = ByteArray(64)
        (intArrayOf(6, 11, 11, 0, 0, 1, 0) + fields).forEachIndexed { i, v -> command[i] = v.toByte() }
        val reply = exchange(command, 11)
        check(Protocol.accepted(reply, command)) { "HID mode ACK" }
        return command
    }

    private fun readTable(): Map<Int, Int> {
        val table = ByteArray(392)
        for (address in 0..336 step 56) {
            val reply = send(6, 19, 58, address and 255, address shr 8)
            require(reply.size == 64 && (reply[3].toInt() and 255) == address and 255 &&
                reply[4].toInt() == address shr 8) { "HID table" }
            reply.copyInto(table, address, 8, 64)
        }
        return keys.associateWith { key ->
            (0..2).fold(0) { rgb, offset -> (rgb shl 8) or (table[3 * key + offset].toInt() and 255) }
        }
    }
}
