package io.github.hotline404x.openaurum

import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbRequest
import java.nio.ByteBuffer
import java.util.concurrent.TimeoutException

/** One connection, one claimed configuration interface and one command in flight. */
internal class HidSession(
    private val connection: UsbDeviceConnection,
    private val input: UsbEndpoint,
    private val output: UsbEndpoint?,
    private val checkConnected: () -> Unit,
    private val log: (String) -> Unit
) {
    private val pending = mutableMapOf<UsbRequest, String>()
    private val incoming = ByteBuffer.allocateDirect(Protocol.REPORT_SIZE)
    private val outgoing = ByteBuffer.allocateDirect(Protocol.REPORT_SIZE)

    private fun queue(endpoint: UsbEndpoint, buffer: ByteBuffer): UsbRequest {
        checkConnected()
        val req = UsbRequest()
        val tag = "INT 0x%02X".format(endpoint.address)
        try {
            val initialized = req.initialize(connection, endpoint)
            log("$tag initialize=$initialized")
            check(initialized) { "$tag initialize=false" }
            val queued = req.queue(buffer)
            log("$tag queue=$queued expected=${buffer.limit()}")
            check(queued) { "$tag queue=false" }
            pending[req] = tag
            return req
        } catch (e: Exception) {
            req.close()
            throw e
        }
    }

    private fun cancelPending() {
        for ((request, tag) in pending) log("$tag cancel=${request.cancel()}")
        while (pending.isNotEmpty()) {
            val completed = connection.requestWait(500L) ?: error("cancel requestWait=null")
            val tag = pending.remove(completed) ?: error("cancel: unexpected request")
            log("$tag cancellation drained")
            completed.close()
        }
    }

    fun command(packet: ByteArray, expected: Int): ByteArray {
        require(packet.size == 64 && packet[0].toInt() == 6 && packet[1].toInt() == expected)
        require(expected in setOf(5, 10, 11, 19, 20, 22))
        val attempts = if (expected == 11 || expected == 20) 1 else 3
        repeat(attempts) { attempt ->
            checkConnected()
            log("TX plan #${attempt + 1} expected=64 ${packet.hex()}")
            try {
                // Linux hidraw already has a receive path ready before write().
                // Arm IN first. Android may complete IN before reporting OUT completion.
                incoming.clear()
                val rx = queue(input, incoming)
                checkConnected()
                val tx = if (output != null) {
                    outgoing.clear()
                    outgoing.put(packet)
                    outgoing.flip()
                    queue(output, outgoing)
                } else {
                    val count = connection.controlTransfer(OutputReport.REQUEST_TYPE,
                        OutputReport.SET_REPORT, OutputReport.VALUE, Protocol.INTERFACE_ID,
                        packet, packet.size, 500)
                    log("SET_REPORT 21 09 0200 index=2 expected=64 actual=$count")
                    check(count == packet.size) { "SET_REPORT $count/64" }
                    null
                }
                var receive = rx
                var reply: ByteArray? = null
                var reads = 0
                while (pending.isNotEmpty()) {
                    checkConnected()
                    val done = connection.requestWait(500L) ?: error("requestWait=null")
                    val tag = pending.remove(done) ?: error("requestWait: unexpected request")
                    done.close()
                    if (done === tx) {
                        val count = outgoing.position()
                        log("$tag requestWait=OUT expected=64 actual=$count")
                        check(count == packet.size) { "$tag OUT $count/64" }
                    } else {
                        check(done === receive)
                        val count = incoming.position()
                        val data = ByteArray(count)
                        incoming.flip()
                        incoming.get(data)
                        reads++
                        val matches = responseFor(packet, data)
                        // Never export unrelated HID traffic. Only protocol replies on interface 2.
                        val dump = if (Protocol.matches(data, expected)) data.hex() else "[unmatched]"
                        log("$tag requestWait=IN capacity=64 actual=$count match=$matches $dump")
                        if (matches) reply = data
                        else if (reads < 8 && count > 0) {
                            incoming.clear()
                            receive = queue(input, incoming)
                        }
                    }
                }
                checkConnected()
                if (reply != null) return reply
            } catch (e: TimeoutException) {
                log("TimeoutException 500 ms pending=${pending.values}")
            } finally {
                if (pending.isNotEmpty()) cancelPending()
            }
        }
        error("HID 06 %02X • timeout / invalid response".format(expected))
    }
}
