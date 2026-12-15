package io.github.hotline404x.openaurum

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.view.InputDevice
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

// Linux evdev positions from Android KeyEvent.scanCode, independent of the IME.
// The two ABNT positions and ISO key are included for Brazilian keyboards.
internal data class Cap(val scan: Int, val label: String, val width: Float = 1f, val height: Float = 1f)
private fun strip(start: Int, labels: String) =
    labels.split(' ').mapIndexed { i, label -> Cap(start + i, label) }
private fun gap(width: Float = 1f) = Cap(0, "", width)
internal val fullRows = listOf(
    listOf(Cap(1,"Esc"),gap()) + strip(59,"F1 F2 F3 F4") + gap(.5f) +
        strip(63,"F5 F6 F7 F8") + gap(.5f) + strip(67,"F9 F10") + strip(87,"F11 F12") +
        gap(.35f) + listOf(Cap(99,"Prt"),Cap(70,"Scr"),Cap(119,"Pse")),
    listOf(Cap(41,"'")) + strip(2,"1 2 3 4 5 6 7 8 9 0 - =") + Cap(14,"Bksp",2f) +
        gap(.35f) + listOf(Cap(110,"Ins"),Cap(102,"Hm"),Cap(104,"Pg↑"),gap(.35f),
        Cap(69,"Num"),Cap(98,"/"),Cap(55,"×"),Cap(74,"−")),
    listOf(Cap(15,"Tab",1.5f)) + strip(16,"Q W E R T Y U I O P ´ [") + Cap(28,"Enter",1.5f) +
        gap(.35f) + listOf(Cap(111,"Del"),Cap(107,"End"),Cap(109,"Pg↓"),gap(.35f)) +
        strip(71,"7 8 9") + Cap(78,"+",1f,2f),
    listOf(Cap(58,"Caps",1.75f)) + strip(30,"A S D F G H J K L Ç ~") + Cap(43,"]") +
        Cap(28,"↵",1.25f) + gap(3.7f) + strip(75,"4 5 6"),
    listOf(Cap(42,"Shift",1.25f),Cap(86,"\\")) + strip(44,"Z X C V B N M , . ;") +
        listOf(Cap(89,"/"),Cap(54,"Shift",1.75f),gap(1.35f),Cap(103,"↑"),gap(1.35f)) +
        strip(79,"1 2 3") + Cap(96,"↵",1f,2f),
    listOf(Cap(29,"Ctrl",1.25f),Cap(125,"Win",1.25f),Cap(56,"Alt",1.25f),Cap(57,"Space",6.25f),
        Cap(100,"AltGr",1.25f),Cap(126,"Win",1.25f),Cap(127,"Menu",1.25f),Cap(97,"Ctrl",1.25f),
        gap(.35f),Cap(105,"←"),Cap(108,"↓"),Cap(106,"→"),gap(.35f),
        Cap(82,"0"),Cap(121,"."),Cap(83,","))
)
// The matrix index used for RGB is unrelated to Android's Linux scan code.
private val compactScans = listOf(
    (1..14).toList(),
    (15..27).toList() + 28,
    listOf(58) + (30..40) + listOf(43, 28),
    listOf(42, 86) + (44..53) + listOf(89, 54),
    listOf(29, 125, 56, 57, 100, 127, 97, 464)
)
internal val compactRows = rows.mapIndexed { y, row ->
    row.mapIndexed { x, key -> Cap(compactScans[y][x], key.label, key.width) }
}


internal fun Peripheral.layoutSize(): LayoutSize? = when {
    Role.KEYBOARD !in roles -> null
    matchesV60(vid, pid) -> LayoutSize.COMPACT
    vid == 0x1a2c && pid == 0x6004 -> LayoutSize.FULL
    else -> null
}

private val visibleScans = (fullRows + compactRows).flatten().map { it.scan }.toSet() - 0

internal class HeldKeys(private val pulse: (Int) -> Unit = {}) {
    var down by mutableStateOf(emptySet<Int>())
        private set
    var presses by mutableIntStateOf(0)
        private set
    var peak by mutableIntStateOf(0)
        private set
    fun clear() { down = emptySet(); presses = 0; peak = 0 }
    fun handle(id: Int, event: KeyEvent): Boolean {
        if (event.deviceId != id || !event.isFromSource(InputDevice.SOURCE_KEYBOARD)) return false
        val scan = when (event.scanCode) {
            0 -> fallbackScan(event.keyCode)
            139 -> 127 // KEY_MENU
            95 -> 121 // KEY_KPJPCOMMA
            else -> event.scanCode
        }
        return update(scan, event.action, event.repeatCount)
    }

