package io.github.hotline404x.openaurum

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class HomeKeyboard(val input: Peripheral?) {
    val isV60 get() = input == null || matchesV60(input.vid, input.pid)
    // Input descriptors are local Android identifiers. USB control must use UsbManager instead.
    val preference get() = if (isV60) "v60" else input?.descriptor?.takeIf(String::isNotBlank)
}

internal fun homeKeyboards(inputs: List<Peripheral>, usbV60: Boolean): List<HomeKeyboard> {
    val options = inputs.filter { Role.KEYBOARD in it.roles }.map(::HomeKeyboard)
    return (options + if (usbV60 && options.none { it.isV60 }) listOf(HomeKeyboard(null)) else emptyList())
        .sortedWith(compareByDescending<HomeKeyboard> { it.isV60 }.thenBy { it.input?.name }.thenBy { it.input?.id })
}

internal fun selectedHomeKeyboard(choices: List<HomeKeyboard>, preferred: String?, sessionChoice: HomeKeyboard?): HomeKeyboard? =
    choices.firstOrNull { it == sessionChoice } ?:
    choices.singleOrNull { preferred != null && it.preference == preferred } ?:
    choices.firstOrNull()

internal fun usesV60Connection(selected: HomeKeyboard?, usbV60: Boolean, demo: Boolean): Boolean =
    selected?.isV60 == true && usbV60 && !demo

internal data class HomeKeyboardIdentity(val manufacturer: String?, val model: String?, val vidPid: String?)

private val genericKeyboardLabels = setOf("unknown", "generic", "usb", "hid", "keyboard",
    "usb keyboard", "hid keyboard", "gaming keyboard", "wireless keyboard", "bluetooth keyboard")

private fun reportedName(value: String?): String? = value?.trim()?.takeIf {
    it.isNotEmpty() && it.lowercase() !in genericKeyboardLabels
}

internal fun homeKeyboardIdentity(
    selection: HomeKeyboard,
    usb: List<DeviceInfo>,
    inputs: List<Peripheral>
): HomeKeyboardIdentity {
    if (selection.isV60) return HomeKeyboardIdentity("Pichau", "Aurum V60",
        "%04X:%04X".format(Protocol.VENDOR_ID, Protocol.PRODUCT_ID))
    val input = requireNotNull(selection.input)
    val matched = inventory(usb, inputs).singleOrNull { it.usb && it.input == input }
    val id = if (input.vid != 0 && input.pid != 0) "%04X:%04X".format(input.vid, input.pid) else null
    return HomeKeyboardIdentity(reportedName(matched?.manufacturer), reportedName(matched?.product), id)
}

@Composable
internal fun HomeKeyboardIdentityDetails(identity: HomeKeyboardIdentity, pt: Boolean) {
    val unknown = if (pt) "Não informado" else "Not reported"
    Text((if (pt) "Marca / fabricante" else "Brand / manufacturer") + " · " +
        (identity.manufacturer ?: unknown), style = MaterialTheme.typography.bodyMedium)
    Text((if (pt) "Modelo informado" else "Reported model") + " · " +
        (identity.model ?: unknown), style = MaterialTheme.typography.bodyMedium)
    identity.vidPid?.let { Text("VID:PID · $it", style = MaterialTheme.typography.bodySmall) }
}

@Composable
internal fun HomeKeyboardPicker(
    choices: List<HomeKeyboard>, current: HomeKeyboard?, pt: Boolean, select: (HomeKeyboard) -> Unit
) {
    if (choices.size < 2) return
    Text(if (pt) "Meu teclado" else "My keyboard", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (choice in choices) {
            val name = choice.input?.name ?: "Aurum V60"
            val duplicate = choices.count { (it.input?.name ?: "Aurum V60") == name } > 1
            Choice(choice == current, { select(choice) }, {
                Text(if (duplicate) "$name #${choice.input?.id}" else name)
            })
        }
    }
}

@Composable
internal fun HomeInputBoard(
    keyboard: Peripheral, identity: HomeKeyboardIdentity, size: LayoutSize, standard: Standard,
    estimated: Boolean, pt: Boolean, test: () -> Unit
) {
    Panel((if (pt) "Teclado " else "Keyboard ") + size.percent) {
        Text(keyboard.name, style = MaterialTheme.typography.titleMedium)
        HomeKeyboardIdentityDetails(identity, pt)
        if (estimated) Text(if (pt) "Layout de referência. Ajuste no testador." else "Reference layout. Adjust in the tester.")
        Action(test, modifier = Modifier.fillMaxWidth()) { Text(if (pt) "Testar teclas" else "Test keys") }
        TestBoard(keyboard, false, size == LayoutSize.COMPACT, false, pt, size, standard)
    }
}
