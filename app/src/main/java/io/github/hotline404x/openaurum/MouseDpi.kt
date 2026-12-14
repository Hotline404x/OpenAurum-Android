package io.github.hotline404x.openaurum

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog

private enum class MeasureState { IDLE, STARTING, MOVING, EMPTY, FAILED }

@Composable
internal fun MouseDpi(inputs: List<Peripheral>, pt: Boolean, tick: Int) {
    fun t(br: String, en: String) = if (pt) br else en
    val context = LocalContext.current
    val mice = inputs.filter { Role.MOUSE in it.roles && !matchesV60(it.vid, it.pid) }
    var selected by remember { mutableStateOf<Int?>(null) }
    val mouse = mice.firstOrNull { it.id == selected } ?: mice.firstOrNull()
    val settings = remember { context.getSharedPreferences("settings", 0) }
    val speed = remember(tick) {
        runCatching { Settings.System.getInt(context.contentResolver, "pointer_speed") }.getOrNull()
    }
    if (mouse == null) {
        Text(t("Conecte um mouse para medir o DPI.", "Connect a mouse to estimate DPI."))
    } else {
        if (mice.size > 1) mice.forEach { item ->
            FilterChip(selected = item == mouse, onClick = { selected = item.id },
                label = { Text(item.title(pt)) })
        } else Text(mouse.title(pt))
        key(mouse.id, mouse.vid, mouse.pid) {
            var open by remember { mutableStateOf(false) }
            var estimate by remember { mutableStateOf<Int?>(null) }
            val pref = "dpiGoal_${mouse.vid}_${mouse.pid}"
            var target by remember { mutableStateOf(settings.getString(pref, "").orEmpty()) }
            val goal = dpiTarget(target)
            estimate?.let { value ->
                Text(t("Última estimativa", "Last estimate") + "  ·  $value DPI",
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                if (goal != null) {
                    val diff = value - goal
                    Text(when {
                        diff > 0 -> t("$diff DPI acima da meta", "$diff DPI above target")
                        diff < 0 -> t("${-diff} DPI abaixo da meta", "${-diff} DPI below target")
                        else -> t("Na meta", "On target")
                    })
                }
            }
            Action({ open = true }) { Text(t("Medir DPI", "Measure DPI")) }
            OutlinedTextField(value = target, onValueChange = { next ->
                if (next.isEmpty() || dpiTarget(next) != null) {
                    target = next
                    settings.edit().putString(pref, next).apply()
                }
            }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text(t("Meta de DPI (opcional)", "DPI target (optional)")) },
                placeholder = { Text("800") })
            Text(t("A meta serve para comparar. Para mudar o DPI do sensor, use o botão DPI do mouse, se houver, e meça novamente.",
                "The target is for comparison. To change sensor DPI, use the mouse DPI button if available and measure again."))
            if (open) key(mouse.id) {
                DpiDialog(mouse, pt, { open = false }) { value ->
                    estimate = value
                    open = false
                }
            }
        }
    }
    HorizontalDivider()
    Text(t("Velocidade do ponteiro", "Pointer speed") +
        (speed?.let { "  ·  $it" } ?: ""), style = MaterialTheme.typography.titleMedium)
    Text(t("No Android, procure “Velocidade do ponteiro”. Esse ajuste muda o cursor e mantém o DPI do sensor.",
        "In Android settings, search for “Pointer speed”. This changes cursor speed while keeping sensor DPI."))
    OutlineAction({
        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }.onFailure {
            Toast.makeText(context, t("Abra as configurações do Android.", "Open Android settings."), Toast.LENGTH_SHORT).show()
        }
    }) { Text(t("Abrir ajustes do Android", "Open Android settings")) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DpiDialog(mouse: Peripheral, pt: Boolean, close: () -> Unit, measured: (Int) -> Unit) {
    fun t(br: String, en: String) = if (pt) br else en
    Dialog(onDismissRequest = close) {
        var distance by remember { mutableIntStateOf(10) }
        var state by remember { mutableStateOf(MeasureState.IDLE) }
        val context = LocalContext.current
        val capture = remember { MouseCapture(context) }
        DisposableEffect(capture) {
            capture.ready = { state = MeasureState.MOVING }
            capture.result = { value ->
                if (value == null) state = MeasureState.EMPTY else measured(value)
            }
            capture.interrupted = { state = MeasureState.FAILED }
            onDispose { capture.stop() }
        }
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("Medir DPI", "Measure DPI") + "  ·  " + mouse.name,
                    style = MaterialTheme.typography.titleMedium)
                AndroidView(factory = { capture }, modifier = Modifier.size(1.dp))
                when (state) {
                    MeasureState.STARTING -> Text(t("Aguardando o Android…", "Waiting for Android…"))
                    MeasureState.MOVING -> {
                        Text(t("Mova o mouse $distance cm em linha reta e clique com o botão esquerdo ou toque em Concluir.",
                            "Move the mouse $distance cm in a straight line and left-click or tap Finish."))
                        Action(capture::finish) { Text(t("Concluir", "Finish")) }
                    }
                    else -> {
                        if (state == MeasureState.EMPTY) Text(t("Sem deslocamento do mouse escolhido. Tente novamente.",
                            "No movement from the selected mouse. Try again."), color = MaterialTheme.colorScheme.error)
                        if (state == MeasureState.FAILED) Text(t("Captura interrompida ou indisponível. Tente novamente.",
                            "Capture interrupted or unavailable. Try again."), color = MaterialTheme.colorScheme.error)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 20).forEach { cm ->
                                FilterChip(distance == cm, { distance = cm }, { Text("$cm cm") })
                            }
                        }
                        Text(t("Marque $distance cm com uma régua. Posicione o mouse no início. Ao tocar em Iniciar, o cursor some por até 30 s. A medição é aproximada.",
                            "Mark $distance cm with a ruler. Position your mouse at the start. Tapping Start hides the cursor for up to 30 s. This is an estimate."))
                        Action({
                            state = MeasureState.STARTING
                            capture.start(mouse.id, distance)
                        }) { Text(t("Iniciar", "Start")) }
                    }
                }
                LabelAction(close) { Text(t("Cancelar", "Cancel")) }
            }
        }
    }
}
