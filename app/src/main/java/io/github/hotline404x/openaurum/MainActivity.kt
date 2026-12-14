package io.github.hotline404x.openaurum

import android.content.*
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.graphics.Brush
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
    internal lateinit var capture: MouseCapture
    private var tick by mutableIntStateOf(0)
    internal var testInput: ((KeyEvent) -> Boolean)? = null
    internal var clearInput: (() -> Unit)? = null
    private var active = false
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (active && ::capture.isInitialized && capture.button(event)) return true
        if (active && hasWindowFocus() && testInput?.invoke(event) == true) return true
        return super.dispatchKeyEvent(event)
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) clearInput?.invoke()
    }
    override fun onPause() {
        active = false
        if (::capture.isInitialized && capture.running) capture.stop(MouseCapture.Phase.LOST)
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
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        window.setBackgroundDrawableResource(R.color.launch_bg)
        usb = UsbController(this) { runOnUiThread { tick++ } }
        usb.demo(getSharedPreferences("settings", 0).getBoolean("demo", false))
        val settings = getSharedPreferences("settings", 0)
        capture = MouseCapture(this)
        val compose = androidx.compose.ui.platform.ComposeView(this)
        capture.addView(compose)
        setContentView(capture)
        compose.setContent {
            var style by remember { mutableStateOf(settings.appearance()) }
            var manual by remember { mutableIntStateOf(settings.getInt("scale", 0)) }
            val density = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val scale = scalePercent(manual, maxWidth.value.toInt(), maxHeight.value.toInt())
                val motion = motionEnabled() && style.motion > 0
                CompositionLocalProvider(LocalMotion provides motion, LocalStyle provides style,
                    LocalDensity provides Density(density.density * scale / 100f, density.fontScale)) {
                    key(settings.getInt("epoch", 0)) { Dashboard(usb, tick, manual, scale, { style = it; it.save(settings) }) {
                        manual = it
                        settings.edit().putInt("scale", it).apply()
                    }
                    }
                }
                var opening by remember { mutableStateOf(savedInstanceState == null && motion) }
                if (opening) {
                    if (motion) LaunchArtwork { opening = false }
                    else SideEffect { opening = false }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); active = true; usb.resumePermission(); tick++ }
    override fun onDestroy() { usb.close(); super.onDestroy() }
}

