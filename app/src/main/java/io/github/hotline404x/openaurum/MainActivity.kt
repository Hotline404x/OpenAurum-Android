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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import android.view.KeyEvent
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var usb: UsbController
    private var tick by mutableIntStateOf(0)
    internal var testInput: ((KeyEvent) -> Boolean)? = null
    internal var clearInput: (() -> Unit)? = null
    private var active = false
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (active && hasWindowFocus() && testInput?.invoke(event) == true) return true
        return super.dispatchKeyEvent(event)
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) clearInput?.invoke()
    }
    override fun onPause() {
        active = false
        clearInput?.invoke()
        super.onPause()
    }
    override fun attachBaseContext(base: Context) {
        val lang = base.getSharedPreferences("settings", 0).getString("lang", "")!!
        val config = android.content.res.Configuration(base.resources.configuration)
        if (lang.isNotEmpty()) config.setLocale(Locale.forLanguageTag(lang))
        super.attachBaseContext(base.createConfigurationContext(config))
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        usb = UsbController(this) { runOnUiThread { tick++ } }
        usb.demo(getSharedPreferences("settings", 0).getBoolean("demo", false))
        val settings = getSharedPreferences("settings", 0)
        setContent {
            var manual by remember { mutableIntStateOf(settings.getInt("scale", 0)) }
            val density = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val scale = scalePercent(manual, maxWidth.value.toInt(), maxHeight.value.toInt())
                CompositionLocalProvider(LocalDensity provides Density(density.density * scale / 100f, density.fontScale)) {
                    Dashboard(usb, tick, manual, scale) {
                        manual = it
                        settings.edit().putInt("scale", it).apply()
                    }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); active = true; tick++ }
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
private fun Dashboard(usb: UsbController, tick: Int, manual: Int, scale: Int, setScale: (Int) -> Unit) {
    val ctx = LocalContext.current
    val settings = ctx.getSharedPreferences("settings", 0)
    val profiles = ctx.getSharedPreferences("profiles", 0)
    val pt = ctx.resources.configuration.locales[0].language == "pt"
    fun t(br: String, en: String) = if (pt) br else en
    fun notice(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_LONG).show()
    var dark by remember { mutableStateOf(settings.getBoolean("dark", true)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var draft by rememberSaveable { mutableStateOf(settings.getString("draft", null) ?: Lighting().json()) }
    val savedLight = remember(draft) { decode(draft) }
    var wheelPreview by remember { mutableStateOf<Int?>(null) }
    val light = wheelPreview?.let { savedLight.copy(color = it) } ?: savedLight
    fun update(value: Lighting) {
        draft = value.json()
        settings.edit().putString("draft", draft).apply()
    }
    var ink by rememberSaveable { mutableIntStateOf(light.color) }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var name by rememberSaveable { mutableStateOf("") }
    var saved by remember { mutableStateOf(profiles.all.keys.sorted()) }
    var dialog by rememberSaveable { mutableStateOf("") }
    val active = if (wheelPreview == null) profiles.all.keys.firstOrNull {
        profiles.getString(it, null) == draft
    } else null
    val inputs = rememberInputs()
    var testing by remember { mutableStateOf(false) }
    val devices = remember(tick, inputs) { usb.devices }
    val target = devices.singleOrNull { it.isV60() }
    val keyboards = inputs.filter { Role.KEYBOARD in it.roles }
    val keyboard = keyboards.singleOrNull()
    val layout = keyboard?.layoutSize() ?: if (keyboards.isEmpty() && target != null) LayoutSize.COMPACT else null
    val keyboardTitle = (if (pt) "Teclado" else "Keyboard") + (layout?.let { " " + it.percent } ?: "")
    val granted = target != null && usb.hasPermission(target)
    val status = when {
        devices.count { it.isV60() } > 1 -> t("Conecte apenas um V60", "Connect just one V60")
        target == null && keyboard != null -> keyboard.name + t(" • Entrada Android", " • Android input")
        target == null && keyboards.size > 1 -> t("Vários teclados detectados", "Multiple keyboards detected")
        devices.isEmpty() -> t("Nenhum USB visível", "No USB devices visible")
        target == null -> t("V60 ausente • RGB indisponível", "No V60 • RGB unavailable")
        usb.denied && !granted -> t("Permissão negada", "Permission denied")
        !granted -> t("Aguardando permissão", "Permission required")
        usb.failure != null -> t("Falha de comunicação", "Communication failed")
        usb.busy -> t("Comunicando…", "Working…")
        else -> t("V60 conectado", "V60 connected")
    }
    val titles = if (pt) listOf("Início", "Iluminação", "Teclado", "Perfis", "Configurações")
        else listOf("Home", "Lighting", "Keyboard", "Profiles", "Settings")
    val icons = listOf(Icons.Default.Home, Icons.Default.Star, Icons.Default.Edit, Icons.AutoMirrored.Filled.List, Icons.Default.Settings)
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
        if (testing) {
            KeyTester(inputs, pt) { testing = false }
            return@MaterialTheme
        }
        Surface(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.safeDrawingPadding().imePadding()) {
                val landscape = maxWidth > maxHeight
                val split = landscape && maxWidth >= 610.dp
                Column {
                    Row(Modifier.weight(1f)) {
                        if (landscape) {
                            Column(Modifier.width(62.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                                titles.forEachIndexed { i, title ->
                                    FilledTonalIconToggleButton(tab == i, { tab = i }) { Icon(icons[i], title) }
                                }
                            }
                        }
                        AnimatedContent(tab, Modifier.weight(1f).fillMaxHeight(), label = "page") { page ->
                            @Composable fun Overview() {
                                Text("OPENAURUM   /   " + keyboardTitle, style = MaterialTheme.typography.labelLarge, color = theme.primary)
                                Text(titles[page], style = MaterialTheme.typography.headlineSmall)
                                Text(if (usb.demo) t("Demonstração • USB bloqueado", "Demo • USB blocked") else status)
                                if (page == 0 || page == 2) {
                                    Button({ testing = true }) {
                                        Text(t("Teste em tela cheia", "Full screen test") + (layout?.let { " • " + it.percent } ?: ""))
                                    }
                                }
                                if (page == 4) {
                                    Panel(t("Escala da interface", "Interface scale") + " · $scale%") {
                                        Text(t("Automática", "Automatic"))
                                        Switch(manual == 0, { setScale(if (it) 0 else scale) })
                                        if (manual != 0) {
                                            var size by remember(manual) { mutableFloatStateOf(manual.toFloat()) }
                                            Text("70%   ·   ${size.roundToInt()}%   ·   130%")
                                            Slider(size, { size = it }, valueRange = 70f..130f, steps = 59,
                                                onValueChangeFinished = { setScale(size.roundToInt()) })
                                        }
                                    }
                                }
                                if (page == 0 && keyboard != null) {
                                    Panel(keyboardTitle + "  ·  ABNT2") {
                                        var live by remember(keyboard, tab) { mutableStateOf(false) }
                                        if (layout != null) {
                                            TestBoard(keyboard, live && tab == 0, layout == LayoutSize.COMPACT, false)
                                            OutlinedButton({ live = !live }) {
                                                Text(if (live) t("Encerrar teste", "Stop test")
                                                    else t("Testar teclas aqui", "Test keys here"))
                                            }
                                        } else Text(t("Escolha o tamanho no teste em tela cheia.", "Choose a layout in the full screen test."))
                                    }
                                }
                                if (page <= 2) {
                                    Panel(t("Prévia RGB do V60", "V60 RGB preview") + "  ·  " + modes[light.mode]) {
                                        if (page != 0 || keyboard == null) {
                                            Board(light, if (page == 2) selected else emptySet(), page == 2) { key ->
                                                selected = if (key in selected) selected - key else selected + key
                                            }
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
                                if (page == 3) {
                                    Panel(t("Salvar ajustes da prévia", "Save preview settings")) {
                                        OutlinedTextField(name, { name = it.take(48) }, label = { Text(t("Nome", "Name")) }, singleLine = true)
                                        Button({ dialog = "save" }, enabled = name.isNotBlank()) {
                                            Text(if (name.trim() in saved) t("Atualizar perfil", "Update profile") else t("Criar perfil", "Create profile"))
                                        }
                                        OutlinedButton({ open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text(t("Importar JSON", "Import JSON")) }
                                        OutlinedButton({ payload = draft; saveFile.launch("OpenAurum.json") }) { Text(t("Exportar prévia", "Export preview")) }
                                    }
                                }
                            }
                            @Composable fun Controls() {
                                if (page == 0 || page == 4) {
                                    Panel("USB  ·  OTG") {
                                        Text(status)
                                        Text(t("Se algum periférico sumir, confira OTG, cabos e alimentação do hub. Teste uma porta por vez.",
                                            "If devices disappear, check OTG, cables and hub power. Try one port at a time."))
                                        usb.failure?.let { Text(it, color = theme.error) }
                                        if (devices.isEmpty() && keyboards.isEmpty()) Text(t("Confira o adaptador, a alimentação e o modo OTG do celular.", "Check the adapter, power and OTG support."))
                                        OutlinedButton(onClick = usb::refresh) { Text(t("Procurar novamente", "Scan again")) }
                                        if (target != null) {
                                            Text(usb.describe(target))
                                            if (usb.log.isNotBlank()) Text(usb.log.lineSequence().last(), style = MaterialTheme.typography.bodySmall)
                                            Button(onClick = { if (granted) usb.readInfo() else usb.requestPermission() },
                                                enabled = !usb.demo && !usb.busy) {
                                                Text(ctx.getString(if (granted) R.string.read_info else R.string.grant_permission))
                                            }
                                        }
                                        devices.filter { it != target }.forEach { device ->
                                            var details by remember(device.deviceName, device.deviceId) { mutableStateOf(false) }
                                            val description = usb.describe(device)
                                            Text(if (details) description else description.substringBefore("\nInterface"))
                                            TextButton({ details = !details }) { Text(if (details) "−" else "+ Interfaces") }
                                        }
                                    }
                                    Panel(t("Entradas do Android", "Android inputs")) {
                                        Text(t("A mesma entrada pode aparecer também na lista USB.", "Inputs may also appear in the USB list."))
                                        inputs.forEach { Text(it.title(pt)) }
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
                                        if (!light.multi && light.mode != 0) Picker(light,
                                            preview = { wheelPreview = it }, update = ::update)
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
                                    Text("OpenAurum Hotline404x • Android Version " + BuildConfig.VERSION_NAME)
                                }
                            }
                            val gap = Arrangement.spacedBy(if (landscape) 8.dp else 14.dp)
                            val pane = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(if (landscape) 8.dp else 14.dp)
                            if (split && (page != 3 || saved.isNotEmpty())) {
                                Row(Modifier.fillMaxSize()) {
                                    Column(pane.weight(1f), verticalArrangement = gap) { Overview() }
                                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(8.dp),
                                        verticalArrangement = gap) { Controls() }
                                }
                            } else {
                                Column(pane.fillMaxWidth(), verticalArrangement = gap) {
                                    Overview()
                                    Controls()
                                }
                            }
                        }
                    }
                    if (!landscape) NavigationBar(windowInsets = WindowInsets(0)) {
                        titles.forEachIndexed { i, title ->
                            NavigationBarItem(tab == i, { tab = i }, icon = { Icon(icons[i], title) })
                        }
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
