package io.github.hotline404x.openaurum

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.hardware.input.InputManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

@Composable
internal fun AudioSyncControls(inputs: List<Peripheral>, demo: Boolean, pt: Boolean) {
    val context = LocalContext.current
    val settings by AudioSyncRuntime.settings.collectAsStateWithLifecycle()
    val capture = AudioSyncRuntime.status.collectAsStateWithLifecycle()
    val deviceStatus by remember(capture) {
        derivedStateOf { capture.value.run { Triple(running, output, failed) } }
    }
    val (running, output, failed) = deviceStatus
    val manager = remember { context.getSystemService(InputManager::class.java) }
    val targets = remember(inputs, demo) {
        if (demo || Build.VERSION.SDK_INT < 31) emptyList() else inputs.mapNotNull { item ->
            if (Role.KEYBOARD !in item.roles || matchesV60(item.vid, item.pid)) return@mapNotNull null
            runCatching {
                manager.getInputDevice(item.id)?.takeIf { d -> d.keyboardLeds().any { it.hasRgbControl() } }?.let { d ->
                    SyncTarget(d.id, d.descriptor, d.vendorId, d.productId, d.name)
                }
            }.getOrNull()
        }
    }
    var internal by remember { mutableStateOf(Build.VERSION.SDK_INT >= 29) }
    var target by remember { mutableStateOf<SyncTarget?>(null) }
    val selected = target?.takeIf { it in targets }
    var pending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var colorEditor by remember { mutableStateOf(false) }
    fun t(br: String, en: String) = if (pt) br else en
    val projection = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) AudioSyncService.start(context, data, selected)
            else message = t("Captura interna cancelada.", "Internal audio capture canceled.")
        } catch (_: Exception) {
            message = t("O Android recusou o início da captura.", "Android refused to start capture.")
        } finally { pending = false }
    }
    fun launch() {
        try {
            if (internal && Build.VERSION.SDK_INT >= 29) {
                projection.launch(context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
            } else {
                AudioSyncService.start(context, null, selected)
                pending = false
            }
        } catch (_: Exception) {
            pending = false
            message = t("O Android recusou o início da captura.", "Android refused to start capture.")
        }
    }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) launch() else {
            pending = false
            message = t("Permissão de áudio recusada.", "Audio permission denied.")
        }
    }
    Panel("AudioSync") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Choice(internal, { if (!running && !pending && Build.VERSION.SDK_INT >= 29) internal = true },
                { Text(t("Áudio interno", "Internal audio")) })
            Choice(!internal, { if (!running && !pending) internal = false }, { Text(t("Microfone", "Microphone")) })
        }
        Text(if (internal) t("O Android pede consentimento. A captura depende da política do app de música.",
            "Android asks for consent. Capture depends on the music app’s policy.") else
            t("O microfone analisa o som ambiente. Nenhum áudio é salvo.", "The microphone analyzes ambient sound. Audio is never saved."))
        Text(t("Saída", "Output"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Choice(selected == null, { if (!running && !pending) target = null }, { Text(t("Prévia", "Preview")) })
            for (device in targets) {
                Choice(selected == device, { if (!running && !pending) target = device }, { Text(device.name) })
            }
        }
        Text(t("V60: prévia apenas. Os comandos verificados gravam na memória do teclado.",
            "V60: preview only. Verified commands write to the keyboard’s memory."), style = MaterialTheme.typography.bodySmall)
        when (output) {
            SyncOutput.PREVIEW -> Unit
            SyncOutput.STARTING -> Text(t("Abrindo sessão de luzes…", "Opening light session…"))
            SyncOutput.SENT -> Text(t("Quadros enviados à API Android Lights. Confira os LEDs.",
                "Frames sent to Android Lights. Check the LEDs."))
            SyncOutput.UNAVAILABLE -> Text(t("Saída física indisponível. A prévia continua ativa.",
                "Hardware output unavailable. Preview remains active."))
        }
        if (failed) Text(t("Captura interrompida ou indisponível.", "Capture stopped or unavailable."))
        if (message.isNotBlank()) Text(message)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action({
                message = ""
                pending = true
                if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) launch()
                else microphone.launch(Manifest.permission.RECORD_AUDIO)
            }, enabled = !running && !pending) { Text(t("Iniciar", "Start")) }
            Action({ AudioSyncService.stop(context) }, enabled = running, style = ActionStyle.Outline) { Text(t("Parar", "Stop")) }
        }
    }
    Panel(t("Efeito e níveis", "Effect and levels")) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MusicEffect.entries.forEach { effect ->
                Choice(settings.effect == effect, { AudioSyncRuntime.settings.value = settings.copy(effect = effect) },
                    { Text(effect.title) })
            }
        }
        Text(t("Sensibilidade", "Sensitivity") + " · " + (settings.sensitivity * 100).roundToInt() + "%")
        Slider(settings.sensitivity, { AudioSyncRuntime.settings.value = settings.copy(sensitivity = it) },
            valueRange = .4f..4f)
        Text(t("Intensidade", "Intensity") + " · " + (settings.intensity * 100).roundToInt() + "%")
        Slider(settings.intensity, { AudioSyncRuntime.settings.value = settings.copy(intensity = it) })
        OutlineAction({ colorEditor = true }) {
            Text(t("Cor principal", "Main color") + " · " + hexColor(settings.color))
        }
    }
    if (colorEditor) HexEditor(settings.color, { colorEditor = false }) {
        AudioSyncRuntime.settings.value = settings.copy(color = it)
        colorEditor = false
    }
}

