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

    val log: String get() = synchronized(lock) { entries.joinToString("\n") }
    val devices: List<UsbDevice> get() = usb.deviceList.values.sortedBy { it.deviceName }
    val aurum: UsbDevice? get() = devices.firstOrNull {
        it.vendorId == Protocol.VENDOR_ID && it.productId == Protocol.PRODUCT_ID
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
                    record(if (granted) context.getString(R.string.permission_granted) else context.getString(R.string.permission_denied))
                    changed()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    record(context.getString(R.string.connected_log))
                    changed()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    generation++
                    if (device?.deviceName == pendingDevice) pendingDevice = null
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
        val device = aurum ?: return record(context.getString(R.string.no_keyboard))
        if (usb.hasPermission(device)) return record(context.getString(R.string.permission_granted))
        pendingDevice = device.deviceName
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val intent = Intent(actionPermission).setPackage(context.packageName)
        usb.requestPermission(device, PendingIntent.getBroadcast(context, 0, intent, flags))
        record(context.getString(R.string.permission_requested))
    }

    fun describe(device: UsbDevice): String = buildString {
        appendLine("VID %04X / PID %04X".format(device.vendorId, device.productId))
        appendLine("${context.getString(R.string.device_id)}: ${device.deviceId}")
        if (usb.hasPermission(device)) {
            appendLine("${context.getString(R.string.manufacturer)}: ${device.manufacturerName ?: "—"}")
            appendLine("${context.getString(R.string.product)}: ${device.productName ?: "—"}")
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

    fun setStatic(red: Int, green: Int, blue: Int) = execute { session ->
        val saved = session.command(Protocol.storedStatic(), 0x16)
        val packet = Protocol.staticColor(saved, red, green, blue)
        val reply = session.command(packet, 0x0b)
        check(Protocol.accepted(reply, packet)) { context.getString(R.string.echo_error) }
        record(context.getString(R.string.color_applied))
    }

    private fun execute(operation: (Session) -> Unit) {
        val device = aurum ?: return record(context.getString(R.string.no_keyboard))
        if (!usb.hasPermission(device)) return record(context.getString(R.string.need_permission))
        val expectedGeneration = generation
        worker.execute {
            try {
                check(expectedGeneration == generation && usb.deviceList[device.deviceName] != null) {
                    context.getString(R.string.disconnected_log)
                }
                val iface = (0 until device.interfaceCount).map(device::getInterface)
                    .singleOrNull { it.id == Protocol.INTERFACE_ID &&
                        it.interfaceClass == UsbConstants.USB_CLASS_HID && it.alternateSetting == 0 }
                    ?: error(context.getString(R.string.interface_missing))
                val endpoints = (0 until iface.endpointCount).map(iface::getEndpoint)
                    .filter { it.type == UsbConstants.USB_ENDPOINT_XFER_INT && it.maxPacketSize >= Protocol.REPORT_SIZE }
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
                record(context.getString(R.string.error_log, e.message ?: e.javaClass.simpleName))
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
            repeat(3) { attempt ->
                check(generation == expectedGeneration) { context.getString(R.string.disconnected_log) }
                record("OUT [${attempt + 1}/3] ${packet.hex()}")
                val sent = connection.bulkTransfer(output, packet, packet.size, 500)
                check(sent == packet.size) { context.getString(R.string.write_failed, sent) }
                repeat(8) {
                    val buffer = ByteArray(Protocol.REPORT_SIZE)
                    val count = connection.bulkTransfer(input, buffer, buffer.size, 500)
                    if (count <= 0) return@repeat
                    val reply = buffer.copyOf(count)
                    record("IN  ${reply.hex()}")
                    if (Protocol.matches(reply, expected)) return reply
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
        context.unregisterReceiver(receiver)
        worker.shutdownNow()
    }

    @Suppress("DEPRECATION")
    private fun Intent.device(): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        else getParcelableExtra<Parcelable>(UsbManager.EXTRA_DEVICE) as? UsbDevice
}
