package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class ProtocolTest {
    private fun saved() = ByteArray(64).apply {
        this[0] = 0xaa.toByte(); this[1] = 0x16; this[7] = 1
        this[8] = 4; this[9] = 2; this[10] = 3; this[11] = 1
    }

    @Test fun buildsVerifiedPackets() {
        assertEquals(64, Protocol.info().size)
        assertArrayEquals(byteArrayOf(6, 5), Protocol.info().copyOfRange(0, 2))
        assertArrayEquals(byteArrayOf(6, 0x16, 0, 0, 0, 1, 0, 1), Protocol.storedStatic().copyOfRange(0, 8))
        val cmd = Protocol.staticColor(saved(), 0, 255, 0)
        assertArrayEquals(byteArrayOf(6, 11, 11, 0, 0, 1, 0, 1, 4, 2, 1, 1, 0, 85, -1, -1), cmd.copyOfRange(0, 16))
    }

    @Test fun checksExactEcho() {
        val cmd = Protocol.staticColor(saved(), 255, 0, 0)
        val response = cmd.clone().apply { this[0] = 0xaa.toByte(); this[1] = 0x0b }
        assertTrue(Protocol.accepted(response, cmd))
        response[15] = 0
        assertFalse(Protocol.accepted(response, cmd))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnexpectedStoredSettings() {
        Protocol.staticColor(saved().apply { this[8] = 5 }, 255, 0, 0)
    }

    @Test fun hueAndValue() {
        assertArrayEquals(intArrayOf(0, 255, 255), Protocol.rgbToHsv(255, 0, 0))
        assertArrayEquals(intArrayOf(170, 255, 255), Protocol.rgbToHsv(0, 0, 255))
        assertArrayEquals(intArrayOf(0, 0, 0), Protocol.rgbToHsv(0, 0, 0))
    }
}
