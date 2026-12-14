package io.github.hotline404x.openaurum

import android.content.Intent
import android.hardware.usb.UsbDevice
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import io.github.hotline404x.openaurum.MouseCapture.Phase

@Composable
internal fun MouseDpi(inputs: List<Peripheral>, devices: List<UsbDevice>, pt: Boolean, open: (Peripheral)->Unit) {
    val items = remember(inputs, devices) { inventory(devices.map { it.info() }, inputs) }
    if (items.none { it.mouse != null }) Text(if (pt) "Aguardando uma entrada de mouse do Android." else "Waiting for an Android mouse input.")
    items.forEach { d ->
        d.mouse?.let { mouse ->
            Text(mouse.title(pt))
            if (d.usb) Text(listOfNotNull(d.manufacturer, d.product).joinToString(" • ").ifBlank { "USB #${d.id}" })
            Text(if (pt) "Testes e calibração • DPI interno indisponível" else "Tests and calibration • hardware DPI unavailable")
            Action({ open(mouse) }) { Text(if (pt) "Testar mouse e medir DPI" else "Test mouse and measure DPI") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MouseLab(mouse: Peripheral, capture: MouseCapture, pt: Boolean, startCalibration: Boolean, close: () -> Unit) {
    fun t(br:String,en:String) = if(pt) br else en
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("settings",0) }
    val focus = LocalFocusManager.current
    val pref = "dpiGoal_${mouse.vid}_${mouse.pid}"
    var goal by remember { mutableStateOf(prefs.getString(pref,"").orEmpty()) }
    var cm by remember { mutableStateOf("10") }
    var trials by remember { mutableStateOf(emptyList<Double>()) }
    var stages by remember(mouse.id) { mutableStateOf(emptyList<Estimate>()) }
    var calibrate by remember { mutableStateOf(startCalibration) }
    val distance = centimeters(cm)
    val phase = capture.phase
    val running = capture.running
    val stats = capture.stats
    var screen by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(mouse.id) {
        capture.reset(mouse.id)
        onDispose { capture.reset() }
    }
    LaunchedEffect(phase) {
        if (phase == Phase.DONE) capture.reading?.let { trials = (trials + it).takeLast(5) }
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        speed = runCatching { Settings.System.getInt(ctx.contentResolver, "pointer_speed") }.getOrNull()
        onPauseOrDispose { if(capture.running) capture.stop(Phase.LOST) }
    }
    BackHandler { if(running) capture.stop() else close() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.safeDrawingPadding().imePadding().padding(12.dp)) {
            val split = maxWidth >= 580.dp && maxWidth > maxHeight
            @Composable fun Instrument() {
                if(!running) Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ if(running) capture.stop() else close() }) { Text(t("Voltar", "Back")) }
                    Text(mouse.name + "  #${mouse.id}", style=MaterialTheme.typography.titleMedium)
                }
                if(!running) Text("Peripheral Lab • Mouse",color=MaterialTheme.colorScheme.primary)
                if (!running) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!calibrate,{ calibrate=false; capture.reset(mouse.id) },{Text(t("Atividade","Activity"))})
                    FilterChip(calibrate,{ calibrate=true; capture.reset(mouse.id) },{Text(t("Calibrar DPI","Calibrate DPI"))})
                }
                if (running) {
                    Text(when {
                        phase==Phase.WAITING -> t("Aguardando captura…","Waiting for capture…")
                        calibrate -> t("Mova $cm cm em linha reta e clique à esquerda.", "Move $cm cm straight, then left-click.")
                        else -> t("Teste ativo. Toque em Parar ou use Esc para parar.", "Testing. Tap Stop or press Esc to stop.")
                    })
                    Row {
                        if(calibrate && phase==Phase.RELATIVE) Action(capture::finish) { Text(t("Concluir","Finish")) }
                        TextButton({ capture.stop() }) { Text(if(calibrate) t("Cancelar","Cancel") else t("Parar","Stop")) }
                    }
                } else {
                    if (phase==Phase.INVALID) Text(t("Movimento insuficiente ou retorno excessivo. Repita em linha reta.","Too little movement or too much backtracking. Retry in a straight line."))
                    if (phase==Phase.LOST || phase==Phase.FAILED) Text(t("Captura interrompida ou recusada. O teste em tela ainda pode funcionar.", "Capture lost or denied. Screen testing may still work."))
                    if (calibrate) {
                        Text(t("Sensor • ajuste pelo botão físico, se houver. A meta no app só compara medições.",
                            "Sensor • use the physical switch if present. The app target only compares measurements."))
                        OutlinedTextField(cm,{ if(it.length<=7) { cm=it; trials=emptyList(); stages=emptyList() } },
                            label={Text(t("Distância em cm • 1 a 200","Distance in cm • 1 to 200"))},singleLine=true,
                            isError=distance==null,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        Text(t("Use uma régua. Deixe o mouse na primeira marca e inicie pelo toque. Espere o cursor sumir. Termine em até 30 s.",
                            "Use a ruler. Place the mouse at the first mark and tap Start. Wait until the cursor hides. Finish within 30 s."))
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Action({
                            focus.clearFocus()
                            screen=false
                            capture.start(mouse, if(calibrate) distance else null)
                        },enabled=!calibrate || distance!=null) { Text(if(calibrate) t("Medir DPI","Measure DPI") else t("Capturar mouse","Capture mouse")) }
                        if(!calibrate) OutlineAction({ screen=true; capture.start(mouse, screen=true) }) {
                            Text(t("Teste em tela","Screen test"))
                        }
                        LabelAction({ trials=emptyList(); capture.reset(mouse.id) }) { Text(t("Zerar","Reset")) }
                    }
                    if (!calibrate) Text(t("Captura oculta o cursor por até 2 min. O teste em tela usa pixels e a velocidade do Android. Saia por toque, Esc ou Voltar.",
                        "Capture hides the pointer for up to 2 min. Screen mode uses pixels and Android speed. Exit by touch, Esc or Back."))
                }
                LiveMouse(capture,stats,pt,screen,true)
            }
            @Composable fun Readings() {
                if (!calibrate) {
                    LiveMouse(capture, stats, pt, screen,false)
                    Text(t("Pares rápidos no mesmo botão (até 80 ms) podem ser intencionais. Pausas de 80–499 ms após movimento rápido podem ser normais. Eventos/s são entregas do Android, não o polling físico.",
                        "Same-button pairs within 80 ms may be intentional. Gaps of 80–499 ms after rapid input may be pauses. Events/s measures Android delivery, not hardware polling."))
                } else {
                    Text(t("DPI estimado","Estimated DPI"), style=MaterialTheme.typography.titleLarge)
                    val result = distance?.let { summarize(trials,it) }
                    Text(result?.let { "≈ ${it.dpi} ± ${it.margin} DPI  •  ${it.runs}/5" } ?: "—",
                        style=MaterialTheme.typography.headlineSmall, color=MaterialTheme.colorScheme.primary)
                    if (result!=null && dpiTarget(goal)!=null) Text(t("Diferença para a meta", "Difference from target")+" • ${result.dpi-goal.toInt()} DPI")
                    Text(t("Média das últimas 5 passadas. A margem combina o maior desvio observado e ±1 mm na régua. Repita 3 vezes. Processamento do Android, aceleração residual e perda de eventos podem aumentar o erro.",
                        "Average of up to 5 passes. Margin uses maximum deviation and ±1 mm on the ruler. Repeat 3 times. Android processing, residual acceleration and dropped events may add error."))
                    Text(t("Meta local • estes valores não alteram o sensor", "Local target • these values do not change sensor DPI"),
                        color=MaterialTheme.colorScheme.primary)
                    if (!running) {
                        OutlinedTextField(goal,{ if(it.isEmpty() || dpiTarget(it)!=null) { goal=it; prefs.edit().putString(pref,it).apply() } },
                            label={Text(t("Meta personalizada • DPI","Custom target • DPI"))}, singleLine=true,
                            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            for (n in listOf(400,800,1200,1600,2400,3200)) FilterChip(goal==n.toString(),{
                                goal=n.toString(); prefs.edit().putString(pref,goal).apply()
                            },{Text(t("Meta ","Target ")+n)})
                        }
                        DpiGuide(pt, dpiTarget(goal), stages, result, next={
                            if (result != null && result.runs >= 3) {
                                stages = stages + result
                                trials = emptyList()
                                capture.reset(mouse.id)
                            }
                        }, reset={
                            stages = emptyList()
                            trials = emptyList()
                            capture.reset(mouse.id)
                        })
                    }
                }
                if(!running) {
                    Text(t("Sensibilidade do Android", "Android pointer setting")+" • "+(speed?.toString() ?: "—"))
                    OutlineAction({ runCatching { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) } }) {
                        Text(t("Abrir ajustes do Android","Open Android settings"))
                    }
                }
            }
            val pane = Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
            val gap=Arrangement.spacedBy(9.dp)
            if(split) Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                Column(pane.weight(1f),verticalArrangement=gap){ Instrument() }
                Column(Modifier.weight(1.15f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=gap){ Readings() }
            } else Column(pane.fillMaxWidth(),verticalArrangement=gap){ Instrument(); Readings() }
        }
    }
}

