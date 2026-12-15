package io.github.hotline404x.openaurum

import android.hardware.input.InputManager
import android.hardware.usb.UsbDevice
import android.os.Build
import android.view.InputDevice
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal fun matchesV60(vid: Int, pid: Int) =
    vid == Protocol.VENDOR_ID && pid == Protocol.PRODUCT_ID

internal fun UsbDevice.isV60() = matchesV60(vendorId, productId)

internal enum class Role(val pt: String, val en: String) {
    KEYBOARD("Teclado", "Keyboard"), MOUSE("Mouse", "Mouse"),
    HUB("Hub", "Hub"), HID("HID não identificado", "Unclassified HID"), OTHER("Outro", "Other")
}

internal fun interfaceRole(type: Int, subclass: Int, protocol: Int) = when {
    type == 9 -> Role.HUB
    type != 3 -> Role.OTHER
    subclass == 1 && protocol == 1 -> Role.KEYBOARD
    subclass == 1 && protocol == 2 -> Role.MOUSE
    else -> Role.HID
}

internal fun Set<Role>.label(pt: Boolean): String {
    val specific = this - Role.HID - Role.OTHER
    return specific.ifEmpty { setOf(if (Role.HID in this) Role.HID else Role.OTHER) }
        .joinToString(" + ") { if (pt) it.pt else it.en }
}

internal fun UsbDevice.roles(): Set<Role> = buildSet {
    if (deviceClass == 9) add(Role.HUB)
    for (i in 0 until interfaceCount) {
        val f = getInterface(i)
        add(interfaceRole(f.interfaceClass, f.interfaceSubclass, f.interfaceProtocol))
    }
}

internal data class Peripheral(val id: Int, val name: String, val vid: Int, val pid: Int, val roles: Set<Role>, val descriptor: String = "") {
    fun title(pt: Boolean) = buildString {
        append(roles.label(pt) + " #$id · " + name)
        if (vid != 0 || pid != 0) append(" · VID %04X / PID %04X".format(vid, pid))
    }
}

// InputManager can expose keyboards hidden from USB Host, including Bluetooth devices.
// Never use an input ID or device name as a USB destination.
@Composable
internal fun rememberInputs(refresh: Int = 0): List<Peripheral> {
    val manager = LocalContext.current.getSystemService(InputManager::class.java)
    var inputs by remember { mutableStateOf(emptyList<Peripheral>()) }
    DisposableEffect(manager, refresh) {
        fun scan() {
            inputs = manager.inputDeviceIds.toList().mapNotNull { id ->
                val d = manager.getInputDevice(id) ?: return@mapNotNull null
                if (d.isVirtual || (Build.VERSION.SDK_INT >= 29 && !d.isExternal)) return@mapNotNull null
                val roles = buildSet {
                    if (d.supportsSource(InputDevice.SOURCE_KEYBOARD) &&
                        (d.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC ||
                        d.hasKeys(android.view.KeyEvent.KEYCODE_A,android.view.KeyEvent.KEYCODE_Z).all { it })) add(Role.KEYBOARD)
                    if (d.supportsSource(InputDevice.SOURCE_MOUSE) || d.supportsSource(InputDevice.SOURCE_MOUSE_RELATIVE)) add(Role.MOUSE)
                }
                if (roles.isEmpty()) null else Peripheral(id, d.name, d.vendorId, d.productId, roles, d.descriptor)
            }
        }
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(id: Int) = scan()
            override fun onInputDeviceChanged(id: Int) = scan()
            override fun onInputDeviceRemoved(id: Int) = scan()
        }
        manager.registerInputDeviceListener(listener, null)
        scan()
        onDispose { manager.unregisterInputDeviceListener(listener) }
    }
    return inputs
}

internal fun scalePercent(manual: Int, width: Int, height: Int): Int = when {
    manual != 0 -> manual.coerceIn(70, 130)
    width > height -> (height * 100 / 400).coerceIn(75, 110)
    else -> (width * 100 / 380).coerceIn(85, 115)
}