    internal fun update(scan: Int, action: Int, repeat: Int): Boolean {
        if (scan !in visibleScans) return false
        when (action) {
            KeyEvent.ACTION_DOWN -> if (repeat == 0 && scan !in down) {
                down = down + scan
                peak = maxOf(peak, down.size)
                presses++
                pulse(scan)
            }
            KeyEvent.ACTION_UP -> down = down - scan
            else -> return false
        }
        return true
    }
}

@Composable
internal fun TestBoard(keyboard: Peripheral?, active: Boolean, compact: Boolean, expanded: Boolean, pt: Boolean = true,
    layout: LayoutSize=if(compact) LayoutSize.COMPACT else LayoutSize.FULL, standard:Standard=Standard.ABNT2) {
    val activity = LocalContext.current as MainActivity
    val scope = rememberCoroutineScope()
    val flashing = remember(keyboard, active, layout, standard) { mutableStateMapOf<Int, Job>() }
    fun pulse(scan: Int) {
        flashing.remove(scan)?.cancel()
        flashing[scan] = scope.launch {
            delay(155)
            flashing.remove(scan)
        }
    }
    val held = remember(keyboard, active, layout, standard) { HeldKeys(::pulse) }
    DisposableEffect(held) {
        fun clear() {
            held.clear()
            flashing.values.forEach { it.cancel() }
            flashing.clear()
        }
        val listening = active && keyboard != null
        if (listening) {
            activity.testInput = { event -> held.handle(keyboard!!.id, event) }
            activity.clearInput = ::clear
        }
        onDispose {
            if (listening) {
                activity.testInput = null
                activity.clearInput = null
            }
            clear()
        }
    }
    val board = remember(layout, standard) { layoutRows(layout,standard) }
    var expected by remember(held) { mutableStateOf(emptySet<Int>()) }
    if (expanded && active) {
        Text(if (pt) "Ghosting • toque nas teclas que pretende testar e segure a combinação no teclado físico."
            else "Ghosting • tap the keys to test, then hold the combination on the physical keyboard.")
        if (expected.isNotEmpty()) {
            val missing = (expected - held.down).size
            val extra = (held.down - expected).size
            Text(if(pt) "Alvo ${expected.size}  ·  Ausentes $missing  ·  Extras $extra  ·  O Android também pode filtrar teclas."
                else "Target ${expected.size}  ·  Missing $missing  ·  Extra $extra  ·  Android may also filter keys.")
            LabelAction({expected=emptySet()}) {Text(if(pt) "Limpar alvo" else "Clear target")}
        }
    }
    val width = board.maxOf { line -> line.sumOf { it.width.toDouble() }.toFloat() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = (maxWidth / width).coerceIn(if (expanded) 30.dp else 22.dp, 66.dp)
        Box(Modifier.horizontalScroll(rememberScrollState()).height(unit * board.size)) {
            board.forEachIndexed { y, row ->
                var x = 0f
                row.forEach { k ->
                    if (k.scan != 0) {
                        val colors = MaterialTheme.colorScheme
                        val flash = k.scan in flashing
                        val pressed = k.scan in held.down
                        val target = when {
                            flash -> colors.primary
                            pressed -> colors.tertiaryContainer
                            k.scan in expected -> colors.secondaryContainer
                            else -> colors.surface
                        }
                        // The inactive Home diagram needs no per-key animation jobs.
                        val background = if (expanded || active) {
                            animateColorAsState(target, tween(if (flash) 30 else 110), label = "key").value
                        } else target
                        val shape = RoundedCornerShape(4.dp)
                        Box(Modifier.offset(unit * x, unit * y)
                            .size(unit * k.width, unit * k.height).padding(1.dp)
                            .background(background, shape)
                            .border(1.dp, colors.primary.copy(alpha = if (pressed) 1f else .45f), shape)
                            .clickable {
                                if (expanded && active) expected = if (k.scan in expected) expected-k.scan else expected+k.scan
                                pulse(k.scan)
                            }, contentAlignment = Alignment.Center) {
                            Text(k.label, color = when {
                                flash -> colors.onPrimary
                                pressed -> colors.onTertiaryContainer
                                else -> colors.onSurface
                            }, fontSize = (unit.value * if (k.label.length >= 4) .31f else .39f).coerceAtMost(16f).sp,
                                maxLines = 1, softWrap = false)
                        }
                    }
                    x += k.width
                }
            }
            Spacer(Modifier.width(unit * width))
        }
    }
    if (active) {
        Text(if(pt) "Agora ${held.down.size}   ·   Pico ${held.peak}   ·   Pressões ${held.presses}"
            else "Held ${held.down.size}   ·   Peak ${held.peak}   ·   Presses ${held.presses}")
        LinearProgressIndicator(progress={held.down.size.toFloat()/maxOf(1,held.peak,expected.size)},
            modifier=Modifier.fillMaxWidth())
    }
}

