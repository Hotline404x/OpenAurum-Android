package io.github.hotline404x.openaurum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import kotlin.math.roundToInt

private val centers = buildMap<Int,Float> {
    for (row in rows) {
        var x = 0f
        for (k in row) {
            put(k.index, x + k.width/2)
            x += k.width
        }
    }
}

internal fun gradient(selection: Set<Int>, from:Int, to:Int): Map<Int,Int> {
    val points = centers.filterKeys { it in selection }
    val left = points.values.minOrNull() ?: return emptyMap()
    val span = (points.values.max()-left).coerceAtLeast(.01f)
    return points.mapValues { (_, x) ->
        val fraction = (x-left)/span
        listOf(0,8,16).sumOf { shift ->
            val a = (from shr shift) and 255
            val b = (to shr shift) and 255
            (a+(b-a)*fraction).roundToInt() shl shift
        }
    }
}

internal val perKeyScenes = listOf("Aurora","Sunset","Oceano")

private fun spectrum(start:Float, stride:Float) = Lighting(16,hue(start),
    paint=keys.associateWith { hue(start+(it%21)*stride) })

internal val presets = linkedMapOf(
    "Aurora" to spectrum(140f,9f),
    "Oceano" to spectrum(180f,3f),
    "Sunset" to spectrum(320f,5f),
    "Galaxy" to Lighting(16,0x33166e,9,paint=keys.associateWith {
        when ((it*37+it/21*5)%17) {
            0,9 -> 0xd6faff
            4,7,13 -> 0xec48ff
            else -> hue(225f+(it%21)*3.7f)
        }
    }),
    "Lava" to Lighting(15,0xff4109,10,0),
    "Ice" to Lighting(9,0x86eeff,9,1),
    "Forest" to Lighting(16,0x00a65a,9,paint=gradient(keys.toSet(),0x009873,0xc5ff36)),
    "Purple Dream" to Lighting(2,0xab65ff,9,0),
    "Electric Blue" to Lighting(10,0x126aff,10,2),
    "Cyberpunk" to Lighting(16, paint=gradient(keys.toSet(),0xff0077,0x00ffff)),
    "Frutiger Aero" to Lighting(16, paint=gradient(keys.toSet(),0x61ff61,0x0088ff)),
    "Neon" to Lighting(2,0xff27ed,10,2),
    "Rainbow" to Lighting(3, rainbow=true),
    "Ocean" to Lighting(5,0x0088ff,9,0),
    "AMOLED" to Lighting(0,0,0),
    "Minimalista" to Lighting(1,0xfff5eb,6),
    "Gamer" to Lighting(16,0x211242,paint=rows.flatten().filter { it.label in listOf("W","A","S","D") }
        .associate { it.index to 0xff3500 })
)

internal fun sceneTitle(id:String, pt:Boolean) = when(id) {
    "Oceano" -> if(pt) id else "Ocean gradient"
    "Ocean" -> if(pt) "Onda do oceano" else id
    "Sunset" -> if(pt) "Pôr do sol" else id
    else -> id
}

internal fun sceneCopy(title:String, saved:List<String>, pt:Boolean):String {
    val base=title + if(pt) " · cópia" else " · copy"
    return generateSequence(1){it+1}.map { if(it==1) base else "$base $it" }.first { it !in saved }
}

@Composable
private fun SceneStrip(light:Lighting) {
    // Draw one static sample on the actual matrix. The full animated preview uses Board.
    val colors=remember(light) {
        rows.mapIndexed { y,row -> row.mapIndexed { x,key ->
            when {
                light.mode==0 -> Color(0xff242735)
                light.mode==16 -> rgb(light.rgb(key.index))
                light.multi -> rgb(hue(x*25f+y*12f))
                else -> rgb(light.color).copy(alpha=when(light.mode) {
                    1 -> 1f
                    2 -> .28f+.72f*(1f-kotlin.math.abs(x-6)/8f)
                    9 -> if((x*7+y)%5==0) 1f else .20f
                    10 -> (.2f+.8f*(x%7)/6f)
                    else -> .22f+.78f*((x+if(light.mode==15)y else 0)%8)/7f
                })
            }
        } }
    }
    Canvas(Modifier.fillMaxWidth().height(42.dp).background(Color(0xff080b14),MaterialTheme.shapes.small)
        .padding(horizontal=7.dp,vertical=5.dp)) {
        val w=size.width/15f
        val h=size.height/5f
        rows.forEachIndexed { r,row ->
            var x=0f
            row.forEachIndexed { c,key ->
                val width=key.width*w
                drawRoundRect(colors[r][c],androidx.compose.ui.geometry.Offset(x,r*h),
                    androidx.compose.ui.geometry.Size(width*.91f,h*.78f),androidx.compose.ui.geometry.CornerRadius(h*.15f))
                x+=width
            }
        }
    }
}

