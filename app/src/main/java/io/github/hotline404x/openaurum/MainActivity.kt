package io.github.hotline404x.openaurum

import android.content.*
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var usb: UsbController
    private lateinit var audio: AppAudio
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
        audio.pause()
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
        val settings = getSharedPreferences("settings", 0)
        val initialStyle = settings.appearance()
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        audio = AppAudio(this,settings)
        // The system theme can differ from the app theme. Set both bars before first draw.
        fun syncBars(light: Boolean) {
            val bars = if (light) SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.BLACK)
                       else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        }
        syncBars(initialStyle.lightBars)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        window.setBackgroundDrawableResource(R.color.launch_bg)
        usb = UsbController(this) { runOnUiThread { tick++ } }
        usb.demo(getSharedPreferences("settings", 0).getBoolean("demo", false))
        capture = MouseCapture(this)
        val compose = androidx.compose.ui.platform.ComposeView(this)
        capture.addView(compose)
        setContentView(capture)
        compose.setContent {
            val host = androidx.compose.ui.platform.LocalView.current
            SideEffect { host.isSoundEffectsEnabled = false }
            LaunchedEffect(Unit) { if (savedInstanceState==null) audio.requestStartup() }
            var style by remember { mutableStateOf(initialStyle) }
            LaunchedEffect(style.lightBars) { syncBars(style.lightBars) }
            var manual by remember { mutableIntStateOf(settings.getInt("scale", 0)) }
            val density = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val scale = scalePercent(manual, maxWidth.value.toInt(), maxHeight.value.toInt())
                val motion = motionEnabled() && style.motion > 0
                CompositionLocalProvider(LocalAudio provides audio, LocalMotion provides motion, LocalStyle provides style,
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
    override fun onResume() { super.onResume(); active = true; audio.resume(); usb.resumePermission(); tick++ }
    override fun onDestroy() { audio.close(); usb.close(); super.onDestroy() }
}

@Composable
internal fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    val style = LocalStyle.current
    val palette = MaterialTheme.colorScheme
    val finish = if(style.glass) Modifier.background(Brush.linearGradient(listOf(
        Color.White.copy(alpha=.15f), palette.primary.copy(alpha=.06f),Color.Transparent,
        palette.primary.copy(alpha=.09f)))) else Modifier
    Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceVariant.copy(
            alpha=style.opacity/100f * if(style.glass) .78f else 1f), contentColor=palette.onSurface),
        elevation=CardDefaults.cardElevation(defaultElevation=1.dp)) {
        Column(finish.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if(title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleMedium)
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
    val audio = LocalAudio.current
    var previousTab by remember { mutableIntStateOf(tab) }
    LaunchedEffect(tab) {
        if (previousTab!=tab) audio.play(Cue.NAV)
        previousTab=tab
    }
    var fallback by rememberSaveable { mutableStateOf(settings.getBoolean("exclusiveOnConnect",true)) }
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
    var favorites by remember { mutableStateOf(settings.getStringSet("favoriteScenes",emptySet()).orEmpty().intersect(presets.keys)) }
    var saved by remember { mutableStateOf(profiles.all.keys.sorted()) }
    var dialog by remember { mutableStateOf("") }
    val active = remember(draft, saved, dialog) {
        saved.firstOrNull { profiles.getString(it, null) == draft }
    }
    var inputRefresh by remember { mutableIntStateOf(0) }
    val inputs = rememberInputs(inputRefresh)
    var mouseSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var calibrating by remember { mutableStateOf(false) }
    var mouseTest by remember { mutableStateOf<Peripheral?>(null) }
    var testId by remember { mutableStateOf<Int?>(null) }
    var testLayoutPreset by remember { mutableStateOf<LayoutSize?>(null) }
    var viewer by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    BackHandler(enabled = tab != 0 && dialog.isEmpty() && !testing && mouseTest == null) {
        tab = if(tab==7) 4 else 0
    }
    val inputV60 = inputs.any { Role.KEYBOARD in it.roles && matchesV60(it.vid, it.pid) }
    var pendingLight by remember { mutableStateOf<Lighting?>(null) }
    var pendingTest by remember { mutableStateOf<Probe?>(null) }
    var pendingRevision by remember { mutableIntStateOf(-1) }
    var pendingId by remember { mutableStateOf<Int?>(null) }
    val devices = remember(tick, inputs) { usb.devices }
    val deviceIds=remember(devices,inputs) {
        buildSet {
            devices.forEach { add("usb/${it.deviceId}") }
            inputs.forEach { add("input/${it.id}") }
        }
    }
    // Keep observing even while a full-screen tester temporarily replaces the visual pulse.
    var previousDevices by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(deviceIds) {
        val before=previousDevices
        if(before==null) withFrameNanos { }
        previousDevices=deviceIds
        if(before!=null) when(deviceChange(before,deviceIds)) {
            Change.Added,Change.Replaced -> audio.play(Cue.CONNECT)
            Change.Removed -> audio.play(Cue.DISCONNECT)
            null -> Unit
        }
    }
    val revision = usb.revision
    val target = devices.singleOrNull { it.isV60() }
    fun confirmWrite(value: Lighting, test: Probe? = null) {
        if (test == null) {
            usb.apply(value, revision, target?.deviceId)
            return
        }
        pendingRevision = usb.revision
        pendingId = target?.deviceId
        pendingLight = value
        pendingTest = test
        dialog = "apply"
    }
    val keyboards = inputs.filter { Role.KEYBOARD in it.roles }
    val keyboard = keyboards.singleOrNull()
    val homeChoices = remember(inputs, target != null) { homeKeyboards(inputs, target != null) }
    var preferredHome by remember { mutableStateOf(settings.getString("homeKeyboard", null)) }
    var sessionHome by remember { mutableStateOf<HomeKeyboard?>(null) }
    val homeKeyboard = selectedHomeKeyboard(homeChoices, preferredHome, sessionHome)
    val homeInput = homeKeyboard?.input
    val homeIdentity = if (tab == 0 && homeKeyboard != null) remember(tick, homeKeyboard, devices, inputs) {
        homeKeyboardIdentity(homeKeyboard, devices.map { it.info() }, inputs)
    } else null
    val homeShowV60 = homeKeyboard?.isV60 == true || (homeKeyboard == null && usb.demo)
    val viewPrefs = remember { ctx.getSharedPreferences("keyboard-view", 0) }
    val homeProfile = homeInput?.let { "${it.vid}_${it.pid}" }
    val storedLayout = homeProfile?.let { LayoutSize.entries.getOrNull(viewPrefs.getInt(it, -1)) }
    val homeLayout = storedLayout ?: homeInput?.layoutSize() ?: LayoutSize.FULL
    val homeStandard = homeProfile?.let { Standard.entries.getOrNull(viewPrefs.getInt("std$it", -1)) } ?: Standard.ABNT2
    fun openHomeTester() {
        testId = homeInput?.id
        testing = true
    }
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
    LaunchedEffect(target?.deviceName, granted, usb.demo, usb.revision, canWrite) {
        if (dialog == "exclusive" && (!granted || usb.demo || pendingRevision != usb.revision ||
            target == null || pendingId != target.deviceId || !usb.canTestExclusive(target))) dialog = ""
        if (dialog == "apply" && (!canWrite || usb.demo || pendingRevision != usb.revision || pendingLight == null || pendingId != target?.deviceId)) dialog = ""
    }
    val titles = if(pt) listOf("Início","Teclado","Por tecla","Perfis","Configurações","Mouse","Laboratório","Avançado","AudioSync")
        else listOf("Home","Keyboard","Per key","Profiles","Settings","Mouse","Lab","Advanced","AudioSync")
    val summary = when {
        usb.demo -> t("Demonstração","Demo")
        devices.count { it.isV60() } > 1 -> t("Vários V60","Multiple V60s")
        target == null -> t("Sem V60","No V60")
        usb.requesting -> t("Autorize o USB","Allow USB")
        usb.writing -> t("Gravando…","Saving…")
        usb.busy -> t("Verificando…","Checking…")
        usb.denied -> t("USB negado","USB denied")
        usb.failure != null -> t("Falha no USB","USB error")
        canWrite && usb.applied == light -> t("Aplicado","Applied")
        canWrite -> t("V60 conectado","V60 connected")
        else -> t("Desconectado","Disconnected")
    }
    val useV60Connection = usesV60Connection(homeKeyboard, target != null, usb.demo)
    val toolbarStatus = when {
        useV60Connection -> summary
        homeInput != null -> homeInput.name
        usb.demo -> t("Demonstração", "Demo")
        else -> t("Nenhum teclado detectado", "No keyboard detected")
    }
    val session = SessionUi(
        useV60Connection && canWrite, useV60Connection && usb.busy,
        useV60Connection && usb.requesting, useV60Connection && usb.writing, usb.demo,
        toolbarStatus, useV60Connection && canWrite && !light.previewOnly, useV60Connection
    )
    var verified by remember { mutableStateOf(canWrite) }
    LaunchedEffect(canWrite) {
        if (verified!=canWrite && usb.failure==null && !usb.busy)
            audio.play(if(canWrite) Cue.CONNECT else Cue.DISCONNECT)
        verified=canWrite
    }
    LaunchedEffect(usb.writing) { if(usb.writing) audio.play(Cue.APPLY) }
    var seenReceipt by remember { mutableIntStateOf(usb.receipt) }
    LaunchedEffect(usb.receipt,usb.busy,usb.failure,usb.denied) {
        if (!usb.busy) {
            if (usb.receipt != seenReceipt) {
                seenReceipt = usb.receipt
                if (canWrite && usb.applied != null) {
                    audio.play(Cue.SUCCESS)
                    notice(t("Ajustes confirmados pelo V60","Settings confirmed by V60"))
                }
            } else if (usb.failure != null || usb.denied) {
                audio.play(Cue.ERROR)
                if (usb.failure != null) notice(t("Falha no USB. Veja Configurações → Avançado.",
                "USB failed. See Settings → Advanced."))
                else notice(t("Permissão USB negada","USB permission denied"))
            }
        }
    }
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
        }.onFailure { audio.play(Cue.ERROR); notice(t("Perfil inválido", "Invalid profile")) }
    }
    val theme = remember(style.theme,style.accent) { style.colors() }
    MaterialTheme(colorScheme = theme, typography=studioType, shapes=Shapes(small=RoundedCornerShape(10.dp),medium=RoundedCornerShape(14.dp),large=RoundedCornerShape(18.dp))) {
        val checkUpdates = updateHost(pt, !testing && mouseTest == null && !usb.busy && dialog.isEmpty()) { tab = 4 }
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
            KeyTester(inputs, pt, testId, viewer, light, spin.paused, canWrite && usb.applied == light, testLayoutPreset) {
                testing = false
                viewer = false
                testId = null
                testLayoutPreset = null
            }
            return@MaterialTheme
        }
        StudioShell(tab,titles,pt,session,{ tab = it },{
            when {
                useV60Connection && canWrite -> usb.disconnect()
                useV60Connection && target != null -> usb.connect(revision, target.deviceId, fallback)
                else -> {
                    inputRefresh++
                    dialog = "keyboardConnection"
                }
            }
        },{confirmWrite(light)}) { split ->
            val page = tab
            val shizukuState = if (page == 4 || page == 7) rememberShizukuStatus(pt) else ""
            val pageModifier = Modifier.fillMaxSize().pageEntrance()
            @Composable fun Overview() {
                if (page == 8) AudioSyncPreview(pt)
                if (page == 7) {
                    LabelAction({tab=4}) { Text("‹ "+titles[4]) }
                    StatusPanel(pt,devices.size,inputs,status,active,usb.lastCommand,usb.activeMode,usb.demo)
                    Panel(t("Acesso ao V60","V60 access")) {
                        Text(t("Permitir acesso exclusivo à interface de configuração se necessário.",
                            "Allow exclusive access to the configuration interface when needed."))
                        Toggle(fallback, {fallback=it; settings.edit().putBoolean("exclusiveOnConnect",it).apply()},enabled=!usb.busy && !usb.requesting && !canWrite)
                        Text(t("Vale para a próxima conexão. A digitação usa interfaces separadas.",
                            "For the next connection. Typing uses separate interfaces."))
                        if (target!=null && usb.exclusive(target)) {
                            OutlineAction({
                                fallback = false
                                settings.edit().putBoolean("exclusiveOnConnect",false).apply()
                                usb.disableExclusive()
                            }) {Text(t("Desativar acesso exclusivo","Disable exclusive access"))}
                        }
                        if (offer && !usb.busy) {
                            OutlineAction({
                                pendingRevision=revision
                                pendingId=target.deviceId
                                dialog="exclusive"
                            }) {Text(t("Teste exclusivo de leitura","Exclusive read test"))}
                        }
                        if(usb.lastExclusive.isNotEmpty()) Text(usb.lastExclusive)
                        usb.failure?.let { Text(it,color=theme.error) }
                        if (usb.askVisual && !usb.busy) {
                            Text(t("Os LEDs mudaram no teste?","Did the LEDs change during the test?"))
                            Row {
                                LabelAction({usb.visual(true)}) {Text(t("Sim","Yes"))}
                                LabelAction({usb.visual(false)}) {Text(t("Não","No"))}
                            }
                        }
                    }
                }
                if (page==6) {
                    Destination(1,t("Testar teclado","Test keyboard"),
                        t("Teclas simultâneas e ghosting","Simultaneous keys and ghosting")) {testing=true}
                    val items = remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }
                    DeviceCenter(items, pt, { mouseTest = it }, { testId = it; testing = true }, { tab = 1 })
                }
                if (page == 4) {
                    Panel(t("Escala da interface", "Interface scale") + " · $scale%") {
                        Text(t("Automática", "Automatic"))
                        Toggle(manual == 0, { setScale(if (it) 0 else scale) })
                        if (manual != 0) {
                            var size by remember(manual) { mutableFloatStateOf(manual.toFloat()) }
                            Text("70%   ·   ${size.roundToInt()}%   ·   130%")
                            Slider(size, { size = it }, valueRange = 70f..130f, steps = 59,
                                onValueChangeFinished = { audio.play(Cue.SELECT); setScale(size.roundToInt()) })
                        }
                    }
                }
                if (page == 4) {
                    Destination(4,titles[7],t("USB, testes do V60 e diagnóstico","USB, V60 tests and diagnostics")) {tab=7}
                    Text("Shizuku • $shizukuState", style = MaterialTheme.typography.bodySmall)
                    AudioTools(pt)
                    BackupTools(pt,!usb.busy && !usb.requesting)
                    AboutMobiCore(pt)
                    CompatibilityPanel(remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }, pt, testCompact = {
                        testId = null
                        testLayoutPreset = LayoutSize.COMPACT
                        testing = true
                    }) { tab = 7 }
                    if(checkUpdates!=null) OutlineAction(checkUpdates) { Text(t("Verificar atualizações","Check for updates")) }
                }
                if (page == 0) {
                    HomeKeyboardPicker(homeChoices, homeKeyboard, pt) { choice ->
                        sessionHome = choice
                        preferredHome = choice.preference
                        settings.edit().putString("homeKeyboard", preferredHome).apply()
                    }
                    if (!homeShowV60) {
                        if (homeInput != null && homeIdentity != null) {
                            HomeInputBoard(homeInput, homeIdentity, homeLayout, homeStandard,
                                storedLayout == null && homeInput.layoutSize() == null, pt, ::openHomeTester)
                        } else {
                            Panel(t("Meu teclado", "My keyboard")) {
                                Text(t("Conecte um teclado USB ou Bluetooth.", "Connect a USB or Bluetooth keyboard."))
                                OutlineAction({ usb.refresh() }) { Text(t("Procurar dispositivos", "Scan devices")) }
                            }
                        }
                    }
                }
                if (page in 1..2 || (page == 0 && homeShowV60)) {
                    if (page == 1) AndroidLighting(inputs, light, usb.demo, pt)
                    if (page!=0) Row(verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { ModeStrip(pt,page==2) {tab=it} }
                        LabelAction({
                            testId=keyboards.firstOrNull { matchesV60(it.vid,it.pid) }?.id ?: keyboard?.id
                            viewer=true;testing=true
                        }) { Text("3D") }
                    }
                    KeyboardStage(light,active,pt,page==2,if(page==2) selected else emptySet(),wheelPreview,spin) { key ->
                        selected=if(key in selected) selected-key else selected+key
                    }
                    if (page==0) {
                        if (homeIdentity != null) HomeKeyboardIdentityDetails(homeIdentity, pt)
                        Action({tab=1},modifier=Modifier.fillMaxWidth()) { Text(t("Personalizar teclado","Customize keyboard")) }
                        if (homeInput != null) OutlineAction(::openHomeTester) { Text(t("Testar teclas", "Test keys")) }
                    }
                    if (light.previewOnly) Text(t("Giro de uma cor disponível apenas na prévia.",
                        "Single-color Spin is preview only."),color=theme.primary)
                    if (page!=0 && canWrite && !light.previewOnly) Text(
                        if(link==LinkState.APPLIED) t("Ajustes confirmados pelo V60","Settings confirmed by V60")
                        else t("Aplicar grava a prévia na memória do teclado.","Apply saves the preview to keyboard memory."),
                        style=MaterialTheme.typography.bodySmall)
                    if (!canWrite && !usb.demo && target!=null && fallback) Text(
                        t("Conectar pode reservar temporariamente o controle RGB do V60.",
                          "Connect may temporarily claim exclusive RGB control."),
                        style=MaterialTheme.typography.bodySmall)
                    if (usb.demo) LabelAction({
                        usb.demo(false)
                        settings.edit().putBoolean("demo",false).apply()
                    }) {Text(t("Sair da demonstração","Exit demo"))}
                }
                if (page == 3) {
                    KeyboardStage(light,active,pt,false,emptySet(),wheelPreview,spin) {}
                    Panel(t("Salvar ajustes da prévia", "Save preview settings")) {
                        OutlinedTextField(name, { name = it.take(48) }, label = { Text(t("Nome", "Name")) }, singleLine = true)
                        Action({ dialog = "save" }, enabled = validProfileName(name.trim())) {
                            Text(if (name.trim() in saved) t("Atualizar perfil", "Update profile") else t("Criar perfil", "Create profile"))
                        }
                        OutlineAction({ open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text(t("Importar JSON", "Import JSON")) }
                        OutlineAction({ payload = draft; saveFile.launch("MobiCore.json") }) { Text(t("Exportar prévia", "Export preview")) }
                    }
                }
            }
            @Composable fun Controls() {
                if (page == 8) AudioSyncControls(inputs, usb.demo, pt)
                if (page==0) {
                    val mice = inputs.filter { Role.MOUSE in it.roles && !matchesV60(it.vid,it.pid) }
                    AudioHint(pt)
                    Text(t("Meu setup","My setup"),style=MaterialTheme.typography.titleMedium)
                    if (homeKeyboard != null) {
                        Destination(1, if (homeShowV60) "Aurum V60" else t("Teclado ", "Keyboard ") + homeLayout.percent,
                            if (homeShowV60 && target != null) summary else homeInput?.name.orEmpty()) {
                            if (homeShowV60) tab = 1 else openHomeTester()
                        }
                    }
                    Destination(5,"Mouse",mice.firstOrNull()?.name ?: t("Nenhum mouse detectado","No mouse detected")) {tab=5}
                    Destination(3,titles[3],active ?: t("Rascunho atual","Current draft")) {tab=3}
                    Fold(t("Dispositivos e testes","Devices and tests")) {
                        val items = remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }
                        DeviceCenter(items,pt,{mouseTest=it},{testId=it;testing=true},{tab=1})
                    }
                }
                if (page==6) {
                    Panel(t("Mouse • atividades","Mouse • activity")) {
                        MouseDpi(inputs,devices,pt) { mouseTest=it }
                        LabelAction({tab=5}) {Text(t("Abrir mouse","Open mouse"))}
                    }
                    Destination(4,t("Diagnóstico avançado","Advanced diagnostics"),t("Conexão e testes USB","USB connection and testing")) {tab=7}
                }
                if (page == 7) {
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
                            }, enabled = !usb.demo && !usb.busy && !usb.requesting && target != null &&
                                (test.light == null || canWrite) && (granted || test == Probe.PERMISSION), style = ActionStyle.Outline) {
                                Text(t(test.br, test.en))
                            }
                        }
                        if (usb.result.isNotEmpty()) Text(usb.result)
                    }
                }
                if (page == 7) {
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
                    Panel("") {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            Action({ expanded = true },modifier=Modifier.fillMaxWidth(),style=ActionStyle.Outline) {
                                Text(t("Efeito","Effect"),Modifier.weight(1f))
                                EffectLabel(effectName(light.mode, pt), expanded)
                            }
                            DropdownMenu(expanded, { expanded = false }) {
                                modes.indices.forEach { i ->
                                    DropdownMenuItem(text = { Text(effectName(i, pt)) }, onClick = {
                                        audio.play(Cue.SELECT)
                                        update(light.copy(mode = i, spinPreview = i == 3 && light.previewOnly)); expanded = false
                                    })
                                }
                            }
                        }
                        Text(effectDescription(light.mode, pt), style = MaterialTheme.typography.bodySmall, color=theme.onSurface.copy(.72f))
                        if (light.mode == 3) {
                            Text(t("Giro de uma cor • só na prévia", "Single-color Spin • preview only"))
                            Toggle(light.previewOnly, { update(light.copy(spinPreview = it)) })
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
                                    Slider(paused, { spin.paused = it },onValueChangeFinished={audio.play(Cue.SELECT)})
                                    Action({ update(light.stillSpin(paused)) }) {
                                        Text(t("Preparar quadro fixo • sem movimento", "Prepare still frame • no motion"))
                                    }
                                    Text(t("Confira a prévia e toque em Aplicar para gravar.",
                                        "Review the preview, then tap Apply to save."))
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
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(t("Multicolorido","Multicolor"),Modifier.weight(1f))
                                Toggle(light.rainbow, { update(light.copy(rainbow = it)) })
                            }
                        }
                        if (!light.multi && light.mode != 0) Picker(light,
                            preview = wheelPreview, update = ::update)
                        if (light.mode != 0) {
                            Text(t("Brilho", "Brightness") + " • " + light.level * 10 + "%")
                            Slider(light.level / 10f, { update(light.copy(level = (it * 10).roundToInt())) }, onValueChangeFinished={audio.play(Cue.SELECT)}, steps = if (light.multi) 3 else 9)
                        }
                        if (light.mode in 2..15) {
                            Text(t("Velocidade", "Speed") + " • " + when (light.speed) {
                                0 -> t("Lenta", "Slow")
                                1 -> t("Média", "Medium")
                                else -> t("Rápida", "Fast")
                            })
                            Slider(light.speed / 2f, { update(light.copy(speed = (it * 2).roundToInt())) }, onValueChangeFinished={audio.play(Cue.SELECT)}, steps = 1)
                        }
                    }
                    Fold(t("Cenas por tecla", "Per-key scenes")) {
                        perKeyScenes.forEach { id ->
                            OutlineAction({
                                update(light.copy(mode=16, paint=presets.getValue(id).paint))
                            }) { Text(sceneTitle(id,pt)) }
                        }
                    }
                }
                if (page == 2) {
                    Panel("") {
                        var isolate by remember { mutableStateOf(false) }
                        ShapePicker(pt, selected, ink) { selected = it }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(t("Selecionadas", "Selected") + " • " + selected.size, Modifier.weight(1f))
                            LabelAction({ selected = emptySet() }) { Text(t("Limpar seleção", "Clear selection")) }
                        }
                        Picker(light.copy(color = ink)) { ink = it.color }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(isolate, { audio.play(Cue.SELECT); isolate = it })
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

                if (page == 3) {
                    if (saved.isNotEmpty()) Fold(t("Meus perfis","My profiles")+"  ·  "+saved.size) {
                        saved.forEach { profile -> key(profile) {
                            Fold(profile) {
                                val json = profiles.getString(profile, null) ?: return@Fold
                                val value = remember(json) { decode(json) }
                                Action({ name = profile; update(value); tab = 1 }) { Text(t("Carregar e editar", "Load and edit")) }
                                if (canWrite && !usb.busy && !usb.demo && !value.previewOnly) OutlineAction({
                                    update(value)
                                    name = profile
                                    confirmWrite(value)
                                }) { Text(t("Aplicar", "Apply")) }
                                CopyProfile(pt, saved) { dest, rename ->
                                    val edit = profiles.edit().putString(dest, json)
                                    if (rename) edit.remove(profile)
                                    edit.apply()
                                    saved = profiles.all.keys.sorted()
                                    if (rename && name == profile) name = dest
                                }
                                LabelAction({ payload = json; saveFile.launch("MobiCore.json") }) { Text(t("Exportar", "Export")) }
                                LabelAction({ name = profile; dialog = "delete" }) { Text(t("Excluir", "Delete")) }
                            }
                        } }
                    }
                    PresetPanel(pt, canWrite && !usb.busy && !usb.requesting && !usb.demo, light,
                        usb.applied.takeIf { canWrite }, favorites, favorite={id ->
                            favorites=if(id in favorites) favorites-id else favorites+id
                            settings.edit().putStringSet("favoriteScenes",favorites).apply()
                        }, load={title,value ->
                            name=title.takeUnless { it in saved }.orEmpty()
                            update(value)
                        }, duplicate={title,value ->
                            if(saved.size>=512) notice(t("Limite de perfis atingido","Profile limit reached"))
                            else {
                                name=sceneCopy(title,saved,pt)
                                profiles.edit().putString(name,value.json()).apply()
                                saved=profiles.all.keys.sorted()
                                update(value)
                                tab=1
                                notice(t("Cópia salva","Copy saved")+" · "+name)
                            }
                        }, applyScene={title,value ->
                            name=title.takeUnless { it in saved }.orEmpty()
                            update(value)
                            confirmWrite(value)
                        })
                }
                if (page == 4) {
                    AppearanceTools(style,pt,changeStyle)
                    Panel(t("Preferências", "Preferences")) {
                        Text(t("Demonstração", "Demo"))
                        Toggle(usb.demo, { usb.demo(it); settings.edit().putBoolean("demo", it).apply() }, enabled = !usb.busy)

                        OutlineAction({
                            settings.edit().putString("lang", if (pt) "en" else "pt-BR").apply()
                            (ctx as ComponentActivity).recreate()
                        }) { Text(if (pt) "English" else "Português (Brasil)") }
                    }
                }
                if (page==7) {
                    Panel(t("Método • USB nativo", "Method • Native USB")) {
                        Text("Shizuku • $shizukuState")
                        Text(t("O Shizuku é opcional e seu estado é apenas informativo. O acesso aos periféricos usa USB Host ou a API de luzes do Android.", "Shizuku status is informational. Peripheral access uses USB Host or the Android Lights API."))
                    }
                    Panel(t("Diagnóstico", "Diagnostics")) {
                        fun report() = "Shizuku: $shizukuState • USB Host / Android Lights\n" + usb.report(inputV60)
                        OutlineAction({ ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("MobiCore", report())) }) { Text(ctx.getString(R.string.copy_logs)) }
                        OutlineAction({ ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report()), "MobiCore")) }) { Text(ctx.getString(R.string.share_logs)) }
                        OutlineAction({ payload = report(); saveText.launch("MobiCore.txt") }) { Text("TXT") }
                        OutlineAction({ payload = JSONObject().put("report", report()).toString(); saveFile.launch("MobiCore-log.json") }) { Text("JSON") }
                        LabelAction(usb::clear) { Text(t("Limpar registros", "Clear logs")) }
                        Text(t("Últimas 12 entradas. A exportação inclui o registro completo.",
                            "Last 12 entries. Export includes the complete log."), style = MaterialTheme.typography.bodySmall)
                        Text(usb.recent, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("MobiCore • " + BuildConfig.VERSION_NAME)
                }
            }
            val gap = Arrangement.spacedBy(10.dp)
            val pane = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp)
            if (page == 5) {
                val items = remember(tick, inputs) { inventory(devices.map { it.info() }, inputs) }
                MouseMenu(items, mouseSelection, { mouseSelection = it }, pt, split, pageModifier) { mouse, measure ->
                    mouseSelection = items.firstOrNull { it.mouse == mouse }?.mouseKey
                    calibrating = measure
                    mouseTest = mouse
                }
            } else if (split) {
                Row(pageModifier) {
                    Column(pane.weight(if(page<=2) 1.32f else 1f), verticalArrangement = gap) { Overview() }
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
        PeripheralPulse(deviceIds)
        if (dialog == "keyboardConnection") {
            AlertDialog(
                modifier = Modifier.arrive(window = true),
                onDismissRequest = { dialog = "" },
                title = { Text(t("Conectar teclado", "Connect keyboard")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (homeInput == null) {
                            Text(t("Nenhum teclado detectado. Conecte por USB OTG ou emparelhe pelo Bluetooth do Android.",
                                "No keyboard detected. Connect using USB OTG or pair in Android Bluetooth settings."))
                        } else {
                            Text(homeInput.name, style = MaterialTheme.typography.titleMedium)
                            Text(t("O Android já reconheceu seu teclado. Você já pode testar as teclas.",
                                "Android recognizes your keyboard. You can now test the keys."))
                        }
                        HomeKeyboardPicker(homeChoices, homeKeyboard, pt) { choice ->
                            sessionHome = choice
                            preferredHome = choice.preference
                            settings.edit().putString("homeKeyboard", preferredHome).apply()
                        }
                    }
                },
                confirmButton = {
                    when {
                        useV60Connection && target != null && !usb.busy && !usb.requesting && !canWrite ->
                            TextButton(onClick = { dialog = ""; usb.connect(revision, target.deviceId, fallback) }) {
                                Text(t("Conectar RGB", "Connect RGB"))
                            }
                        homeInput != null -> TextButton(onClick = { dialog = ""; openHomeTester() }) {
                            Text(t("Testar teclas", "Test keys"))
                        }
                        else -> TextButton(onClick = { inputRefresh++ }) { Text(t("Buscar novamente", "Scan again")) }
                    }
                },
                dismissButton = { TextButton(onClick = { dialog = "" }) { Text(t("Fechar", "Close")) } }
            )
        }
        if (dialog.isNotEmpty() && dialog != "keyboardConnection") AlertDialog(modifier = Modifier.arrive(window = true), onDismissRequest = { dialog = "" },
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
                    "delete" -> { profiles.edit().remove(name.trim()).apply(); audio.play(Cue.SUCCESS) }
                    "save" -> { profiles.edit().putString(name.trim(), draft).apply(); audio.play(Cue.SUCCESS) }
                }
                saved = profiles.all.keys.sorted()
                dialog = ""
            }) { Text(if (dialog == "exclusive") t("Testar só leitura", "Test read only") else t("Confirmar", "Confirm")) } },
            dismissButton = { LabelAction({ dialog = "" }) { Text(ctx.getString(R.string.cancel)) } })
    }
}
