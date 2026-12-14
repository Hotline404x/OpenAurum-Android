package io.github.hotline404x.openaurum

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
// The matrix index used for RGB is unrelated to Android's Linux scan code.
private val compactScans = listOf(
    (1..14).toList(),
    (15..27).toList() + 28,
    listOf(58) + (30..40) + listOf(43, 28),
    listOf(42, 86) + (44..53) + listOf(89, 54),
    listOf(29, 125, 56, 57, 100, 127, 97, 464)
)
internal val compactRows = rows.mapIndexed { y, row ->
    row.mapIndexed { x, key -> Cap(compactScans[y][x], key.label, key.width) }
}

internal enum class LayoutSize(val percent: String) { FULL("100%"), COMPACT("60%") }

internal fun Peripheral.layoutSize(): LayoutSize? = when {
    Role.KEYBOARD !in roles -> null
    matchesV60(vid, pid) -> LayoutSize.COMPACT
    vid == 0x1a2c && pid == 0x6004 -> LayoutSize.FULL
    else -> null
}

private val visibleScans = (fullRows + compactRows).flatten().map { it.scan }.toSet() - 0

internal class HeldKeys(private val pulse: (Int) -> Unit = {}) {
    var down by mutableStateOf(emptySet<Int>())
        private set
    var presses by mutableIntStateOf(0)
        private set
    var peak by mutableIntStateOf(0)
        private set
    fun clear() { down = emptySet(); presses = 0; peak = 0 }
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
            KeyEvent.ACTION_DOWN -> if (repeat == 0 && scan !in down) {
                down = down + scan
                peak = maxOf(peak, down.size)
                presses++
                pulse(scan)
            }
            KeyEvent.ACTION_UP -> down = down - scan
            else -> return false
        }
        return true
    }
}

@Composable
internal fun TestBoard(keyboard: Peripheral?, active: Boolean, compact: Boolean, expanded: Boolean, pt: Boolean = true) {
    val activity = LocalContext.current as MainActivity
    val scope = rememberCoroutineScope()
    val flashing = remember(keyboard, active, compact) { mutableStateMapOf<Int, Job>() }
    fun pulse(scan: Int) {
        flashing.remove(scan)?.cancel()
        flashing[scan] = scope.launch {
            delay(155)
            flashing.remove(scan)
        }
    }
    val held = remember(keyboard, active, compact) { HeldKeys(::pulse) }
    DisposableEffect(held) {
        fun clear() {
            held.clear()
            flashing.values.forEach { it.cancel() }
            flashing.clear()
        }
        val listening = active && keyboard != null
        if (listening) {
            activity.testInput = { event -> held.handle(keyboard!!.id, event) }
            activity.clearInput = ::clear
        }
        onDispose {
            if (listening) {
                activity.testInput = null
                activity.clearInput = null
            }
            clear()
        }
    }
    val board = if (compact) compactRows else fullRows
    var expected by remember(held) { mutableStateOf(emptySet<Int>()) }
    if (expanded && active) {
        Text(if (pt) "Ghosting • toque nas teclas que pretende testar e segure a combinação no teclado físico."
            else "Ghosting • tap the keys to test, then hold the combination on the physical keyboard.")
        if (expected.isNotEmpty()) {
            val missing = (expected - held.down).size
            val extra = (held.down - expected).size
            Text(if(pt) "Alvo ${expected.size}  ·  Ausentes $missing  ·  Extras $extra  ·  O Android também pode filtrar teclas."
                else "Target ${expected.size}  ·  Missing $missing  ·  Extra $extra  ·  Android may also filter keys.")
            LabelAction({expected=emptySet()}) {Text(if(pt) "Limpar alvo" else "Clear target")}
        }
    }
    val width = if (compact) 15f else 22.7f
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = (maxWidth / width).coerceIn(if (expanded) 30.dp else 22.dp, 66.dp)
        Box(Modifier.horizontalScroll(rememberScrollState()).height(unit * board.size)) {
            board.forEachIndexed { y, row ->
                var x = 0f
                row.forEach { k ->
                    if (k.scan != 0) {
                        val colors = MaterialTheme.colorScheme
                        val flash = k.scan in flashing
                        val pressed = k.scan in held.down
                        val target = when {
                            flash -> colors.primary
                            pressed -> colors.tertiaryContainer
                            k.scan in expected -> colors.secondaryContainer
                            else -> colors.surface
                        }
                        // The inactive Home diagram needs no per-key animation jobs.
                        val background = if (expanded || active) {
                            animateColorAsState(target, tween(if (flash) 30 else 110), label = "key").value
                        } else target
                        val shape = RoundedCornerShape(4.dp)
                        Box(Modifier.offset(unit * x, unit * y)
                            .size(unit * k.width, unit * k.height).padding(1.dp)
                            .background(background, shape)
                            .border(1.dp, colors.primary.copy(alpha = if (pressed) 1f else .45f), shape)
                            .clickable {
                                if (expanded && active) expected = if (k.scan in expected) expected-k.scan else expected+k.scan
                                pulse(k.scan)
                            }, contentAlignment = Alignment.Center) {
                            Text(k.label, color = when {
                                flash -> colors.onPrimary
                                pressed -> colors.onTertiaryContainer
                                else -> colors.onSurface
                            }, fontSize = (unit.value * if (k.label.length >= 4) .31f else .39f).coerceAtMost(16f).sp,
                                maxLines = 1, softWrap = false)
                        }
                    }
                    x += k.width
                }
            }
            Spacer(Modifier.width(unit * width))
        }
    }
    if (active) {
        Text(if(pt) "Agora ${held.down.size}   ·   Pico ${held.peak}   ·   Pressões ${held.presses}"
            else "Held ${held.down.size}   ·   Peak ${held.peak}   ·   Presses ${held.presses}")
        LinearProgressIndicator(progress={held.down.size.toFloat()/maxOf(1,held.peak,expected.size)},
            modifier=Modifier.fillMaxWidth())
    }
}

@Composable
internal fun KeyTester(inputs: List<Peripheral>, pt: Boolean, initial: Int? = null, close: () -> Unit) {
    val keyboards = inputs.filter { Role.KEYBOARD in it.roles }
    var chosen by remember { mutableStateOf(initial) }
    val keyboard = keyboards.find { it.id == chosen } ?: keyboards.singleOrNull()?.takeIf { chosen == null }
    val layout = keyboard?.layoutSize()
    var fallback by remember(keyboard) { mutableStateOf(LayoutSize.FULL) }
    BackHandler { close() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LabelAction(close) { Text(if (pt) "‹ Voltar" else "‹ Back") }
                Text((if (pt) "Teste " else "Test ") + (layout ?: fallback).percent + "  ·  ABNT2",
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            }
            if (keyboards.isEmpty()) Text(if (pt) "Conecte um teclado físico." else "Connect a physical keyboard.")
            if (keyboards.isNotEmpty() && keyboard == null) Text(if (pt) "Escolha um teclado" else "Choose a keyboard")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                keyboards.forEach { d ->
                    FilterChip(keyboard == d, { chosen = d.id }, { Text(d.title(pt)) })
                }
            }
            if (keyboard != null && layout == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayoutSize.entries.forEach { size ->
                        FilterChip(fallback == size, { fallback = size }, { Text(size.percent) })
                    }
                }
            }
            TestBoard(keyboard, keyboard != null, (layout ?: fallback) == LayoutSize.COMPACT, true, pt)
            Text(if (pt) "Toque ou pressione para piscar. Nada é salvo. Algumas teclas são reservadas pelo Android."
                else "Tap or press to flash. Nothing is saved. Android reserves some keys.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