@Composable
internal fun PresetPanel(pt:Boolean, ready:Boolean, current:Lighting, applied:Lighting?,
                         favorites:Set<String>,favorite:(String)->Unit, load:(String,Lighting)->Unit,
                         duplicate:(String,Lighting)->Unit, applyScene:(String,Lighting)->Unit) {
    fun t(a:String,b:String)=if(pt)a else b
    val audio=LocalAudio.current
    val c=MaterialTheme.colorScheme
    var onlyStars by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Choice(!onlyStars,{onlyStars=false},{Text(t("Cenas","Scenes")+" · "+presets.size)})
        Choice(onlyStars,{onlyStars=true},{Text(t("Favoritas","Favorites")+" · "+favorites.size)})
    }
    Text(if(onlyStars && favorites.isEmpty()) t("Toque na estrela de uma cena para salvá-la aqui.",
        "Star a scene to save it here.") else t("Toque na cena para ver a prévia. Aplicar grava no V60.",
        "Tap a scene to preview. Apply writes to the V60."),style=MaterialTheme.typography.bodySmall)
    presets.forEach { (id,light) ->
        if(onlyStars && id !in favorites) return@forEach
        key(id) {
            val title=sceneTitle(id,pt)
            val featured=id=="Aurora" || id=="Oceano"
            val tint=when(id) {
                "Aurora" -> Color(0xff39c794)
                "Oceano" -> Color(0xff2985f6)
                else -> c.primary
            }
            Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                .background(Brush.horizontalGradient(listOf(tint.copy(if(featured) .2f else .07f),c.surfaceVariant)))
                .padding(horizontal=12.dp,vertical=4.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { audio.play(Cue.SELECT); load(title,light) }
                        .padding(vertical=5.dp)) {
                        Text(title,style=MaterialTheme.typography.titleMedium,
                            color=if(current==light) c.primary else c.onSurface)
                        Text(if(light.mode==16) t("Por tecla · fixa","Per key · static") else effectName(light.mode,pt),
                            style=MaterialTheme.typography.bodySmall)
                    }
                    IconToggleButton(id in favorites,{audio.play(Cue.SELECT);favorite(id)}) {
                        Icon(if(id in favorites) Icons.Filled.Star else Icons.Outlined.Star,
                            t("Favoritar ","Favorite ")+title,
                            tint=if(id in favorites)c.primary else c.onSurface.copy(.45f))
                    }
                }
                Box(Modifier.fillMaxWidth().clickable(onClickLabel=t("Prévia","Preview")) {
                    audio.play(Cue.SELECT); load(title,light)
                }) { SceneStrip(light) }
                FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    LabelAction({duplicate(title,light)}) { Text(t("Duplicar","Duplicate")) }
                    Action({applyScene(title,light)},enabled=ready && applied!=light) {
                        Text(if(applied==light) t("Aplicada","Applied") else t("Aplicar","Apply"))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CopyProfile(pt:Boolean, names:List<String>, action:(String,Boolean)->Unit) {
    var rename by remember { mutableStateOf<Boolean?>(null) }
    var text by remember { mutableStateOf("") }
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        LabelAction({rename=true}) { Text(if(pt) "Renomear" else "Rename") }
        LabelAction({rename=false}) { Text(if(pt) "Duplicar" else "Duplicate") }
    }
    if(rename!=null) AlertDialog(onDismissRequest={rename=null},text={
        OutlinedTextField(text,{text=it.take(48)},singleLine=true,
            label={ Text(if(pt) "Novo nome" else "New name") },isError=text.trim() in names)
    },confirmButton={
        Action({action(text.trim(),rename==true); rename=null; text=""},
            enabled=validProfileName(text.trim()) && text.trim() !in names) { Text("OK") }
    },dismissButton={LabelAction({rename=null}) {Text(if(pt) "Cancelar" else "Cancel")} })
}
internal fun validProfileName(value:String) = value.isNotBlank() && value.length<=48 &&
    value.trim()==value && value.none { it.isISOControl() }

@Composable
internal fun RegionEditor(pt:Boolean, selected:Set<Int>, select:(Set<Int>)->Unit,
    ink:Int, setInk:(Int)->Unit, paint:(Map<Int,Int>)->Unit) {
    fun t(br:String,en:String)=if(pt) br else en
    var end by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0xff218b) }
    var editor by remember { mutableStateOf(false) }
    val regions = remember(pt) {
        val all = rows.flatten()
        linkedMapOf(t("Tudo","All") to keys.toSet(),
            "WASD" to all.filter { it.label in listOf("W","A","S","D") }.map { it.index }.toSet(),
            "1–0" to rows.first().subList(1,11).map { it.index }.toSet(),
            t("Esquerda","Left") to centers.filterValues { it<5f }.keys,
            t("Centro","Center") to centers.filterValues { it>=5f && it<10f }.keys,
            t("Direita","Right") to centers.filterValues { it>=10f }.keys)
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        regions.forEach { (name,group) -> Choice(group==selected,{select(group)},{Text(name)}) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for(c in listOf(0xff1a3b,0xff9238,0xffe331,0x24ff54,0x00efff,0x106bff,0xab45ff,0xffffff,0)) {
            val shape = androidx.compose.foundation.shape.CircleShape
            Box(Modifier.size(40.dp).background(rgb(c),shape).border(if(c==ink) 3.dp else 1.dp,
                MaterialTheme.colorScheme.onSurface,shape).clickable(onClickLabel=hexColor(c)){setInk(c)})
        }
    }
    Box(Modifier.fillMaxWidth().height(14.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(
        listOf(rgb(ink),rgb(end)))))
    OutlineAction({editor=true}) {Text(t("Cor final","End color")+"  "+hexColor(end))}
    if(editor) HexEditor(end,{editor=false}) {end=it; editor=false}
    Action({paint(gradient(selected,ink,end))},enabled=selected.size>1) {
        Text(t("Prévia de gradiente estático","Preview static gradient"))
    }
}
