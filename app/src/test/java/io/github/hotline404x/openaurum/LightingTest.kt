package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class LightingTest {
    @Test fun everyModeUsesDocumentedCommands() {
        assertEquals(63, keys.size)
        for (mode in 0..16) {
            val commands = mutableListOf<Int>()
            LightingSession { packet, command ->
                commands += command
                assertEquals(64, packet.size)
                packet.clone().apply { this[0] = 0xaa.toByte() }
            }.apply(Lighting(mode = mode, color = 0))
            assertEquals(22, commands.first())
            assertEquals(11, commands.last())
            assertTrue(commands.all { it in listOf(22, 19, 11) })
        }
    }

    @Test fun singleKeyDiffIsVerified() {
        val memory = ByteArray(392)
        var writes = 0
        LightingSession { packet, command ->
            val addr = (packet[3].toInt() and 255) + (packet[4].toInt() shl 8)
            val response = packet.clone()
            response[0] = 0xaa.toByte()
            when (command) {
                19 -> memory.copyInto(response, 8, addr, addr + 56)
                20 -> {
                    assertEquals(333, addr)
                    packet.copyInto(memory, addr, 8, 11)
                    writes++
                }
            }
            response
        }.apply(Lighting(mode = 16, color = 0, paint = mapOf(111 to 0x123456)))
        assertEquals(1, writes)
        assertArrayEquals(byteArrayOf(18, 52, 86), memory.copyOfRange(333, 336))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesWrongMode() {
        LightingSession { _, _ -> ByteArray(64).apply { this[0] = -86; this[1] = 22 } }.apply(Lighting())
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesUnmappedAddress() {
        Lighting(mode = 16, paint = mapOf(0 to 123))
    }
}
