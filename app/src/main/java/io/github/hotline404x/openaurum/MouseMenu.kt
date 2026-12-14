package io.github.hotline404x.openaurum

import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect

internal val mouseIcon by lazy {
    ImageVector.Builder("Mouse", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f) {
            moveTo(5f, 9f)
            curveTo(5f, 0f, 19f, 0f, 19f, 9f)
            lineTo(19f, 15f)
            curveTo(19f, 24f, 5f, 24f, 5f, 15f)
            close()
            moveTo(5f, 11f)
            lineTo(19f, 11f)
            moveTo(12f, 5f)
            lineTo(12f, 9f)
        }
    }.build()
}

// An InputDevice may be visible before (or without) its USB descriptor.
internal fun mouseEntries(items: List<DeviceInfo>) = items.filter {
    Role.MOUSE in it.roles && !matchesV60(it.vid, it.pid)
}.sortedWith(compareBy({ it.mouse == null }, { it.mouse?.id ?: it.id }))

internal val DeviceInfo.mouseKey get() = mouse?.let { "mouse-${it.id}-$vid-$pid" } ?: identity

@Composable
internal fun MouseMenu(items: List<DeviceInfo>, selection: String?, select: (String) -> Unit,
    pt: Boolean, split: Boolean, modifier: Modifier, open: (Peripheral, Boolean) -> Unit) {
    fun t(a: String,b: String) = if (pt) a else b
    val context = LocalContext.current
    val mice = remember(items) { mouseEntries(items) }
    val current = mice.firstOrNull { it.mouseKey == selection } ?: mice.firstOrNull()
    val mouse = current?.mouse
    val accent = MaterialTheme.colorScheme.primary
    val prefs = remember { context.getSharedPreferences("settings", 0) }
    var speed by remember { mutableStateOf<Int?>(null) }
    LifecycleResumeEffect(Unit) {
        speed = runCatching { Settings.System.getInt(context.contentResolver, "pointer_speed") }.getOrNull()
        onPauseOrDispose {}
    }
    val gap = Arrangement.spacedBy(10.dp)
    @Composable fun Details() {
        if (mice.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                mice.forEach { item ->
                    FilterChip(item == current, { select(item.mouseKey) }, {
                        Text((item.name ?: "Mouse") + (item.mouse?.let { "  #${it.id}" } ?: "  USB #${item.id}"))
                    })
                }
            }
        }
        Panel(current?.name ?: "Mouse") {
            Row(verticalAlignment=Alignment.CenterVertically) {
                MouseArt(remember { MouseStats(-1) }, 0L, Modifier.width(100.dp).height(150.dp)
                    .clickable(enabled=mouse!=null,onClickLabel=t("Testar mouse","Test mouse")) {
                        mouse?.let { open(it,false) }
                    })
                Column(Modifier.weight(1f).padding(start=12.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(when {
                        mouse != null -> t("● Conectado", "● Connected")
                        current != null -> t("● Detectado via USB", "● USB detected")
                        else -> t("Aguardando mouse", "Waiting for mouse")
                    }, color=accent)
                    if (current == null) {
                        Text(t("Conecte o mouse ou o receptor. A lista é atualizada automaticamente.",
                            "Connect the mouse or receiver. This list updates automatically."))
                    } else {
                        Text("VID / PID  ·  "+current.signature)
                        Text("Android  ·  "+(mouse?.let { "#${it.id}" } ?: "—"))
                        Text("USB  ·  "+if (current.usb) "#${current.id}" else "—")
                    }
                }
            }
            if (current != null) {
                mouse?.let { PeripheralBattery(it, pt) }
                Text(t("Fabricante","Manufacturer")+"  ·  "+(current.manufacturer ?: "—"))
                Text(t("Produto USB","USB product")+"  ·  "+(current.product ?: "—"))
                Text(t("O nome pode ser o do receptor. Um traço indica dados indisponíveis ou sem associação segura.",
                    "The name may identify the receiver. A dash means missing or ambiguous data."),
                    style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    @Composable fun Tools() {
        Panel("Peripheral Lab") {
            Text(t("Botões, scroll, cliques por segundo e trajetória.", "Buttons, scroll, clicks per second and path."))
            Action({ mouse?.let { open(it, false) } }, modifier=Modifier.fillMaxWidth(), enabled=mouse!=null) {
                Text(t("Testar mouse", "Test mouse"))
            }
            if (current != null && mouse == null) Text(t("Para testar, selecione uma entrada de mouse do Android.",
                "Select an Android mouse input to test."))
        }
        Panel(t("DPI e ponteiro", "DPI and pointer")) {
            val goal = mouse?.let { prefs.getString("dpiGoal_${it.vid}_${it.pid}", null)?.let(::dpiTarget) }
            Text(t("Meta de comparação","Comparison target")+"  ·  "+(goal?.let { "$it DPI" } ?: "—"))
            Text(t("Sensibilidade do Android","Android pointer setting")+"  ·  "+(speed?.toString() ?: "—"))
            Text(t("A régua estima o DPI. Não há leitura ou ajuste direto do sensor.",
                "Use a ruler to estimate DPI. Direct sensor access is unavailable."))
            Action({ mouse?.let { open(it, true) } }, enabled=mouse!=null, style=ActionStyle.Outline) {
                Text(t("Calibrar DPI", "Calibrate DPI"))
            }
        }
    }
    val pane = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp)
    if (split) Row(modifier) {
        Column(pane.weight(1f), verticalArrangement=gap) { Details() }
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement=gap) { Tools() }
    } else Column(modifier.then(pane),verticalArrangement=gap) { Details(); Tools() }
}
