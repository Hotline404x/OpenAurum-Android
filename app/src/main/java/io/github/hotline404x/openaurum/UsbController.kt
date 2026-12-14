package io.github.hotline404x.openaurum

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbManager
import android.hardware.usb.UsbRequest
import java.nio.ByteBuffer
import java.util.concurrent.TimeoutException
import android.os.Build
import android.os.Parcelable
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class UsbController(private val context: Context, private val changed: () -> Unit) {
    private val usb = context.getSystemService(UsbManager::class.java)
    private val worker = Executors.newSingleThreadExecutor()
    private val lock = Any()
    private val entries = ArrayDeque<String>()
    private val actionPermission = "${context.packageName}.USB_PERMISSION"
    private var pendingDevice: String? = null
    private var requestId = 0
    val requesting: Boolean get() = pendingDevice != null
    @Volatile var firmware: Int? = null
        private set
    @Volatile var activeMode: Int? = null
        private set
    @Volatile private var generation = 0
    @Volatile var busy = false
        private set
    @Volatile var demo = false
        private set
    @Volatile var denied = false
        private set
    @Volatile var failure: String? = null
        private set
    @Volatile var applied: Lighting? = null
        private set

    fun demo(enabled: Boolean) {
        if (busy) return
        if (enabled) pendingDevice = null
        demo = enabled
        changed()
    }

    fun clear() {
        synchronized(lock) { entries.clear() }
        changed()
    }

    fun resumePermission() {
        val pending = pendingDevice ?: return
        val current = aurum ?: return
        if (current.deviceName == pending && usb.hasPermission(current)) finishPermission()
    }

    private fun finishPermission() {
        val pending = pendingDevice ?: return
        pendingDevice = null
        val current = aurum
        if (current == null || current.deviceName != pending || demo) {
            record(context.getString(R.string.disconnected_log))
            return
        }
        // Android's actual grant for the currently connected V60 is authoritative.
        denied = !usb.hasPermission(current)
        record(context.getString(if (denied) R.string.permission_denied else R.string.permission_granted))
        if (!denied) readInfo()
    }

    fun refresh() {
        resumePermission()
        record("Android API " + Build.VERSION.SDK_INT + " • USB: " + devices.size)
        changed()
    }

    fun report() = buildString {
        appendLine("OpenAurum ${BuildConfig.VERSION_NAME} | API " + Build.VERSION.SDK_INT)
        appendLine("USB Host: " + context.packageManager.hasSystemFeature("android.hardware.usb.host"))
        appendLine("Demo: $demo | 36AE:FE9C | devices: " + devices.size)
        devices.forEach {
            appendLine(describe(it))
            appendLine("Permission: " + usb.hasPermission(it))
        }
        append(log)
    }

    val log: String get() = synchronized(lock) { entries.joinToString("\n") }
    val devices: List<UsbDevice> get() = usb.deviceList.values.sortedBy { it.deviceName }
    val aurum: UsbDevice? get() = devices.singleOrNull { it.isV60() }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val settle = Runnable { changed() }
    private fun topologyChanged(device: UsbDevice?) {
        if (device == null || device.isV60()) {
            generation++
            denied = false
            failure = null
            applied = null
            firmware = null
            activeMode = null
            pendingDevice = null
        }
        handler.removeCallbacks(settle)
        handler.postDelayed(settle, 850)
        changed()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = intent.device()
            when (intent.action) {
                actionPermission -> {
                    if (intent.getIntExtra("requestId", -1) == requestId) finishPermission()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    topologyChanged(device)
                    record(context.getString(R.string.connected_log))
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    topologyChanged(device)
                    record(context.getString(R.string.disconnected_log))
                    changed()
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(actionPermission)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        record(context.getString(R.string.started))
    }

    fun hasPermission(device: UsbDevice) = usb.hasPermission(device)

    fun requestPermission() {
        if (demo || busy) return
        val device = aurum ?: return record(context.getString(R.string.no_keyboard))
        if (usb.hasPermission(device)) {
            pendingDevice = null
            return readInfo()
        }
        failure = null
        denied = false
        pendingDevice = device.deviceName
        requestId++
        val intent = Intent(actionPermission).setPackage(context.packageName).putExtra("requestId", requestId)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        try {
            usb.requestPermission(device, PendingIntent.getBroadcast(context, requestId, intent, flags))
        } catch (e: Exception) {
            pendingDevice = null
            failure = e.javaClass.simpleName
            return record(context.getString(R.string.error_log, failure))
        }
        record(context.getString(R.string.permission_requested))
    }

    fun describe(device: UsbDevice): String = buildString {
        val pt = context.resources.configuration.locales[0].language == "pt"
        appendLine(if (device.isV60()) "Aurum V60" else device.roles().label(pt))
        appendLine("VID %04X / PID %04X".format(device.vendorId, device.productId))
        appendLine("${context.getString(R.string.device_id)}: ${device.deviceId}")
        run {
            appendLine("${context.getString(R.string.manufacturer)}: ${runCatching { device.manufacturerName }.getOrNull() ?: "—"}")
            appendLine("${context.getString(R.string.product)}: ${runCatching { device.productName }.getOrNull() ?: "—"}")
        }
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            appendLine("\nInterface ${iface.id} · class ${iface.interfaceClass} · subclass ${iface.interfaceSubclass} · protocol ${iface.interfaceProtocol}")
            for (j in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(j)
                val direction = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                appendLine("  Endpoint 0x%02X · %s · type %d · max %d · interval %d".format(ep.address, direction, ep.type, ep.maxPacketSize, ep.interval))
            }
        }
    }

    fun readInfo() = execute { session ->
        val version = readFirmware(session::command)
        val mode = confirmedMode(session::command)
        session.checkConnected()
        firmware = version
        activeMode = mode
        if (applied?.mode != mode) applied = null
        record(context.getString(R.string.firmware_log, version) + " • " + modes[mode])
    }

    fun apply(light: Lighting) = execute { session ->
        applied = null
        activeMode = null
        LightingSession(session::command).apply(light)
        record("ACK • " + modes[light.mode])
        val mode = confirmedMode(session::command)
        session.checkConnected()
        activeMode = mode
        check(mode == light.mode) { context.getString(R.string.mode_mismatch, modes[mode]) }
        applied = light
        record("ACK + 06 0A • " + modes[mode])
    }

    private fun execute(operation: (Session) -> Unit) {
        val device = aurum ?: return record(context.getString(R.string.no_keyboard))
        if (!usb.hasPermission(device)) return record(context.getString(R.string.need_permission))
        if (demo || busy) return
        pendingDevice = null
        denied = false
        busy = true
        failure = null
        changed()
        val expectedGeneration = generation
        worker.execute {
            try {
                check(expectedGeneration == generation && aurum?.deviceName == device.deviceName) {
                    context.getString(R.string.disconnected_log)
                }
                val iface = (0 until device.interfaceCount).map(device::getInterface)
                    .singleOrNull { it.id == Protocol.INTERFACE_ID &&
                        it.interfaceClass == UsbConstants.USB_CLASS_HID && it.alternateSetting == 0 && it.interfaceProtocol == 0 && it.interfaceSubclass == 0 }
                    ?: error(context.getString(R.string.interface_missing))
                val endpoints = (0 until iface.endpointCount).map(iface::getEndpoint)
                    .filter { it.type == UsbConstants.USB_ENDPOINT_XFER_INT && it.maxPacketSize == Protocol.REPORT_SIZE }
                val input = endpoints.singleOrNull { it.direction == UsbConstants.USB_DIR_IN }
                    ?: error(context.getString(R.string.endpoint_missing))
                val output = endpoints.singleOrNull { it.direction == UsbConstants.USB_DIR_OUT }
                    ?: error(context.getString(R.string.endpoint_missing))
                record("HID #${iface.id} • INT OUT 0x%02X / IN 0x%02X".format(output.address, input.address))
                val connection = usb.openDevice(device) ?: error(context.getString(R.string.open_failed))
                try {
                    check(connection.claimInterface(iface, false)) { context.getString(R.string.claim_failed) }
                    try {
                        record("HID #${iface.id} • claim OK")
                        operation(Session(connection, input, output, expectedGeneration))
                    } finally {
                        connection.releaseInterface(iface)
                    }
                } finally {
                    connection.close()
                }
            } catch (e: Exception) {
                val message = e.message ?: e.javaClass.simpleName
                if (generation == expectedGeneration) failure = message
                record(context.getString(R.string.error_log, message))
            } finally {
                busy = false
                changed()
            }
        }
    }

    private inner class Session(
        val connection: UsbDeviceConnection,
        val input: UsbEndpoint,
        val output: UsbEndpoint,
        val expectedGeneration: Int,
    ) {
        fun checkConnected() {
            check(generation == expectedGeneration && !demo) { context.getString(R.string.disconnected_log) }
        }

        // Android USB Host uses asynchronous UsbRequest for interrupt endpoints.
        // One request at a time on this private connection. Never claim boot HID.
        private fun transfer(endpoint: UsbEndpoint, buffer: ByteBuffer): Int {
            checkConnected()
            val request = UsbRequest()
            val tag = "INT 0x%02X".format(endpoint.address)
            try {
                check(request.initialize(connection, endpoint)) { "$tag initialize" }
                check(request.queue(buffer)) { "$tag queue" }
                try {
                    check(connection.requestWait(500L) === request) { "$tag requestWait" }
                } catch (e: TimeoutException) {
                    request.cancel()
                    // Drain cancellation before reusing the connection. Never resend a write.
                    val drained = try { connection.requestWait(500L) === request }
                        catch (_: TimeoutException) { false }
                    if (drained && endpoint.direction == UsbConstants.USB_DIR_IN) return -1
                    error("$tag • " + context.getString(R.string.timeout))
                }
                checkConnected()
                return buffer.position()
            } finally {
                request.close()
            }
        }

        fun command(packet: ByteArray, expected: Int): ByteArray {
            require(packet.size == Protocol.REPORT_SIZE)
            val attempts = if (expected == 0x0b || expected == 0x14) 1 else 3
            val outBuffer = ByteBuffer.allocateDirect(Protocol.REPORT_SIZE)
            val inBuffer = ByteBuffer.allocateDirect(Protocol.REPORT_SIZE)
            repeat(attempts) { attempt ->
                checkConnected()
                outBuffer.clear()
                outBuffer.put(packet)
                outBuffer.flip()
                val sent = transfer(output, outBuffer)
                check(sent == packet.size) { context.getString(R.string.write_failed, sent) }
                record("OUT [${attempt + 1}] ${packet.hex()}")
                for (read in 1..8) {
                    inBuffer.clear()
                    val count = transfer(input, inBuffer)
                    if (count <= 0) {
                        record("INT IN • 06 %02X • %d bytes".format(expected, count))
                        break
                    }
                    inBuffer.flip()
                    val reply = ByteArray(count)
                    inBuffer.get(reply)
                    if (Protocol.matches(reply, expected)) {
                        record("IN  ${reply.hex()}")
                        return reply
                    }
                    record("INT IN • $count bytes • unexpected response")
                }
            }
            error(context.getString(R.string.timeout) + " • 06 %02X".format(expected))
        }
    }

    private fun ByteArray.hex() = joinToString(" ") { "%02X".format(it.toInt() and 255) }

    private fun record(message: String) {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        synchronized(lock) {
            entries.addLast("$time $message")
            while (entries.size > 300) entries.removeFirst()
        }
        changed()
    }

    fun close() {
        generation++
        handler.removeCallbacks(settle)
        context.unregisterReceiver(receiver)
        worker.shutdownNow()
    }

    @Suppress("DEPRECATION")
    private fun Intent.device(): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        else getParcelableExtra<Parcelable>(UsbManager.EXTRA_DEVICE) as? UsbDevice
}
