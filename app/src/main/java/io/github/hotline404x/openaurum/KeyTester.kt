package io.github.hotline404x.openaurum

import android.view.InputDevice
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

// Linux evdev positions from Android KeyEvent.scanCode, independent of the IME.
// The two ABNT positions and ISO key are included for Brazilian keyboards.
internal data class Cap(val scan: Int, val label: String, val width: Float = 1f, val height: Float = 1f)
private fun strip(start: Int, labels: String) =
    labels.split(' ').mapIndexed { i, label -> Cap(start + i, label) }
private fun gap(width: Float = 1f) = Cap(0, "", width)
internal val fullRows = listOf(
    listOf(Cap(1,"Esc"),gap()) + strip(59,"F1 F2 F3 F4") + gap(.5f) +
        strip(63,"F5 F6 F7 F8") + gap(.5f) + strip(67,"F9 F10") + strip(87,"F11 F12") +
        gap(.35f) + listOf(Cap(99,"Prt"),Cap(70,"Scr"),Cap(119,"Pse")),
    listOf(Cap(41,"'")) + strip(2,"1 2 3 4 5 6 7 8 9 0 - =") + Cap(14,"Bksp",2f) +
        gap(.35f) + listOf(Cap(110,"Ins"),Cap(102,"Hm"),Cap(104,"Pg↑"),gap(.35f),
        Cap(69,"Num"),Cap(98,"/"),Cap(55,"×"),Cap(74,"−")),
    listOf(Cap(15,"Tab",1.5f)) + strip(16,"Q W E R T Y U I O P ´ [") + Cap(28,"Enter",1.5f) +
        gap(.35f) + listOf(Cap(111,"Del"),Cap(107,"End"),Cap(109,"Pg↓"),gap(.35f)) +
        strip(71,"7 8 9") + Cap(78,"+",1f,2f),
    listOf(Cap(58,"Caps",1.75f)) + strip(30,"A S D F G H J K L Ç ~") + Cap(43,"]") +
        Cap(28,"↵",1.25f) + gap(3.7f) + strip(75,"4 5 6"),
    listOf(Cap(42,"Shift",1.25f),Cap(86,"\\")) + strip(44,"Z X C V B N M , . ;") +
        listOf(Cap(89,"/"),Cap(54,"Shift",1.75f),gap(1.35f),Cap(103,"↑"),gap(1.35f)) +
        strip(79,"1 2 3") + Cap(96,"↵",1f,2f),
    listOf(Cap(29,"Ctrl",1.25f),Cap(125,"Win",1.25f),Cap(56,"Alt",1.25f),Cap(57,"Space",6.25f),
        Cap(100,"AltGr",1.25f),Cap(126,"Win",1.25f),Cap(127,"Menu",1.25f),Cap(97,"Ctrl",1.25f),
        gap(.35f),Cap(105,"←"),Cap(108,"↓"),Cap(106,"→"),gap(.35f),
        Cap(82,"0"),Cap(121,"."),Cap(83,","))
)
private val visibleScans = fullRows.flatten().map { it.scan }.toSet() - 0

internal class HeldKeys {
    var down by mutableStateOf(emptySet<Int>())
        private set
    fun clear() { down = emptySet() }
    fun handle(id: Int, event: KeyEvent): Boolean {
        if (event.deviceId != id || !event.isFromSource(InputDevice.SOURCE_KEYBOARD)) return false
        val scan = when (event.scanCode) {
            139 -> 127 // KEY_MENU
            95 -> 121 // KEY_KPJPCOMMA
            else -> event.scanCode
        }
        return update(scan, event.action, event.repeatCount)
    }

    internal fun update(scan: Int, action: Int, repeat: Int): Boolean {
        if (scan !in visibleScans) return false
        when (action) {
            KeyEvent.ACTION_DOWN -> if (repeat == 0) down = down + scan
            KeyEvent.ACTION_UP -> down = down - scan
            else -> return false
        }
        return true
    }
}

@Composable
internal fun KeyTester(inputs: List<Peripheral>, pt: Boolean, close: () -> Unit) {
    val activity = LocalContext.current as MainActivity
    val keyboards = inputs.filter { Role.KEYBOARD in it.roles }
    var chosen by remember { mutableStateOf<Int?>(null) }
    val keyboard = if (chosen == null) keyboards.singleOrNull() else keyboards.find { it.id == chosen }
    LaunchedEffect(keyboard) {
        if (keyboard != null) chosen = keyboard.id
    }
    val held = remember(keyboard) { HeldKeys() }
    DisposableEffect(keyboard) {
        activity.testInput = keyboard?.let { d -> { event -> held.handle(d.id, event) } }
        activity.clearInput = held::clear
        onDispose {
            activity.testInput = null
            activity.clearInput = null
            held.clear()
        }
    }
    BackHandler { close() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(close) { Text(if (pt) "‹ Voltar" else "‹ Back") }
                Text(if (pt) "Teste 100%  ·  ABNT2" else "Full size test  ·  ABNT2",
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("●  " + held.down.size, color = MaterialTheme.colorScheme.primary)
            }
            if (keyboards.isEmpty()) Text(if (pt) "Conecte um teclado físico." else "Connect a physical keyboard.")
            if (keyboards.isNotEmpty() && keyboard == null) Text(if (pt) "Escolha um teclado" else "Choose a keyboard")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                keyboards.forEach { d ->
                    FilterChip(keyboard == d, { chosen = d.id }, { Text(d.title(pt)) })
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val unit = (maxWidth / 22.7f).coerceIn(29.dp, 66.dp)
                Box(Modifier.horizontalScroll(rememberScrollState()).height(unit * 6)) {
                    fullRows.forEachIndexed { y, row ->
                        var x = 0f
                        row.forEach { k ->
                            val on = k.scan in held.down
                            val colors = MaterialTheme.colorScheme
                            if (k.scan != 0) Box(Modifier.offset(unit * x, unit * y)
                                .size(unit * k.width, unit * k.height).padding(1.dp)
                                .background(if (on) colors.primary else colors.surfaceVariant, RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center) {
                                Text(k.label, color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                                    fontSize = (unit.value * .31f).coerceAtMost(15f).sp, maxLines = 1)
                            }
                            x += k.width
                        }
                    }
                    Spacer(Modifier.width(unit * 22.7f))
                }
            }
            Text(if (pt) "Segure para destacar e solte para apagar. Nada é salvo. Algumas teclas são reservadas pelo Android."
                else "Hold to highlight, release to clear. Nothing is saved. Android reserves some keys.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
