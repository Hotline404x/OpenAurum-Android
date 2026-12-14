package io.github.hotline404x.openaurum

import android.hardware.usb.UsbDevice

internal data class DeviceInfo(val id: Int, val vid: Int, val pid: Int, val roles: Set<Role>,
    val manufacturer: String? = null, val product: String? = null, val input: Peripheral? = null,
    val usb: Boolean = true) {
    val name get() = input?.name?.takeIf { it.isNotBlank() } ?: product
    val identity get() = "${if (usb) "usb" else "input"}-$id-$vid-$pid"
    val signature get() = if (vid == 0 && pid == 0) "—" else "%04X : %04X".format(vid, pid)
    val driver get() = drivers.first { it.matches(this) }
    val mouse get() = input?.takeIf { Role.MOUSE in it.roles && !matchesV60(vid, pid) }
}

internal interface DeviceDriver {
    fun matches(device: DeviceInfo): Boolean
    val lighting: Boolean get() = false
    val sensorDpi: Boolean get() = false
}
internal object AurumDriver : DeviceDriver {
    override fun matches(device: DeviceInfo) = device.usb && matchesV60(device.vid, device.pid)
    override val lighting = true
}
internal object InputOnlyDriver : DeviceDriver {
    override fun matches(device: DeviceInfo) = true
}
private val drivers = listOf(AurumDriver, InputOnlyDriver)

internal fun UsbDevice.info() = DeviceInfo(deviceId, vendorId, productId, roles(),
    runCatching { manufacturerName?.trim()?.ifEmpty { null } }.getOrNull(),
    runCatching { productName?.trim()?.ifEmpty { null } }.getOrNull())

// A VID/PID is not a unique address. Never pair ambiguous identical receivers.
internal fun inventory(usb: List<DeviceInfo>, inputs: List<Peripheral>): List<DeviceInfo> {
    fun compatible(u: DeviceInfo, p: Peripheral) = u.vid != 0 && u.vid == p.vid && u.pid == p.pid &&
        (u.roles.any { it in p.roles } || u.roles == setOf(Role.HID))
    val records = usb.map { u ->
        val p = inputs.singleOrNull { compatible(u, it) }
        if (p != null && usb.count { compatible(it, p) } == 1)
            u.copy(input = p, roles = u.roles + p.roles) else u
    }
    return records + inputs.filter { p -> records.none { it.input?.id == p.id } }
        .map { DeviceInfo(it.id, it.vid, it.pid, it.roles, input = it, usb = false) }
}
