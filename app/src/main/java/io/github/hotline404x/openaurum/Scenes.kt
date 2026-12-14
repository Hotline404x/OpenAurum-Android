package io.github.hotline404x.openaurum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

internal val presets = linkedMapOf(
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

@Composable
internal fun PresetPanel(pt:Boolean, load:(String,Lighting)->Unit) {
    Panel(if(pt) "Perfis prontos" else "Presets") {
        presets.forEach { (name, light) ->
            val swatch = remember(light) {
                val stops = when {
                    light.rainbow -> (0..5).map { rgb(hue(it * 60f)) }
                    light.paint.isNotEmpty() -> {
                        val paint = light.paint.values
                        listOf(rgb(if (paint.size < keys.size) light.color else paint.first()), rgb(paint.last()))
                    }
                    else -> listOf(rgb(light.color),rgb(light.color).copy(.4f))
                }
                Brush.linearGradient(stops)
            }
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { load(name,light) }
                .heightIn(min=50.dp).padding(horizontal=6.dp,vertical=4.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(36.dp).background(swatch,MaterialTheme.shapes.small))
                Column(Modifier.weight(1f)) {
                    Text(name,style=MaterialTheme.typography.titleMedium)
                    Text(effectName(light.mode,pt),style=MaterialTheme.typography.bodySmall,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleLarge)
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
        regions.forEach { (name,group) -> FilterChip(group==selected,{select(group)},{Text(name)}) }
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
