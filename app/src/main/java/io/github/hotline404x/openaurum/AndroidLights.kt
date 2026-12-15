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

internal fun eligibleAndroidRgb(
    external: Boolean, keyboard: Boolean, vid: Int, pid: Int, keyboardLight: Boolean, rgb: Boolean
) = external && keyboard && !matchesV60(vid, pid) && keyboardLight && rgb

@RequiresApi(31)
private fun InputDevice.keyboardLeds(): List<Light> =
    lightsManager.lights.filter { light ->
        eligibleAndroidRgb(isExternal, supportsSource(InputDevice.SOURCE_KEYBOARD), vendorId, productId,
            light.type == Light.LIGHT_TYPE_KEYBOARD_BACKLIGHT, light.hasRgbControl())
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
    var applied by remember(device?.id, device?.descriptor, foreground, demo) { mutableStateOf<Lighting?>(null) }
    var result by remember(device?.descriptor) { mutableStateOf("") }
    val motion = LocalMotion.current
    fun t(br: String, en: String) = if (pt) br else en
    LaunchedEffect(applied, device?.id, device?.descriptor, motion, foreground, demo) {
        val config = applied ?: return@LaunchedEffect
        val target = device ?: return@LaunchedEffect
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
                        val colors = leds.indices.map { androidFrame(config, it, phase) }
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
                        delay(if (motion && config.mode in 2..15) 50 else 600)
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
    Fold(t("RGB de outros teclados", "Other keyboard RGB"), expandedInitially = device != null) {
        if (device == null) {
            Text(t("Nenhum teclado externo expôs iluminação RGB ao Android.",
                "No external keyboard exposed RGB lighting to Android."))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                compatible.forEach { keyboard ->
                    Choice(keyboard.id == device.id, { selected = keyboard.descriptor }, { Text(keyboard.name) })
                }
            }
            Text(t("Efeito gerado pelo app · sessão temporária, sem mapa de teclas nem gravação no teclado.",
                "App-generated effect · temporary session, with no key mapping or onboard save."))
            Text(t("Use o rascunho atual ou selecione uma cena em Perfis.", "Use the current draft or choose a scene in Profiles."))
            Action({
                result = t("Enviando ao Android…", "Sending to Android…")
                applied = light
            }, enabled = !demo && applied != light) { Text(t("Aplicar pelo Android", "Apply via Android")) }
            if (applied != null) OutlineAction({
                applied = null
                result = t("Sessão encerrada.", "Session closed.")
            }) { Text(t("Parar", "Stop")) }
            if (result.isNotEmpty()) Text(result)
        }
    }
}
