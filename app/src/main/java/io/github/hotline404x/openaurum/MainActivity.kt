package io.github.hotline404x.openaurum

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var revision by mutableIntStateOf(0)
    private lateinit var controller: UsbController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        controller = UsbController(applicationContext) { runOnUiThread { revision++ } }
        setContent {
            val refresh = revision
            MaterialTheme(colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { Screen(controller, refresh) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        revision++
    }

    override fun onDestroy() {
        controller.close()
        super.onDestroy()
    }
}

@Composable
private fun Screen(usb: UsbController, revision: Int) {
    val context = LocalContext.current
    var red by remember { mutableFloatStateOf(1f) }
    var green by remember { mutableFloatStateOf(0f) }
    var blue by remember { mutableFloatStateOf(0f) }
    var confirm by remember { mutableStateOf(false) }
    val device = remember(revision) { usb.aurum }
    val devices = remember(revision) { usb.devices }
    val logs = remember(revision) { usb.log }
    val permission = device?.let(usb::hasPermission) == true
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.confirm_title)) },
            text = { Text(stringResource(R.string.confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    usb.setStatic((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.subtitle), style = MaterialTheme.typography.bodyMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(if (device != null) R.string.detected else R.string.not_detected),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(if (permission) R.string.permission_granted else R.string.permission_not_granted))
                if (device != null) {
                    Text(usb.describe(device), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = usb::requestPermission, enabled = !permission) {
                        Text(stringResource(R.string.grant_permission))
                    }
                    OutlinedButton(onClick = usb::readInfo, enabled = permission) {
                        Text(stringResource(R.string.read_info))
                    }
                } else {
                    Text(stringResource(R.string.connect_instructions))
                }
            }
        }
        if (devices.any { it != device }) {
            Text(stringResource(R.string.other_devices), style = MaterialTheme.typography.titleMedium)
            devices.filter { it != device }.forEach { Text(usb.describe(it), style = MaterialTheme.typography.bodySmall) }
        }
        Text(stringResource(R.string.color_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.color_explanation))
        Box(Modifier.fillMaxWidth().height(48.dp).background(Color(red, green, blue)))
        ColorSlider(stringResource(R.string.red), red) { red = it }
        ColorSlider(stringResource(R.string.green), green) { green = it }
        ColorSlider(stringResource(R.string.blue), blue) { blue = it }
        Button(onClick = { confirm = true }, enabled = permission) { Text(stringResource(R.string.test_color)) }
        Text(stringResource(R.string.logs), style = MaterialTheme.typography.titleLarge)
        Text(logs, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("OpenAurum USB", logs))
            }) { Text(stringResource(R.string.copy_logs)) }
            OutlinedButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, logs)
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_logs)))
            }) { Text(stringResource(R.string.share_logs)) }
        }
    }
}

@Composable
private fun ColorSlider(label: String, value: Float, change: (Float) -> Unit) {
    Text("$label: ${(value * 255).toInt()}")
    Slider(value = value, onValueChange = change)
}
