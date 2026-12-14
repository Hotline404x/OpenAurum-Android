package io.github.hotline404x.openaurum

import android.content.*
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var usb: UsbController
    private var tick by mutableIntStateOf(0)
    override fun attachBaseContext(base: Context) {
        val lang = base.getSharedPreferences("settings", 0).getString("lang", "")!!
        val config = android.content.res.Configuration(base.resources.configuration)
        if (lang.isNotEmpty()) config.setLocale(Locale.forLanguageTag(lang))
        super.attachBaseContext(base.createConfigurationContext(config))
    }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        usb = UsbController(this) { runOnUiThread { tick++ } }
        usb.demo(getSharedPreferences("settings", 0).getBoolean("demo", false))
        setContent { Dashboard(usb, tick) }
    }
    override fun onResume() { super.onResume(); tick++ }
    override fun onDestroy() { usb.close(); super.onDestroy() }
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Dashboard(usb: UsbController, tick: Int) {
    val ctx = LocalContext.current
    val settings = ctx.getSharedPreferences("settings", 0)
    val profiles = ctx.getSharedPreferences("profiles", 0)
    val pt = ctx.resources.configuration.locales[0].language == "pt"
    fun t(br: String, en: String) = if (pt) br else en
    fun notice(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_LONG).show()
    var dark by remember { mutableStateOf(settings.getBoolean("dark", true)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var draft by rememberSaveable { mutableStateOf(settings.getString("draft", null) ?: Lighting().json()) }
    val light = remember(draft) { decode(draft) }
    fun update(value: Lighting) {
        draft = value.json()
        settings.edit().putString("draft", draft).apply()
    }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var name by rememberSaveable { mutableStateOf("") }
    var saved by remember { mutableStateOf(profiles.all.keys.sorted()) }
    var dialog by rememberSaveable { mutableStateOf("") }
    val active = profiles.all.keys.firstOrNull { profiles.getString(it, null) == draft }
    val devices = remember(tick) { usb.devices }
    val target = devices.singleOrNull { it.vendorId == Protocol.VENDOR_ID && it.productId == Protocol.PRODUCT_ID }
    val granted = target != null && usb.hasPermission(target)
    val status = when {
        devices.isEmpty() -> t("Nenhum USB visível", "No USB devices visible")
        target == null -> t("USB incompatível", "Unsupported USB")
        usb.denied && !granted -> t("Permissão negada", "Permission denied")
        !granted -> t("Aguardando permissão", "Permission required")
        usb.failure != null -> t("Falha de comunicação", "Communication failed")
        usb.busy -> t("Comunicando…", "Working…")
        else -> t("V60 conectado", "V60 connected")
    }
    val titles = if (pt) listOf("Início", "Iluminação", "Teclado", "Perfis", "Configurações")
        else listOf("Home", "Lighting", "Keyboard", "Profiles", "Settings")
    val icons = listOf(Icons.Default.Home, Icons.Default.Star, Icons.Default.Edit, Icons.Default.List, Icons.Default.Settings)
    var payload by rememberSaveable { mutableStateOf("") }
    val saveFile = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching { checkNotNull(ctx.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(payload) } }
            .onFailure { notice(t("Erro ao gravar", "Save failed")) }
    }
    val saveText = rememberLauncherForActivityResult(CreateDocument("text/plain")) { uri ->
        if (uri != null) runCatching { checkNotNull(ctx.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(payload) } }
            .onFailure { notice(t("Erro ao gravar", "Save failed")) }
    }
    val open = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val reader = checkNotNull(ctx.contentResolver.openInputStream(uri)).bufferedReader()
            val text = reader.use { input ->
                val buffer = CharArray(32769)
                var count = 0
                while (count < buffer.size) {
                    val n = input.read(buffer, count, buffer.size - count)
                    if (n < 0) break
                    count += n
                }
                String(buffer, 0, count)
            }
            update(decode(text))
            name = ""
            notice(t("Prévia importada. Dê um nome e salve.", "Preview imported. Name and save it."))
        }.onFailure { notice(t("Perfil inválido", "Invalid profile")) }
    }
    val theme = if (dark) darkColorScheme(primary = Color(0xff63eada), background = Color(0xff0c0e16),
        surface = Color(0xff111520), surfaceVariant = Color(0xff1b2030), onPrimary = Color(0xff003732))
        else lightColorScheme(primary = Color(0xff00685e))
    MaterialTheme(colorScheme = theme) {
        Scaffold(bottomBar = {
            NavigationBar {
                titles.forEachIndexed { i, title ->
                    NavigationBarItem(tab == i, { tab = i }, icon = { Icon(icons[i], title) },
                        label = { Text(title) }, alwaysShowLabel = false)
                }
            }
        }) { padding ->
            AnimatedContent(tab, Modifier.padding(padding), label = "page") { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("OPENAURUM   /   V60", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                    Text(titles[page], style = MaterialTheme.typography.headlineMedium)
                    Text(if (usb.demo) t("Demonstração • USB bloqueado", "Demo • USB blocked") else status)
                    if (page == 0 || page == 4) {
                        Panel("USB  ·  OTG") {
                            Text(status)
                            usb.failure?.let { Text(it, color = theme.error) }
                            if (devices.isEmpty()) Text(t("Confira o adaptador, a alimentação e o modo OTG do celular.", "Check the adapter, power and OTG support."))
                            OutlinedButton(onClick = usb::refresh) { Text(t("Procurar novamente", "Scan again")) }
                            if (target != null) {
                                Text(usb.describe(target))
                                if (usb.log.isNotBlank()) Text(usb.log.lineSequence().last(), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { if (granted) usb.readInfo() else usb.requestPermission() },
                                    enabled = !usb.demo && !usb.busy) {
                                    Text(ctx.getString(if (granted) R.string.read_info else R.string.grant_permission))
                                }
                            }
                            devices.filter { it != target }.forEach { Text(usb.describe(it)) }
                        }
                    }
                    if (page <= 2) {
                        Panel(t("Prévia local", "Local preview") + "  ·  " + modes[light.mode]) {
                            Board(light, if (page == 2) selected else emptySet(), page == 2) { key ->
                                selected = if (key in selected) selected - key else selected + key
                            }
                            Text(t("Perfil", "Profile") + " • " + (active ?: t("Rascunho", "Draft")))
                            Text(if (usb.applied == light && !usb.demo) t("Última gravação confirmada", "Last write confirmed")
                                else t("Prévia aproximada • sem envio automático", "Approximate preview • no auto-send"))
                            if (page == 0) {
                                Text(t("Modo demonstração", "Demo mode"))
                                Switch(usb.demo, { usb.demo(it); settings.edit().putBoolean("demo", it).apply() }, enabled = !usb.busy)
                            }
                            if (page == 0) Button({ tab = 1 }) { Text(titles[1]) }
                        }
                    }
                    if (page == 1) {
                        Panel(t("Efeito", "Effect")) {
                            var expanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton({ expanded = true }) { Text(modes[light.mode] + "  ▾") }
                                DropdownMenu(expanded, { expanded = false }) {
                                    modes.forEachIndexed { i, mode ->
                                        DropdownMenuItem(text = { Text("$i  $mode") }, onClick = {
                                            update(light.copy(mode = i)); expanded = false
                                        })
                                    }
                                }
                            }
                            if (light.mode in 1..15 && light.mode !in 3..4) {
                                Text(t("Multicolorido", "Multicolor"))
                                Switch(light.rainbow, { update(light.copy(rainbow = it)) })
                            }
                            if (!light.multi && light.mode != 0) Picker(light, ::update)
                            if (light.mode != 0) {
                                Text(t("Brilho", "Brightness") + " • " + light.level * 10 + "%")
                                Slider(light.level / 10f, { update(light.copy(level = (it * 10).roundToInt())) }, steps = if (light.multi) 3 else 9)
                            }
                            if (light.mode in 2..15) {
                                Text(t("Velocidade", "Speed") + " • " + light.speed)
                                Slider(light.speed / 2f, { update(light.copy(speed = (it * 2).roundToInt())) }, steps = 1)
                            }
                        }
                        Panel(t("Cenas por tecla", "Per-key scenes")) {
                            listOf(t("Aurora", "Aurora"), t("Pôr do sol", "Sunset"), t("Oceano", "Ocean")).forEachIndexed { i, label ->
                                OutlinedButton({
                                    update(light.copy(mode = 16, paint = keys.associateWith {
                                        hue(listOf(140f, 320f, 180f)[i] + (it % 21) * listOf(9f, 5f, 3f)[i])
                                    }))
                                }) { Text(label) }
                            }
                        }
                    }
                    if (page == 2) {
                        Panel(t("Deslize o teclado e toque nas teclas", "Scroll the board and tap keys")) {
                            Text(t("Selecionadas", "Selected") + " • " + selected.size)
                            OutlinedButton({ selected = emptySet() }) { Text(t("Limpar seleção", "Clear selection")) }
                            var ink by rememberSaveable { mutableIntStateOf(light.color) }
                            Picker(light.copy(color = ink)) { ink = it.color }
                            Button({
                                val previous = keys.associateWith { light.paint[it] ?: light.color }
                                update(light.copy(mode = 16, paint = previous + selected.associateWith { ink }))
                            }, enabled = selected.isNotEmpty()) { Text(t("Pintar na prévia", "Paint preview")) }
                        }
                    }
                    if (page in 1..2) {
                        Button({ dialog = "apply" }, enabled = granted && !usb.demo && !usb.busy,
                            modifier = Modifier.fillMaxWidth()) { Text(t("Aplicar no teclado", "Apply to keyboard")) }
                        if (!granted) TextButton({ tab = 0 }) { Text(t("Ver conexão USB", "Check USB connection")) }
                        usb.failure?.let { Text(it, color = theme.error) }
                    }
                    if (page == 3) {
                        Panel(t("Salvar ajustes da prévia", "Save preview settings")) {
                            OutlinedTextField(name, { name = it.take(48) }, label = { Text(t("Nome", "Name")) }, singleLine = true)
                            Button({ dialog = "save" }, enabled = name.isNotBlank()) {
                                Text(if (name.trim() in saved) t("Atualizar perfil", "Update profile") else t("Criar perfil", "Create profile"))
                            }
                            OutlinedButton({ open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text(t("Importar JSON", "Import JSON")) }
                            OutlinedButton({ payload = draft; saveFile.launch("OpenAurum.json") }) { Text(t("Exportar prévia", "Export preview")) }
                        }
                        saved.forEach { profile ->
                            Panel(profile) {
                                Button({ name = profile; update(decode(profiles.getString(profile, "")!!)); tab = 1 }) { Text(t("Carregar e editar", "Load and edit")) }
                                TextButton({ name = profile; dialog = "delete" }) { Text(t("Excluir", "Delete")) }
                            }
                        }
                    }
                    if (page == 4) {
                        Panel(t("Preferências", "Preferences")) {
                            Text(t("Demonstração", "Demo"))
                            Switch(usb.demo, { usb.demo(it); settings.edit().putBoolean("demo", it).apply() }, enabled = !usb.busy)
                            Text(t("Tema escuro", "Dark theme"))
                            Switch(dark, { dark = it; settings.edit().putBoolean("dark", it).apply() })
                            OutlinedButton({
                                settings.edit().putString("lang", if (pt) "en" else "pt-BR").apply()
                                (ctx as ComponentActivity).recreate()
                            }) { Text(if (pt) "English" else "Português (Brasil)") }
                        }
                        Panel(t("Método • USB nativo", "Method • Native USB")) {
                            val state = runCatching {
                                when {
                                    !Shizuku.pingBinder() -> t("Serviço indisponível", "Service unavailable")
                                    Shizuku.checkSelfPermission() == 0 -> t("Permissão concedida", "Permission granted")
                                    else -> t("Sem permissão", "Permission not granted")
                                }
                            }.getOrDefault(t("Indisponível", "Unavailable"))
                            Text("Shizuku • $state")
                            Text(t("O acesso HID via ADB não foi confirmado. Apenas USB Host está disponível.", "HID access over ADB is unverified. Only USB Host is available."))
                        }
                        Panel(t("Diagnóstico", "Diagnostics")) {
                            val report = usb.report()
                            OutlinedButton({ ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("OpenAurum", report)) }) { Text(ctx.getString(R.string.copy_logs)) }
                            OutlinedButton({ ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report), "OpenAurum")) }) { Text(ctx.getString(R.string.share_logs)) }
                            OutlinedButton({ payload = report; saveText.launch("OpenAurum.txt") }) { Text("TXT") }
                            OutlinedButton({ payload = JSONObject().put("report", report).toString(); saveFile.launch("OpenAurum-log.json") }) { Text("JSON") }
                            TextButton(usb::clear) { Text(t("Limpar registros", "Clear logs")) }
                            Text(usb.log, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("OpenAurum Android 0.2.0 • GPL-3.0\nOpenAurum • its-danilo")
                    }
                }
            }
        }
        if (dialog.isNotEmpty()) AlertDialog(onDismissRequest = { dialog = "" },
            title = { Text(when (dialog) {
                "apply" -> t("Gravar iluminação na memória do V60?", "Save lighting to V60 memory?")
                "delete" -> t("Excluir perfil?", "Delete profile?")
                else -> t("Salvar perfil?", "Save profile?")
            }) },
            text = { Text(if (dialog == "apply") modes[light.mode] + t(" • Teste experimental. Mantenha o cabo conectado.", " • Experimental. Keep cable connected.") else name.trim()) },
            confirmButton = { TextButton({
                when (dialog) {
                    "apply" -> usb.apply(light)
                    "delete" -> profiles.edit().remove(name.trim()).apply()
                    "save" -> profiles.edit().putString(name.trim(), draft).apply()
                }
                saved = profiles.all.keys.sorted()
                dialog = ""
            }) { Text(t("Confirmar", "Confirm")) } },
            dismissButton = { TextButton({ dialog = "" }) { Text(ctx.getString(R.string.cancel)) } })
    }
}
