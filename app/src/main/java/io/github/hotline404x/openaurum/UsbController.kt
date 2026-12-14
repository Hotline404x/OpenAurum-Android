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
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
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
        demo = enabled
        changed()
    }

    fun clear() {
        synchronized(lock) { entries.clear() }
        changed()
    }

    fun refresh() {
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
                    if (device == null || device.deviceName != pendingDevice) return
                    pendingDevice = null
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) &&
                        usb.hasPermission(device)
                    denied = !granted
                    record(if (granted) context.getString(R.string.permission_granted) else context.getString(R.string.permission_denied))
                    changed()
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
        if (usb.hasPermission(device)) return record(context.getString(R.string.permission_granted))
        pendingDevice = device.deviceName
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val intent = Intent(actionPermission).setPackage(context.packageName)
        try {
            usb.requestPermission(device, PendingIntent.getBroadcast(context, 0, intent, flags))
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
        val reply = session.command(Protocol.info(), 0x05)
        require(reply.size >= 19) { context.getString(R.string.short_response) }
        val firmware = (reply[9].toInt() and 255) or ((reply[10].toInt() and 255) shl 8)
        record(context.getString(R.string.firmware_log, firmware))
    }

    fun apply(light: Lighting) = execute { session ->
        applied = null
        LightingSession(session::command).apply(light)
        applied = light
        record("ACK • " + modes[light.mode])
    }

    private fun execute(operation: (Session) -> Unit) {
        val device = aurum ?: return record(context.getString(R.string.no_keyboard))
        if (!usb.hasPermission(device)) return record(context.getString(R.string.need_permission))
        if (demo || busy) return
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
                val connection = usb.openDevice(device) ?: error(context.getString(R.string.open_failed))
                try {
                    check(connection.claimInterface(iface, false)) { context.getString(R.string.claim_failed) }
                    try {
                        operation(Session(connection, iface, input, output, expectedGeneration))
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
        val iface: UsbInterface,
        val input: UsbEndpoint,
        val output: UsbEndpoint,
        val expectedGeneration: Int,
    ) {
        fun command(packet: ByteArray, expected: Int): ByteArray {
            // USB endpoint data has 64 bytes; the hidraw-only report-ID prefix is not transmitted.
            repeat(if (expected == 11 || expected == 20) 1 else 3) { attempt ->
                check(generation == expectedGeneration) { context.getString(R.string.disconnected_log) }
                record("OUT [${attempt + 1}] ${packet.hex()}")
                val sent = connection.bulkTransfer(output, packet, packet.size, 500)
                check(sent == packet.size) { context.getString(R.string.write_failed, sent) }
                for (read in 1..8) {
                    val buffer = ByteArray(Protocol.REPORT_SIZE)
                    val count = connection.bulkTransfer(input, buffer, buffer.size, 500)
                    if (count <= 0) break
                    val reply = buffer.copyOf(count)
                    if (Protocol.matches(reply, expected)) {
                        check(expectedGeneration == generation) { context.getString(R.string.disconnected_log) }
                        record("IN  ${reply.hex()}")
                        return reply
                    }
                }
            }
            error(context.getString(R.string.timeout))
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
