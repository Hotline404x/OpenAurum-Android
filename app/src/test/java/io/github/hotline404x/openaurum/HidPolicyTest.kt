package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class HidPolicyTest {
    private val input = EndpointSpec(0x83, 3, 64)
    private val output = EndpointSpec(0x03, 3, 64)

    @Test fun routeUsesOnlyUnambiguousInterruptEndpoints() {
        assertEquals(HidRoute(131, 3), hidRoute(listOf(output, input)))
        assertEquals(HidRoute(131, null), hidRoute(listOf(input)))
        assertNull(hidRoute(listOf(output)))
        assertNull(hidRoute(listOf(input, input)))
        assertNull(hidRoute(listOf(input, output.copy(size = 8))))
        assertNull(hidRoute(listOf(input, output.copy(type = 2))))
        assertNull(hidRoute(listOf(input, output, output)))
    }

    @Test fun unrelatedAddressAndTruncatedRepliesAreRejected() {
        val cmd = byteArrayOf(6, 20, 3, 77, 1)
        assertTrue(responseFor(cmd, byteArrayOf(-86, 20, 1, 77, 1)))
        assertFalse(responseFor(cmd, byteArrayOf(-86, 20, 1, 77, 0)))
        assertFalse(responseFor(cmd, byteArrayOf(-86, 19, 1, 77, 1)))
        assertFalse(responseFor(Protocol.stored(1), byteArrayOf(-86, 22)))
        assertFalse(responseFor(Protocol.currentMode(), ByteArray(7)))
    }

    @Test fun readbackChecksColorAndModeIgnoringNormalizedXx() {
        val sent = ByteArray(64).apply {
            this[0] = 6; this[1] = 11; this[7] = 1; this[11] = 1; this[14] = -1; this[15] = -1
        }
        val stored = sent.clone().apply { this[0] = -86; this[1] = 22; this[12] = -1 }
        assertTrue(verifySettings(sent, stored))
        stored[13] = 85
        assertFalse(verifySettings(sent, stored))
        stored[13] = 0; stored[7] = 2
        assertFalse(verifySettings(sent, stored))
    }

    @Test fun compareAgainstLinuxHidrawWrites() {
        val fixtures = javaClass.getResourceAsStream("/hid-vectors.txt")!!.bufferedReader().use { it.readLines() }
        assertEquals(23, fixtures.size)
        fun raw(frame: ByteArray) = frame.hex().replace(" ", "").lowercase()
        assertEquals("read ${raw(Protocol.info())} ${raw(Protocol.currentMode())}", fixtures.first())
        for (line in fixtures.drop(1).dropLast(1)) {
            val (mode, color, read, write) = line.split(" ")
            val memory = ByteArray(392)
            val sent = mutableListOf<ByteArray>()
            val light = Lighting(mode = mode.toInt(), color = if (mode == "16") 0 else color.toInt(16),
                paint = if (mode == "16") mapOf(111 to 0x123456) else emptyMap())
            LightingSession { data, op ->
                sent += data.clone()
                data.clone().apply {
                    this[0] = -86
                    val address = (data[3].toInt() and 255) + (data[4].toInt() shl 8)
                    when (op) {
                        22 -> byteArrayOf(4,2,3,1,-1,85,-1,-1).copyInto(this,8)
                        19 -> memory.copyInto(this,8,address,address+56)
                        20 -> data.copyInto(memory,address,8,11)
                    }
                }
            }.apply(light)
            assertEquals(read, raw(sent.first()))
            assertEquals(write, raw(sent.last()))
            if (mode == "16") {
                assertEquals(fixtures.last(), "space " + raw(sent.single { it[1].toInt() == 20 }))
            }
        }
    }
}
