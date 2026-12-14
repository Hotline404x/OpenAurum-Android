package io.github.hotline404x.openaurum

import org.junit.Assert.*
import org.junit.Test

class V60LinkTest {
    @Test fun detectionDoesNotImplyPermissionOrCommunication() {
        fun state(grant: Boolean, pending: Boolean = false, denied: Boolean = false,
                  verified: Boolean = false, applied: Boolean = false, failure: Boolean = false) =
            linkState(false, grant, pending, denied, false, failure, verified, applied)
        assertEquals(LinkState.DETECTED, state(false))
        assertEquals(LinkState.REQUESTING, state(false, pending = true))
        assertEquals(LinkState.DENIED, state(false, denied = true))
        assertEquals(LinkState.AUTHORIZED, state(true))
        assertEquals(LinkState.VERIFIED, state(true, verified = true))
        assertEquals(LinkState.APPLIED, state(true, applied = true))
        assertEquals(LinkState.FAILED, state(true, applied = true, failure = true))
        assertEquals(LinkState.DETECTED, state(false, verified = true, applied = true))
        assertEquals(LinkState.DEMO, linkState(true, true, false, false, false, false, true, true))
    }

    @Test fun connectionProbeOnlyReadsInfoAndMode() {
        val seen = mutableListOf<Int>()
        fun reply(packet: ByteArray, expected: Int): ByteArray {
            assertEquals(64, packet.size)
            assertEquals(6, packet[0].toInt())
            assertEquals(expected, packet[1].toInt())
            assertTrue(packet.drop(2).all { it == 0.toByte() })
            seen += expected
            return ByteArray(64).apply {
                this[0] = 0xaa.toByte()
                this[1] = expected.toByte()
                this[7] = 16
                this[9] = 100
                this[10] = 1
            }
        }
        assertEquals(356, readFirmware(::reply))
        assertEquals(16, confirmedMode(::reply))
        assertEquals(listOf(5, 10), seen)
    }

    @Test fun modeCannotBeConfirmedByUnrelatedOrShortReply() {
        for (reply in listOf(byteArrayOf(-86,10), byteArrayOf(-86,11,0,0,0,0,0,1),
            byteArrayOf(-86,10,0,0,0,0,0,17))) {
            assertThrows(IllegalArgumentException::class.java) { confirmedMode { _, _ -> reply } }
        }
    }
}
