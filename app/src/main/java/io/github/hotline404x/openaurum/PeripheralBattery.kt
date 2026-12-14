package io.github.hotline404x.openaurum

import android.hardware.BatteryState
import android.hardware.input.InputManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.*
import kotlin.math.roundToInt

internal data class Charge(val percent: Int?, val status: Int)

internal fun charge(present: Boolean, fraction: Float, status: Int): Charge? {
    if (!present) return null
    val percent = fraction.takeIf { it in 0f..1f }?.let { (it * 100).roundToInt() }
    return Charge(percent, status)
}

internal fun Peripheral.sameInput(number: Int, vendor: Int, product: Int, label: String) =
    id == number && vid == vendor && pid == product && name == label

@RequiresApi(31)
private fun readCharge(manager: InputManager, device: Peripheral): Charge? {
    return try {
        val input = manager.getInputDevice(device.id) ?: return null
        if (!device.sameInput(input.id, input.vendorId, input.productId, input.name)) return null
        val state = input.batteryState
        if (!state.isPresent) return null
        charge(true, state.capacity, state.status)
    } catch (_: RuntimeException) {
        // Input service unavailable or device detached during a query.
        null
    }
}

@Composable
internal fun PeripheralBattery(device: Peripheral, pt: Boolean) {
    fun t(a: String, b: String) = if (pt) a else b
    val label = t("Bateria", "Battery")
    if (Build.VERSION.SDK_INT < 31) {
        Text(label + t(" • requer Android 12 ou superior", " • requires Android 12 or later"))
        return
    }
    val manager = LocalContext.current.getSystemService(InputManager::class.java) ?: return
    var result by remember(device) { mutableStateOf<Charge?>(null) }
    var checking by remember(device) { mutableStateOf(true) }
    var refresh by remember(device) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(device, refresh) {
        val job = scope.launch {
            while (isActive) {
                checking = true
                result = withContext(Dispatchers.IO) { readCharge(manager, device) }
                checking = false
                delay(60_000)
            }
        }
        onPauseOrDispose { job.cancel() }
    }
    val level = result?.percent
    val state = when (result?.status) {
        BatteryState.STATUS_CHARGING -> t("Carregando", "Charging")
        BatteryState.STATUS_FULL -> t("Carga completa", "Full")
        BatteryState.STATUS_DISCHARGING -> t("Em uso", "Discharging")
        BatteryState.STATUS_NOT_CHARGING -> t("Sem carregar", "Not charging")
        else -> null
    }
    val low = level != null && level <= 20 && result?.status != BatteryState.STATUS_CHARGING &&
        result?.status != BatteryState.STATUS_FULL
    val color = if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val info = listOfNotNull(level?.let { "$it%" }, state, if (low) t("Baixa", "Low") else null)
            Text(label + "  ·  " + info.joinToString("  ·  ").ifEmpty {
                if (checking) "…" else t("Indisponível", "Unavailable")
            }, Modifier.weight(1f), color = color)
            TextButton({ refresh++ }, enabled = !checking) { Text(t("Atualizar", "Refresh")) }
        }
        if (level != null) LinearProgressIndicator(progress = { level / 100f },
            modifier = Modifier.fillMaxWidth().height(6.dp), color = color)
        else if (!checking) Text(t("O Android não informou a porcentagem. Se estiver usando um receptor, tente Bluetooth.",
            "Android did not report a percentage. If using a receiver, try Bluetooth."),
            style = MaterialTheme.typography.bodySmall)
    }
}
