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
    keyboard: Peripheral, size: LayoutSize, standard: Standard, estimated: Boolean, pt: Boolean, test: () -> Unit
) {
    Panel((if (pt) "Teclado " else "Keyboard ") + size.percent) {
        Text(keyboard.name, style = MaterialTheme.typography.titleMedium)
        if (estimated) Text(if (pt) "Layout de referência. Ajuste no testador." else "Reference layout. Adjust in the tester.")
        Action(test, modifier = Modifier.fillMaxWidth()) { Text(if (pt) "Testar teclas" else "Test keys") }
        TestBoard(keyboard, false, size == LayoutSize.COMPACT, false, pt, size, standard)
    }
}