@Composable
private fun LiveMouse(capture:MouseCapture, s:MouseStats, pt:Boolean, pixels:Boolean, art:Boolean) {
    fun t(br:String,en:String) = if(pt) br else en
    var now by remember(s) { mutableLongStateOf(SystemClock.uptimeMillis()) }
    LaunchedEffect(capture.running,s) {
        while(capture.running) {
            now=SystemClock.uptimeMillis()
            if (now-s.last < 320) withFrameNanos { } else delay(50L)
        }
        now=SystemClock.uptimeMillis()
    }
    if (art) {
        MouseArt(s,if(capture.running) now else now+350,Modifier.fillMaxWidth().height(218.dp))
        Text(t("Laterais • frente em cima, voltar embaixo. O botão de DPI interno não é identificado.",
            "Sides • forward above, back below. An internal DPI switch cannot be identified."))
    } else {
        Text(t("Cliques","Clicks")+"  ${s.clicks}   •   ${s.cps(now)} CPS", style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
        Text(t("Esq. / Dir. / Meio / Voltar / Avançar","Left / Right / Middle / Back / Forward"))
        Text((0..4).joinToString("   /   "){s.counts[it].toString()})
        for (i in 5..31) if(s.seen and (1 shl i)!=0) Text(t("Extra","Extra")+" ${i+1} • ${s.counts[i]}")
        Text(t("Pares rápidos","Fast pairs")+"  ${s.quickPairs}   •   "+t("Pausas","Gaps")+"  ${s.gaps}")
        Text("Scroll   ↑ ${s.up}   ↓ ${s.down}   ↔ ${s.side}")
        Text("${s.rate(now)} "+t("eventos/s", "events/s")+"   •   ${s.moves(now)} "+t("amostras/s","samples/s"))
        val units = if(pixels) "px" else t("contagens","counts")
        val velocity = (0..4).sumOf { s.level(now,it).toDouble() } * 10
        Text(t("Movimento","Motion")+" • ${velocity.roundToInt()} $units/s")
        MousePlot(s,now,false)
        Text(t("Trajetória recente","Recent path"))
        MousePlot(s,now,true)
    }
}