@Composable
internal fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    val style = LocalStyle.current
    val palette = MaterialTheme.colorScheme
    val finish = if(style.glass) Modifier.background(Brush.linearGradient(listOf(
        Color.White.copy(alpha=.15f), palette.primary.copy(alpha=.06f),Color.Transparent,
        palette.primary.copy(alpha=.09f)))) else Modifier
    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceVariant.copy(
            alpha=style.opacity/100f * if(style.glass) .78f else 1f), contentColor=palette.onSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .13f))) {
        Column(finish.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Dashboard(usb: UsbController, tick: Int, manual: Int, scale: Int, changeStyle: (Appearance)->Unit, setScale: (Int) -> Unit) {
    val ctx = LocalContext.current
    val settings = ctx.getSharedPreferences("settings", 0)
    val profiles = ctx.getSharedPreferences("profiles", 0)
    val pt = ctx.resources.configuration.locales[0].language == "pt"
    fun t(br: String, en: String) = if (pt) br else en
    fun notice(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_LONG).show()
    val style = LocalStyle.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var draft by rememberSaveable { mutableStateOf(settings.getString("draft", null) ?: Lighting().json()) }
    val light = remember(draft) { decode(draft) }
    val spin = remember(light.previewOnly) { SpinCursor() }
    val wheelPreview = remember { mutableStateOf<Int?>(null) }
    fun update(value: Lighting) {
        draft = value.json()
        settings.edit().putString("draft", draft).apply()
    }
    var ink by rememberSaveable { mutableIntStateOf(light.color) }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var name by rememberSaveable { mutableStateOf("") }
    var saved by remember { mutableStateOf(profiles.all.keys.sorted()) }
    var dialog by remember { mutableStateOf("") }
    val active = remember(draft, saved, dialog) {
        saved.firstOrNull { profiles.getString(it, null) == draft }
    }
    val inputs = rememberInputs()
    var mouseSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var calibrating by remember { mutableStateOf(false) }
    var mouseTest by remember { mutableStateOf<Peripheral?>(null) }
    var testId by remember { mutableStateOf<Int?>(null) }
    var testing by remember { mutableStateOf(false) }
    val inputV60 = inputs.any { Role.KEYBOARD in it.roles && matchesV60(it.vid, it.pid) }
    var pendingLight by remember { mutableStateOf<Lighting?>(null) }
    var pendingTest by remember { mutableStateOf<Probe?>(null) }
    var pendingRevision by remember { mutableIntStateOf(-1) }
    var pendingId by remember { mutableStateOf<Int?>(null) }
    val devices = remember(tick, inputs) { usb.devices }
    val target = devices.singleOrNull { it.isV60() }
    fun confirmWrite(value: Lighting, test: Probe? = null) {
        pendingRevision = usb.revision
        pendingId = target?.deviceId
        pendingLight = value
        pendingTest = test
        dialog = "apply"
    }
    val keyboards = inputs.filter { Role.KEYBOARD in it.roles }
    val keyboard = keyboards.singleOrNull()
    val layout = if (target != null) LayoutSize.COMPACT else keyboard?.layoutSize()
    val keyboardTitle = if (target != null) "Aurum V60 • 60%" else
        (if (pt) "Teclado" else "Keyboard") + (layout?.let { " " + it.percent } ?: "")
    val granted = remember(tick, target) { target != null && usb.hasPermission(target) }
    val canWrite = granted && target != null && usb.canWrite(target)
    val offer = granted && target != null && usb.canTestExclusive(target)
    val link = linkState(usb.demo, granted, usb.requesting, usb.denied, usb.busy,
        usb.failure != null, canWrite, canWrite && usb.applied == light)
    val status = when {
        devices.count { it.isV60() } > 1 -> t("Conecte apenas um V60", "Connect just one V60")
        offer && !usb.busy -> t("Interface 2 • acesso normal recusado", "Interface 2 • normal access refused")
        target != null -> when (link) {
            LinkState.DEMO -> t("V60 detectado • demonstração ativa", "V60 detected • demo enabled")
            LinkState.DETECTED -> t("V60 detectado • autorize o USB", "V60 detected • authorize USB")
            LinkState.REQUESTING -> t("Confirme a permissão no Android", "Confirm permission in Android")
            LinkState.DENIED -> t("V60 detectado • permissão negada", "V60 detected • permission denied")
            LinkState.AUTHORIZED -> t("USB autorizado • teste a conexão", "USB authorized • test connection")
            LinkState.BUSY -> t("Comunicando com o V60…", "Communicating with V60…")
            LinkState.FAILED -> t("USB autorizado • falha de comunicação", "USB authorized • communication failed")
            LinkState.VERIFIED -> t("V60 respondeu • firmware ", "V60 responded • firmware ") + usb.firmware
            LinkState.APPLIED -> t("V60 confirmou o modo ", "V60 confirmed mode ") + effectName(light.mode, pt)
        }
        inputV60 -> t("V60 só como entrada • sem acesso USB", "V60 input only • no USB access")
        keyboard != null -> keyboard.name + t(" • Entrada Android", " • Android input")
        keyboards.size > 1 -> t("Vários teclados detectados", "Multiple keyboards detected")
        devices.isEmpty() -> t("Nenhum USB visível", "No USB devices visible")
        else -> t("V60 ausente • RGB indisponível", "No V60 • RGB unavailable")
    }
    // Offer once per normal refusal. Never auto-confirm or replay a pending write.
    var shownOffer by remember { mutableIntStateOf(0) }
    LaunchedEffect(offer, usb.offerNumber, usb.busy, dialog, testing) {
        if (offer && !usb.busy && dialog.isEmpty() && !testing && usb.offerNumber != shownOffer) {
            shownOffer = usb.offerNumber
            pendingId = target?.deviceId
            pendingRevision = usb.revision
            pendingLight = null
            pendingTest = null
            dialog = "exclusive"
        }
    }
    LaunchedEffect(target?.deviceName, granted, usb.demo, usb.revision, canWrite) {
        if (dialog == "exclusive" && (!granted || usb.demo || pendingRevision != usb.revision ||
            target == null || pendingId != target.deviceId || !usb.canTestExclusive(target))) dialog = ""
        if (dialog == "apply" && (!canWrite || usb.demo || pendingRevision != usb.revision || pendingLight == null || pendingId != target?.deviceId)) dialog = ""
    }
    val titles = if (pt) listOf("Início", "Iluminação", "Teclado", "Perfis", "Configurações", "Mouse")
        else listOf("Home", "Lighting", "Keyboard", "Profiles", "Settings", "Mouse")
    val icons = listOf(Icons.Default.Home, Icons.Default.Star, Icons.Default.Edit, Icons.AutoMirrored.Filled.List, Icons.Default.Settings, mouseIcon)
    val navigation = listOf(0, 1, 2, 5, 3, 4)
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
    val theme = remember(style.theme,style.accent) { style.colors() }
    MaterialTheme(colorScheme = theme) {
        if (mouseTest != null) {
            val mouse = inputs.firstOrNull { it.id == mouseTest?.id && it.vid == mouseTest?.vid &&
                it.pid == mouseTest?.pid && Role.MOUSE in it.roles }
            if (mouse == null) LaunchedEffect(Unit) {
                mouseTest = null
                calibrating = false
                notice(t("Mouse desconectado", "Mouse disconnected"))
            } else MouseLab(mouse, (ctx as MainActivity).capture, pt, calibrating) { mouseTest = null; calibrating = false }
            return@MaterialTheme
        }
        if (testing) {
            KeyTester(inputs, pt, testId) { testing = false; testId = null }
            return@MaterialTheme
        }
        val motion = LocalMotion.current
        Surface(Modifier.fillMaxSize(), color = theme.background) {
            val background = if(style.gradient) Modifier.background(Brush.linearGradient(
                listOf(Color(0x25ff0088),Color(0x200088ff),Color(0x2100ffbb)))) else Modifier
            BoxWithConstraints(background.safeDrawingPadding().imePadding()) {
                val landscape = maxWidth > maxHeight
                val split = landscape && maxWidth >= 610.dp
                Column {
                    Row(Modifier.weight(1f)) {
                        if (landscape) {
                            Column(Modifier.width(62.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                                navigation.forEach { i ->
                                    val zoom by animateFloatAsState(if (tab == i && motion) 1f + .0012f * style.motion else 1f,
                                        tween(80), label = "tab")
                                    FilledTonalIconToggleButton(tab == i, { tab = i },
                                        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                            checkedContainerColor = theme.primary, checkedContentColor = theme.onPrimary)) {
                                        Icon(icons[i], titles[i], Modifier.graphicsLayer { scaleX = zoom; scaleY = zoom })
                                    }
                                }
                            }
                        }
                        // Dispose the old page immediately. Keep only one layout and draw pass.
                        key(tab) {
                            val page = tab
                            val pageModifier = Modifier.weight(1f).fillMaxHeight().pageEntrance()
                            @Composable fun Overview() {
                                Text("OPENAURUM   /   " + keyboardTitle, style = MaterialTheme.typography.labelLarge, color = theme.primary)
                                Text(titles[page], style = MaterialTheme.typography.headlineSmall)
                                Crossfade(if (usb.demo) t("Demonstração • USB bloqueado", "Demo • USB blocked") else status,
                                    animationSpec = tween(140), label = "status") { Text(it) }
                                if (page == 0 || page == 2) {
                                    Action({ testing = true }) {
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
                                if (page == 0) {
                                    val items = remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }
                                    DeviceCenter(items, pt, { mouseTest = it }, { testId = it; testing = true }, { tab = 1 })
                                }
                                if (page == 4) {
                                    Panel(t("Mouse • DPI e ponteiro", "Mouse • DPI and pointer")) {
                                        MouseDpi(inputs, devices, pt) { mouseTest = it }
                                        LabelAction({ tab = 5 }) { Text(t("Abrir menu do mouse", "Open mouse menu")) }
                                    }
                                }
                                if (page == 0 && keyboard != null) {
                                    Panel((keyboard.layoutSize()?.percent ?: keyboard.name) + "  ·  ABNT2") {
                                        var live by remember(keyboard, tab) { mutableStateOf(false) }
                                        if (keyboard.layoutSize() != null) {
                                            TestBoard(keyboard, live && tab == 0, keyboard.layoutSize() == LayoutSize.COMPACT, false, pt)
                                            OutlineAction({ live = !live }) {
                                                Text(if (live) t("Encerrar teste", "Stop test")
                                                    else t("Testar teclas aqui", "Test keys here"))
                                            }
                                        } else Text(t("Escolha o tamanho no teste em tela cheia.", "Choose a layout in the full screen test."))
                                    }
                                }
                                if (page <= 2) {
                                    Panel(t("Prévia RGB do V60", "V60 RGB preview") + "  ·  " + effectName(light.mode, pt)) {
                                        if (light.previewOnly) Text(t("Giro de uma cor • só na prévia", "Single-color Spin • preview only"), color = theme.primary)
                                        if (page != 0 || keyboard == null) {
                                            Board(light, if (page == 2) selected else emptySet(), page == 2, wheelPreview, spin) { key ->
                                                selected = if (key in selected) selected - key else selected + key
                                            }
                                        }
                                        @Composable fun ProfileStatus() {
                                            val previewing by remember { derivedStateOf { wheelPreview.value != null } }
                                            Text(t("Perfil", "Profile") + " • " + (active?.takeUnless { previewing } ?: t("Rascunho", "Draft")))
                                            Text(if (link == LinkState.APPLIED && target != null && !previewing) t("Última gravação confirmada", "Last write confirmed")
                                                else t("Prévia aproximada • sem envio automático", "Approximate preview • no auto-send"))
                                        }
                                        ProfileStatus()
                                        if (page == 0) {
                                            Text(t("Modo demonstração", "Demo mode"))
                                            Switch(usb.demo, { usb.demo(it); settings.edit().putBoolean("demo", it).apply() }, enabled = !usb.busy)
                                        }
                                        if (page == 0) Action({ tab = 1 }) { Text(titles[1]) }
                                    }
                                }
                                if (page == 3) {
                                    Panel(t("Salvar ajustes da prévia", "Save preview settings")) {
                                        OutlinedTextField(name, { name = it.take(48) }, label = { Text(t("Nome", "Name")) }, singleLine = true)
                                        Action({ dialog = "save" }, enabled = validProfileName(name.trim())) {
                                            Text(if (name.trim() in saved) t("Atualizar perfil", "Update profile") else t("Criar perfil", "Create profile"))
                                        }
                                        OutlineAction({ open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text(t("Importar JSON", "Import JSON")) }
                                        OutlineAction({ payload = draft; saveFile.launch("OpenAurum.json") }) { Text(t("Exportar prévia", "Export preview")) }
                                    }
                                }
                            }
                            @Composable fun Controls() {
                                if (page == 0) StatusPanel(pt,devices.size,inputs,status,active,
                                    usb.lastCommand,usb.activeMode,usb.demo)
                                if (target != null && page != 3) {
                                    Panel(status) {
                                        if (usb.demo) {
                                            Action({
                                                usb.demo(false)
                                                settings.edit().putBoolean("demo", false).apply()
                                            }, enabled = !usb.busy) {
                                                Text(t("Sair da demonstração", "Exit demo"))
                                            }
                                        } else {
                                            if (!granted) {
                                                Text(t("Só a prévia muda sem permissão. Ao permitir, o app testa o V60 sem gravar.",
                                                    "Preview only. Grant access to test the V60 without writing."))
                                                Action(usb::requestPermission, enabled = !usb.busy) {
                                                    Text(if (usb.requesting || usb.denied) t("Pedir permissão novamente", "Request permission again")
                                                        else t("Autorizar USB e testar V60", "Authorize USB and test V60"))
                                                }
                                            } else {
                                                if (offer) {
                                                    Text(t("A tentativa normal falhou. Confirme o teste de leitura para verificar o acesso exclusivo.",
                                                        "Normal access failed. Confirm the read test to check exclusive access."))
                                                    Action({
                                                        pendingId = target.deviceId
                                                        pendingRevision = usb.revision
                                                        dialog = "exclusive"
                                                    }, enabled = !usb.busy) {
                                                        Text(t("Testar acesso exclusivo • somente leitura",
                                                            "Test exclusive access • read only"))
                                                    }
                                                } else if (usb.exclusive(target)) {
                                                    Text(t("Acesso exclusivo disponível • apenas interface 2",
                                                        "Exclusive access available • interface 2 only"))
                                                    Action(usb::disableExclusive, enabled = !usb.busy, style = ActionStyle.Outline) {
                                                        Text(t("Desativar acesso exclusivo", "Disable exclusive access"))
                                                    }
                                                }
                                                if (page in 1..2 && canWrite && !light.previewOnly) {
                                                    Action({ confirmWrite(light) }, enabled = !usb.busy,
                                                        modifier = Modifier.fillMaxWidth()) {
                                                        Text(t("Aplicar no teclado", "Apply to keyboard") + " • " + effectName(light.mode, pt))
                                                    }
                                                }
                                                Action(usb::readInfo, enabled = !usb.busy, style = ActionStyle.Outline) {
                                                    Text(if (offer) t("Repetir só o acesso normal", "Retry normal access only")
                                                        else t("Testar conexão • somente leitura", "Test connection • read only"))
                                                }
                                                if (usb.lastExclusive.isNotEmpty()) {
                                                    Text(t("Último teste exclusivo", "Last exclusive test") + " • " + usb.lastExclusive)
                                                }
                                                if (!canWrite && !usb.busy && !light.previewOnly) {
                                                    Text(t("Aplicar será liberado após ler firmware e modo.",
                                                        "Apply becomes available after reading firmware and mode."))
                                                }
                                                if (page == 0 || page == 4) {
                                                    LabelAction({ tab = 1 }) { Text(t("Abrir iluminação", "Open lighting")) }
                                                }
                                                usb.activeMode?.let { Text(t("Último modo lido • ", "Last mode read • ") + effectName(it, pt)) }
                                            }
                                            if (usb.result.isNotEmpty() && usb.failure == null) Text(usb.result)
                                            if (usb.askVisual && !usb.busy) {
                                                Text(t("Os LEDs mudaram conforme solicitado?", "Did the LEDs change as requested?"))
                                                Row {
                                                    LabelAction({ usb.visual(true) }) { Text(t("Sim", "Yes")) }
                                                    LabelAction({ usb.visual(false) }) { Text(t("Não", "No")) }
                                                }
                                            }
                                            usb.failure?.let {
                                                Text(it, color = theme.error)
                                                if (!offer) Text(t("Exporte o TXT em Configurações → Diagnóstico.",
                                                    "Export TXT in Settings → Diagnostics."))
                                            }
                                        }
                                    }
                                }
                                if (page == 4) {
                                    Panel(t("Testes do Aurum V60", "Aurum V60 tests")) {
                                        val yes = t("sim", "yes")
                                        val no = t("não", "no")
                                        Text("InputDevice: ${if (inputV60) yes else no} • UsbManager: ${devices.count { it.isV60() }}")
                                        Text(t("Permissão USB", "USB permission") + " • " + if (granted) yes else no)
                                        if (target == null) Text(t("Conecte um único V60 via OTG.", "Connect one V60 over OTG."))
                                        if (usb.demo) Text(t("Demonstração bloqueia testes USB.", "Demo blocks USB tests."))
                                        for (test in Probe.entries) {
                                            if (test == Probe.RED) {
                                                Text(t("As opções abaixo gravam na memória do V60 após confirmação. Teste uma de cada vez.",
                                                    "The following tests write to V60 memory after confirmation. Run one at a time."))
                                            }
                                            Action({
                                                if (test.light == null) usb.probe(test)
                                                else confirmWrite(test.light, test)
                                            }, enabled = !usb.demo && !usb.busy && target != null &&
                                                (test.light == null || canWrite) && (granted || test == Probe.PERMISSION), style = ActionStyle.Outline) {
                                                Text(t(test.br, test.en))
                                            }
                                        }
                                        if (usb.result.isNotEmpty()) Text(usb.result)
                                    }
                                }
                                if (page == 0 || page == 4) {
                                    Panel("USB  ·  OTG") {
                                        if (target == null) Text(status)
                                        Text(t("Se algum periférico sumir, confira OTG, cabos e alimentação do hub. Teste uma porta por vez.",
                                            "If devices disappear, check OTG, cables and hub power. Try one port at a time."))
                                        if (devices.isEmpty() && keyboards.isEmpty()) Text(t("Confira o adaptador, a alimentação e o modo OTG do celular.", "Check the adapter, power and OTG support."))
                                        OutlineAction(onClick = usb::refresh) { Text(t("Procurar novamente", "Scan again")) }
                                        if (target != null) {
                                            Text(usb.describe(target))
                                            if (usb.recent.isNotBlank()) Text(usb.recent.lineSequence().last(), style = MaterialTheme.typography.bodySmall)
                                        }
                                        devices.filter { it != target }.forEach { device ->
                                            var details by remember(device.deviceName, device.deviceId) { mutableStateOf(false) }
                                            val description = usb.describe(device)
                                            Text(if (details) description else description.substringBefore("\nInterface"))
                                            LabelAction({ details = !details }) { Text(if (details) "−" else "+ Interfaces") }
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
                                            OutlineAction({ expanded = true }) { EffectLabel(effectName(light.mode, pt), expanded) }
                                            DropdownMenu(expanded, { expanded = false }) {
                                                modes.indices.forEach { i ->
                                                    DropdownMenuItem(text = { Text(effectName(i, pt)) }, onClick = {
                                                        update(light.copy(mode = i, spinPreview = i == 3 && light.previewOnly)); expanded = false
                                                    })
                                                }
                                            }
                                        }
                                        Text(effectDescription(light.mode, pt), style = MaterialTheme.typography.bodyMedium)
                                        if (light.mode == 3) {
                                            Text(t("Giro de uma cor • só na prévia", "Single-color Spin • preview only"))
                                            Switch(light.previewOnly, { update(light.copy(spinPreview = it)) })
                                            if (light.previewOnly) {
                                                Text(t("O V60 só gira em RGB. Pause para montar um desenho fixo de uma cor ou escolha uma onda animada.",
                                                    "The V60 spins in RGB only. Pause to make a single-color still or choose an animated wave."))
                                                val paused = spin.paused
                                                if (paused == null) {
                                                    Action(spin::pause) {
                                                        Text(t("Pausar e escolher posição", "Pause and choose position"))
                                                    }
                                                } else {
                                                    Text(t("Posição do feixe", "Beam position")+" • ${(paused*360).roundToInt()}°")
                                                    Slider(paused, { spin.paused = it })
                                                    Action({ update(light.stillSpin(paused)) }) {
                                                        Text(t("Preparar quadro fixo • sem movimento", "Prepare still frame • no motion"))
                                                    }
                                                    Text(t("Confira a prévia por tecla e confirme Aplicar no teclado para gravar.",
                                                        "Review the per-key preview and confirm Apply to keyboard to save."))
                                                    LabelAction({ spin.paused = null }) { Text(t("Retomar prévia", "Resume preview")) }
                                                }
                                                OutlineAction({ update(light.horizontalWave()) }) {
                                                    Text(t("Usar onda horizontal nesta cor", "Use horizontal wave in this color"))
                                                }
                                                OutlineAction({ update(light.horizontalWave().copy(mode=7)) }) {
                                                    Text(t("Usar onda vertical nesta cor", "Use vertical wave in this color"))
                                                }
                                            }
                                        } else if (light.mode in 1..15 && light.mode != 4) {
                                            Text(t("Multicolorido", "Multicolor"))
                                            Switch(light.rainbow, { update(light.copy(rainbow = it)) })
                                        }
                                        if (!light.multi && light.mode != 0) Picker(light,
                                            preview = wheelPreview, update = ::update)
                                        if (light.mode != 0) {
                                            Text(t("Brilho", "Brightness") + " • " + light.level * 10 + "%")
                                            Slider(light.level / 10f, { update(light.copy(level = (it * 10).roundToInt())) }, steps = if (light.multi) 3 else 9)
                                        }
                                        if (light.mode in 2..15) {
                                            Text(t("Velocidade", "Speed") + " • " + when (light.speed) {
                                                0 -> t("Lenta", "Slow")
                                                1 -> t("Média", "Medium")
                                                else -> t("Rápida", "Fast")
                                            })
                                            Slider(light.speed / 2f, { update(light.copy(speed = (it * 2).roundToInt())) }, steps = 1)
                                        }
                                    }
                                    Panel(t("Cenas por tecla", "Per-key scenes")) {
                                        listOf(t("Aurora", "Aurora"), t("Pôr do sol", "Sunset"), t("Oceano", "Ocean")).forEachIndexed { i, label ->
                                            OutlineAction({
                                                update(light.copy(mode = 16, paint = keys.associateWith {
                                                    hue(listOf(140f, 320f, 180f)[i] + (it % 21) * listOf(9f, 5f, 3f)[i])
                                                }))
                                            }) { Text(label) }
                                        }
                                    }
                                }
                                if (page == 2) {
                                    Panel(t("Deslize o teclado e toque nas teclas", "Scroll the board and tap keys")) {
                                        var isolate by remember { mutableStateOf(false) }
                                        ShapePicker(pt, selected, ink) { selected = it }
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text(t("Selecionadas", "Selected") + " • " + selected.size, Modifier.weight(1f))
                                            LabelAction({ selected = emptySet() }) { Text(t("Limpar seleção", "Clear selection")) }
                                        }
                                        Picker(light.copy(color = ink)) { ink = it.color }
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Checkbox(isolate, { isolate = it })
                                            Text(t("Apagar as outras teclas", "Turn off other keys"))
                                        }
                                        Action({
                                            update(light.paintSelection(selected.associateWith { ink }, isolate))
                                        }, enabled = selected.isNotEmpty()) { Text(t("Pintar na prévia", "Paint preview")) }
                                        RegionEditor(pt, selected, {selected=it}, ink, {ink=it}) { colors ->
                                            update(light.paintSelection(colors, isolate))
                                        }
                                    }
                                }
                                if (page in 1..2 && target == null) {
                                    LabelAction({ tab = 0 }) { Text(t("Ver conexão USB", "Check USB connection")) }
                                }
                                if (page == 3) {
                                    PresetPanel(pt) { title, value ->
                                        name = if (title in saved) "" else title
                                        update(value)
                                        tab = 1
                                    }
                                    saved.forEach { profile -> key(profile) {
                                        Panel(profile) {
                                            val json = profiles.getString(profile, null) ?: return@Panel
                                            val value = remember(json) { decode(json) }
                                            Action({ name = profile; update(value); tab = 1 }) { Text(t("Carregar e editar", "Load and edit")) }
                                            if (canWrite && !usb.busy && !usb.demo && !value.previewOnly) OutlineAction({
                                                update(value)
                                                name = profile
                                                confirmWrite(value)
                                            }) { Text(t("Aplicar no V60", "Apply to V60")) }
                                            CopyProfile(pt, saved) { dest, rename ->
                                                val edit = profiles.edit().putString(dest, json)
                                                if (rename) edit.remove(profile)
                                                edit.apply()
                                                saved = profiles.all.keys.sorted()
                                                if (rename && name == profile) name = dest
                                            }
                                            LabelAction({ payload = json; saveFile.launch("OpenAurum.json") }) { Text(t("Exportar", "Export")) }
                                            LabelAction({ name = profile; dialog = "delete" }) { Text(t("Excluir", "Delete")) }
                                        }
                                    } }
                                }
                                if (page == 4) {
                                    AppearanceTools(style,pt,changeStyle)
                                    BackupTools(pt,!usb.busy)
                                    Panel(t("Preferências", "Preferences")) {
                                        Text(t("Demonstração", "Demo"))
                                        Switch(usb.demo, { usb.demo(it); settings.edit().putBoolean("demo", it).apply() }, enabled = !usb.busy)

                                        OutlineAction({
                                            settings.edit().putString("lang", if (pt) "en" else "pt-BR").apply()
                                            (ctx as ComponentActivity).recreate()
                                        }) { Text(if (pt) "English" else "Português (Brasil)") }
                                    }
                                    val shizukuState by produceState(t("Verificando…", "Checking…"), tick) {
                                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            runCatching {
                                                if (!Shizuku.pingBinder()) t("Serviço indisponível", "Service unavailable")
                                                else {
                                                    val permission = if (Shizuku.checkSelfPermission() == 0)
                                                        t("Permissão concedida", "Permission granted")
                                                    else t("Sem permissão", "Permission not granted")
                                                    val backend = when (Shizuku.getUid()) {
                                                        2000 -> "ADB / shell"
                                                        0 -> "root"
                                                        else -> t("Desconhecido", "Unknown")
                                                    }
                                                    "$backend • $permission"
                                                }
                                            }.getOrDefault(t("Indisponível", "Unavailable"))
                                        }
                                    }
                                    Panel(t("Método • USB nativo", "Method • Native USB")) {
                                        Text("Shizuku • $shizukuState")
                                        Text(t("O acesso HID via ADB não foi confirmado. Apenas USB Host está disponível.", "HID access over ADB is unverified. Only USB Host is available."))
                                    }
                                    Panel(t("Diagnóstico", "Diagnostics")) {
                                        fun report() = "Shizuku: $shizukuState • USB Host only\n" + usb.report(inputV60)
                                        OutlineAction({ ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("OpenAurum", report())) }) { Text(ctx.getString(R.string.copy_logs)) }
                                        OutlineAction({ ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report()), "OpenAurum")) }) { Text(ctx.getString(R.string.share_logs)) }
                                        OutlineAction({ payload = report(); saveText.launch("OpenAurum.txt") }) { Text("TXT") }
                                        OutlineAction({ payload = JSONObject().put("report", report()).toString(); saveFile.launch("OpenAurum-log.json") }) { Text("JSON") }
                                        LabelAction(usb::clear) { Text(t("Limpar registros", "Clear logs")) }
                                        Text(t("Últimas 12 entradas. A exportação inclui o registro completo.",
                                            "Last 12 entries. Export includes the complete log."), style = MaterialTheme.typography.bodySmall)
                                        Text(usb.recent, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("OpenAurum Hotline404x • Android Version " + BuildConfig.VERSION_NAME)
                                }
                            }
                            val gap = Arrangement.spacedBy(if (landscape) 8.dp else 14.dp)
                            val pane = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(if (landscape) 8.dp else 14.dp)
                            if (page == 5) {
                                val items = remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }
                                MouseMenu(items, mouseSelection, { mouseSelection = it }, pt, split, pageModifier) { mouse, measure ->
                                    mouseSelection = items.firstOrNull { it.mouse == mouse }?.mouseKey
                                    calibrating = measure
                                    mouseTest = mouse
                                }
                            } else if (split && (page != 3 || saved.isNotEmpty())) {
                                Row(pageModifier) {
                                    Column(pane.weight(1f), verticalArrangement = gap) { Overview() }
                                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(8.dp),
                                        verticalArrangement = gap) { Controls() }
                                }
                            } else {
                                Column(pageModifier.then(pane), verticalArrangement = gap) {
                                    Overview()
                                    Controls()
                                }
                            }
                        }
                    }
                    if (!landscape) NavigationBar(windowInsets = WindowInsets(0)) {
                        navigation.forEach { i ->
                            NavigationBarItem(tab == i, { tab = i }, icon = { Icon(icons[i], titles[i]) })
                        }
                    }
                }
            }
        }
        PeripheralPulse(remember(devices, inputs) {
            buildSet {
                devices.forEach { add("usb/${it.deviceId}") }
                inputs.forEach { add("input/${it.id}") }
            }
        })
        if (dialog.isNotEmpty()) AlertDialog(modifier = Modifier.arrive(window = true), onDismissRequest = { dialog = "" },
            title = { Text(when (dialog) {
                "exclusive" -> t("Acesso normal recusado. Testar acesso exclusivo?", "Normal access refused. Test exclusive access?")
                "apply" -> t("Gravar iluminação na memória do V60?", "Save lighting to V60 memory?")
                "delete" -> t("Excluir perfil?", "Delete profile?")
                else -> t("Salvar perfil?", "Save profile?")
            }) },
            text = { Text(when (dialog) {
                "exclusive" -> t("O Android poderá soltar temporariamente o driver da interface 2. Este teste só lê firmware e modo. Se funcionar, o app poderá repetir o acesso nesta conexão ao testar ou aplicar. Pode ser preciso reconectar o V60.",
                    "Android may temporarily detach the driver on interface 2. This test only reads firmware and mode. If successful, the app may repeat this access when testing or applying on this connection. You may need to reconnect the V60.")
                "apply" -> (pendingTest?.let { t(it.br, it.en) } ?: effectName(pendingLight?.mode ?: light.mode, pt)) +
                    t(" • Teste experimental. Mantenha o cabo conectado.", " • Experimental. Keep cable connected.") +
                    if (target != null && usb.exclusive(target)) t(" Acesso exclusivo à interface 2 se necessário.",
                        " Exclusive access to interface 2 if needed.") else ""
                else -> name.trim()
            }) },
            confirmButton = { LabelAction({
                when (dialog) {
                    "exclusive" -> usb.testExclusive(pendingRevision, pendingId)
                    "apply" -> pendingLight?.let { usb.apply(it, pendingRevision, pendingId, pendingTest) }
                    "delete" -> profiles.edit().remove(name.trim()).apply()
                    "save" -> profiles.edit().putString(name.trim(), draft).apply()
                }
                saved = profiles.all.keys.sorted()
                dialog = ""
            }) { Text(if (dialog == "exclusive") t("Testar só leitura", "Test read only") else t("Confirmar", "Confirm")) } },
            dismissButton = { LabelAction({ dialog = "" }) { Text(ctx.getString(R.string.cancel)) } })
    }
}