@Composable
internal fun KeyTester(inputs:List<Peripheral>,pt:Boolean,initial:Int?,model:Boolean,
                       light:Lighting,paused:Float?,applied:Boolean,layoutPreset:LayoutSize?=null,close:()->Unit) {
    val devices=inputs.filter { Role.KEYBOARD in it.roles }
    var chosen by remember { mutableStateOf(initial ?: devices.singleOrNull()?.id) }
    val device=devices.firstOrNull { it.id==chosen } ?: devices.singleOrNull()?.takeIf { chosen==null }
    val context=LocalContext.current
    val prefs=remember { context.getSharedPreferences("keyboard-view",0) }
    val profile=device?.let { "${it.vid}_${it.pid}" } ?: "preview"
    val suggested=device?.layoutSize() ?: if(model && device==null) LayoutSize.COMPACT else LayoutSize.FULL
    var size by remember(profile, layoutPreset) {
        mutableStateOf(layoutPreset ?: LayoutSize.entries.getOrNull(prefs.getInt(profile, -1)) ?: suggested)
    }
    var region by remember(profile, layoutPreset) {
        val saved = Standard.entries.getOrNull(prefs.getInt("std$profile", -1))
        mutableStateOf(if (layoutPreset != null) Standard.ABNT2 else saved ?: Standard.ABNT2)
    }
    var mode by remember { mutableIntStateOf(if(model) 1 else 0) }
    var full by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(!model) }
    var reset by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf(Graphics(prefs.getInt("quality",0),prefs.getBoolean("shadow",true),
        prefs.getBoolean("reflection",true),prefs.getBoolean("aa",true),prefs.getInt("fps",60))) }
    fun save(g:Graphics) {
        options=g
        prefs.edit().putInt("quality",g.quality).putBoolean("aa",g.aa).putBoolean("shadow",g.shadows)
            .putBoolean("reflection",g.reflections).putInt("fps",g.fps).apply()
    }
    fun t(a:String,b:String)=if(pt)a else b
    val v60=size==LayoutSize.COMPACT && region==Standard.ABNT2 &&
        (device==null || matchesV60(device.vid,device.pid))
    val desc=if(v60) t("Aurum V60 · referência","Aurum V60 · reference") else t("Modelo genérico","Generic model")
    BackHandler { if(full)full=false else close() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=8.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                LabelAction({if(full)full=false else close()}) { Text(if(full)t("Reduzir","Shrink") else t("‹ Voltar","‹ Back")) }
                if(!full) {
                    listOf("2D","3D",t("Exposição","Showcase"),t("Teste 3D","3D test")).forEachIndexed { i,label ->
                        Choice(mode==i,{mode=i;panel=i==0 || (i==3 && device==null)},{Text(label)})
                    }
                    LabelAction({panel=!panel}) { Text(size.percent+" · "+region.name+" ▾") }
                }
                if(mode!=0) {
                    LabelAction({reset++}) {Text(t("Centralizar","Reset"))}
                    if(!full) LabelAction({full=true}) {Text(t("Tela cheia","Full screen"))}
                }
            }
            if(!full && panel) {
                Column(Modifier.heightIn(max=124.dp).verticalScroll(rememberScrollState())) {
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        devices.forEach { d -> Choice(device==d,{chosen=d.id},{Text(d.title(pt))}) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        LayoutSize.entries.forEach { s -> Choice(size==s,{size=s;prefs.edit().putInt(profile,s.ordinal).apply()},{Text(s.percent)}) }
                        Standard.entries.forEach { r -> Choice(region==r,{region=r;prefs.edit().putInt("std$profile",r.ordinal).apply()},{Text(r.name)}) }
                    }
                    if(mode!=0) {
                        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            listOf(t("Automática","Auto"),t("Baixa","Low"),t("Média","Medium"),t("Alta","High"),"Ultra").forEachIndexed { i,name ->
                                Choice(options.quality==i,{save(options.copy(quality=i))},{Text(name)})
                            }
                            Choice(options.shadows,{save(options.copy(shadows=!options.shadows))},{Text(t("Sombras","Shadows"))})
                            Choice(options.reflections,{save(options.copy(reflections=!options.reflections))},{Text(t("Reflexos","Reflections"))})
                            Choice(options.aa,{save(options.copy(aa=!options.aa))},{Text("MSAA")})
                            listOf(24,30,60,90,120).forEach { n->Choice(n==options.fps,{save(options.copy(fps=n))},{Text("$n FPS")}) }
                        }
                        Text(t("Arraste para girar. Pinça ou roda para zoom. Dois dedos ou Shift + arraste para mover.",
                            "Drag to orbit. Pinch or scroll to zoom. Two fingers or Shift + drag to pan."),style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if(mode==0) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(device?.name ?: t("Selecione um teclado físico USB ou Bluetooth.","Select a physical USB or Bluetooth keyboard."))
                    TestBoard(device,device!=null,size==LayoutSize.COMPACT,true,pt,size,region)
                    Text(t("Sem histórico. O Android pode reservar certas teclas.","No history. Android may reserve some keys."))
                }
            } else {
                val caps=remember(size,region) {layoutRows(size,region).positions()}
                val motion=LocalMotion.current
                var trigger by remember { mutableIntStateOf(64) }
                val scope=rememberCoroutineScope()
                val pulses=remember(device,mode) { mutableStateMapOf<Int,Job>() }
                val held=remember(device,mode) { HeldKeys { scan ->
                    trigger=scanToLed[scan] ?: trigger
                    pulses.remove(scan)?.cancel()
                    pulses[scan]=scope.launch {delay(85);pulses.remove(scan)}
                } }
                if(mode==3 && device!=null) DisposableEffect(device,held) {
                    val owner=context as MainActivity
                    fun clear() { held.clear();pulses.values.forEach { it.cancel() };pulses.clear() }
                    owner.testInput={ event ->held.handle(device.id,event) }
                    owner.clearInput=::clear
                    onDispose { owner.testInput=null;owner.clearInput=null;clear() }
                }
                val status=when {
                    mode==3 && device==null->t("Escolha o teclado acima","Select a keyboard above")
                    mode==3->"${device?.name} · ${held.down.size} ↓"
                    applied && v60 && device!=null ->t("Ajustes enviados ao V60","Settings sent to V60")
                    else -> effectName(light.mode,pt)
                }
                if(!full) Text(desc+" · "+t("Prévia RGB","RGB preview")+" · "+status,
                    style=MaterialTheme.typography.bodySmall,modifier=Modifier.horizontalScroll(rememberScrollState()))
                val mgr=context.getSystemService(android.app.ActivityManager::class.java)
                val auto=if(mgr.isLowRamDevice || mgr.memoryClass<192) 1 else 2
                val effective=if(options.quality==0)options.copy(quality=auto,aa=auto>1 && options.aa,adaptive=true) else options
                val scene=Scene(light,held.down+pulses.keys,mode==2,motion,if(light.previewOnly)paused else null,reset,trigger)
                var failed by remember { mutableStateOf(false) }
                if(failed || mgr.deviceConfigurationInfo.reqGlEsVersion<0x30000) {
                    Text(t("3D requer OpenGL ES 3.0. Use o modo 2D.","3D requires OpenGL ES 3.0. Use 2D mode."))
                } else key(caps,effective) {
                    val view=remember { ModelView(context,caps,effective,scene){ failed=true } }
                    androidx.compose.ui.viewinterop.AndroidView(factory={view},modifier=Modifier.weight(1f).fillMaxWidth(),
                        update={it.update(scene)})
                    androidx.lifecycle.compose.LifecycleResumeEffect(view) {
                        view.running(true)
                        onPauseOrDispose { view.running(false) }
                    }
                }
            }
        }
    }
}
