package io.github.hotline404x.openaurum

import android.hardware.input.InputManager
import android.hardware.lights.Light
import android.hardware.lights.LightState
import android.hardware.lights.LightsRequest
import android.os.Build
import android.view.InputDevice
import androidx.annotation.RequiresApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

internal fun eligibleAndroidLight(
    external: Boolean, keyboard: Boolean, vid: Int, pid: Int, keyboardLight: Boolean, controllable: Boolean
) = external && keyboard && !matchesV60(vid, pid) && keyboardLight && controllable

// Android's keyboard backlight controller encodes monochrome brightness in alpha.
internal fun androidBrightnessFrame(light: Lighting, phase: Float): Int {
    val pulse = if (light.mode == 2) 0.55f + 0.45f * cos(2 * PI * phase).toFloat() else 1f
    val intensity = if (light.mode == 0) 0 else (255f * light.level / 10f * pulse).roundToInt()
    return intensity.coerceIn(0, 255) shl 24
}

@RequiresApi(31)
internal fun InputDevice.keyboardLeds(): List<Light> =
    lightsManager.lights.filter { light ->
        eligibleAndroidLight(isExternal, supportsSource(InputDevice.SOURCE_KEYBOARD), vendorId, productId,
            light.type == Light.LIGHT_TYPE_KEYBOARD_BACKLIGHT, light.hasRgbControl() || light.hasBrightnessControl())
    }.sortedBy { it.id }

internal fun androidFrame(light: Lighting, channel: Int, phase: Float): Int {
    if (light.level == 0 || light.mode == 0) return Color.Black.toArgb()
    val cell = boardCells[channel % boardCells.size]
    val level = if (light.multi) light.level / 10f else light.factor.toFloat()
    val color = when (light.mode) {
        1 -> if (light.multi) effectColors(light, cell, phase, -1, rgb(light.color), level).rim
             else rgb(light.rgb(cell.key.index))
        16 -> rgb(light.rgb(cell.key.index))
        else -> effectColors(light, cell, phase, -1, rgb(light.color), level).rim
    }
    return color.toArgb()
}

@Composable
internal fun AndroidLighting(
    inputs: List<Peripheral>, light: Lighting, demo: Boolean, pt: Boolean
) {
    if (Build.VERSION.SDK_INT < 31) return
    val manager = LocalContext.current.getSystemService(InputManager::class.java)
    var foreground by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        foreground = true
        onPauseOrDispose { foreground = false }
    }
    val compatible = remember(inputs, foreground) {
        if (!foreground) emptyList() else inputs.filter { Role.KEYBOARD in it.roles }.mapNotNull { input ->
            runCatching {
                manager.getInputDevice(input.id)?.takeIf { it.keyboardLeds().isNotEmpty() }
            }.getOrNull()
        }
    }
    var selected by remember { mutableStateOf<String?>(null) }
    val device = compatible.firstOrNull { it.descriptor == selected } ?: compatible.firstOrNull()
    val sync = AudioSyncRuntime.status.collectAsState()
    val inUse by remember(device, sync) { derivedStateOf {
        val status = sync.value
        status.running && status.target?.id == device?.id
    } }
    var applied by remember(device?.id, device?.descriptor, foreground, demo) { mutableStateOf<Lighting?>(null) }
    var result by remember(device?.descriptor) { mutableStateOf("") }
    val supportsRgb = remember(device, inputs) {
        runCatching { device?.keyboardLeds()?.any { it.hasRgbControl() } == true }.getOrDefault(false)
    }
    val motion = LocalMotion.current
    fun t(br: String, en: String) = if (pt) br else en
    LaunchedEffect(applied, device?.id, device?.descriptor, inputs, motion, foreground, demo, inUse) {
        val config = applied ?: return@LaunchedEffect
        val target = device ?: return@LaunchedEffect
        if (inUse) { applied = null; return@LaunchedEffect }
        if (!foreground || demo) return@LaunchedEffect
        try {
            withContext(Dispatchers.IO) {
                // Capture only the selected external keyboard. Rebind on no device change.
                val leds = target.keyboardLeds()
                check(leds.isNotEmpty())
                target.lightsManager.openSession().use { session ->
                    val start = android.os.SystemClock.elapsedRealtime()
                    var previous: List<Int>? = null
                    while (isActive) {
                        val live = manager.getInputDevice(target.id)
                        check(live != null && live.descriptor == target.descriptor &&
                            live.vendorId == target.vendorId && live.productId == target.productId)
                        val elapsed = android.os.SystemClock.elapsedRealtime() - start
                        val phase = if (motion) (elapsed % (5400 - 1600 * config.speed)) /
                            (5400f - 1600f * config.speed) else 0f
                        val colors = leds.mapIndexed { index, led ->
                            if (led.hasRgbControl()) androidFrame(config, index, phase)
                            else androidBrightnessFrame(config, phase)
                        }
                        if (colors != previous) {
                            val request = LightsRequest.Builder()
                            leds.zip(colors).forEach { (led, color) ->
                                request.addLight(led, LightState.Builder().setColor(color).build())
                            }
                            session.requestLights(request.build())
                            if (previous == null) withContext(Dispatchers.Main) {
                                result = t("Enviado ao Android. Confira as luzes no teclado.",
                                    "Sent to Android. Check the keyboard LEDs.")
                            }
                            previous = colors
                        }
                        delay(if (motion && (config.mode == 2 || supportsRgb && config.mode in 3..15)) 50 else 600)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            applied = null
            result = t("O Android recusou a iluminação ou o teclado saiu.",
                "Android rejected lighting or the keyboard disconnected.")
        }
    }
    Fold(t("Iluminação de outros teclados", "Other keyboard lighting"), expandedInitially = device != null) {
        if (device == null) {
            Text(t("Nenhum teclado externo expôs controle de iluminação ao Android.",
                "No external keyboard exposed lighting controls to Android."))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                compatible.forEach { keyboard ->
                    Choice(keyboard.id == device.id, { selected = keyboard.descriptor }, { Text(keyboard.name) })
                }
            }
            Text(t("Efeito gerado pelo app · sessão temporária, sem mapa de teclas nem gravação no teclado.",
                "App-generated effect · temporary session, with no key mapping or onboard save."))
            if (!supportsRgb) Text(t(
                "Só brilho. Use Luz fixa, Apagado ou Respiração para variar a intensidade. As cores do teclado permanecem fixas.",
                "Brightness only. Use Static, Off or Breathing to vary intensity. Hardware colors stay fixed."
            ))
            Text(t("Use o rascunho atual ou selecione uma cena em Perfis.", "Use the current draft or choose a scene in Profiles."))
            Action({
                result = t("Enviando ao Android…", "Sending to Android…")
                applied = light
            }, enabled = !demo && !inUse && applied != light && (supportsRgb || light.mode in 0..2)) { Text(t("Aplicar pelo Android", "Apply via Android")) }
            if (applied != null) OutlineAction({
                applied = null
                result = t("Sessão encerrada.", "Session closed.")
            }) { Text(t("Parar", "Stop")) }
            if (result.isNotEmpty()) Text(result)
        }
    }
}