@Composable
internal fun AudioSyncPreview(pt: Boolean) {
    val status by AudioSyncRuntime.status.collectAsStateWithLifecycle()
    val settings by AudioSyncRuntime.settings.collectAsStateWithLifecycle()
    val bands = status.bands
    val context = LocalContext.current
    var model by remember { mutableStateOf(false) }
    val es3 = remember { context.getSystemService(android.app.ActivityManager::class.java)
        .deviceConfigurationInfo.reqGlEsVersion >= 0x30000 }
    fun t(br: String, en: String) = if (pt) br else en
    Panel(t("Visualizador ao vivo", "Live visualization")) {
        val meter = listOf(t("Graves","Bass") to bands.bass, t("Médios","Mids") to bands.mid,
            t("Agudos","Treble") to bands.treble, t("Batida","Beat") to bands.beat)
        for ((label, value) in meter) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress = { (value * settings.sensitivity).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth())
        }
        if (status.running && bands.bass + bands.mid + bands.treble < .005f) Text(t(
            "Aguardando sinal. Alguns apps bloqueiam a captura interna.",
            "Waiting for signal. Some apps block internal capture."))
    }
    Panel(t("Prévia de iluminação", "Lighting preview")) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Choice(!model, { model = false }, { Text("2D") })
            Choice(model, { if (es3) model = true }, { Text("3D") })
        }
        if (!es3) Text(t("3D requer OpenGL ES 3.0.", "3D requires OpenGL ES 3.0."))
        val draft = remember(bands, settings) {
            Lighting(16, settings.color, paint = keys.associateWith { key ->
                musicColor(settings, bands, ((key % 21 - 1) / 13f).coerceIn(0f, 1f))
            })
        }
        if (model && es3) {
            var failed by remember { mutableStateOf(false) }
            val caps = remember { layoutRows(LayoutSize.COMPACT, Standard.ABNT2).positions() }
            val scene = Scene(draft, emptySet(), false, LocalMotion.current, null, 0, 0)
            if (failed) Text(t("Falha ao abrir o 3D. Use a prévia 2D.", "3D could not open. Use the 2D preview."))
            else {
                val view = remember { ModelView(context, caps, Graphics(quality = 1, aa = false, fps = 30), scene) { failed = true } }
                AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().height(230.dp), update = { it.update(scene) })
                LifecycleResumeEffect(view) { view.running(true); onPauseOrDispose { view.running(false) } }
            }
        } else {
            val preview = remember { mutableStateOf<Int?>(null) }
            val spin = remember { SpinCursor() }
            Board(draft, emptySet(), false, preview, spin) {}
        }
    }
}
