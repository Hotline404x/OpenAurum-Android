package io.github.hotline404x.openaurum

import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private fun glyph(data:String) = ImageVector.Builder("Studio",24.dp,24.dp,24f,24f)
    .addPath(PathParser().parsePathString(data).toNodes(), stroke=SolidColor(Color.Black),
        strokeLineWidth=1.75f,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round).build()

private val glyphs by lazy { mapOf(
    0 to glyph("M3 10 L12 3 L21 10 V20 H15 V14 H9 V20 H3 Z"),
    1 to glyph("M2 5 H22 V19 H2 Z M6 9 h1 M10 9 h1 M14 9 h1 M18 9 h0.1 M6 12 h1 M10 12 h1 M14 12 h1 M18 12 h0.1 M8 15 H16"),
    5 to mouseIcon,
    8 to glyph("M2 12 H6 L8 5 L11 19 L14 8 L17 15 L19 12 H22"),
    3 to glyph("M3 8 L12 3 L21 8 L12 13 Z M3 12 L12 17 L21 12 M3 16 L12 21 L21 16"),
    6 to glyph("M8 3 H16 M10 3 V10 L4 19 Q3 21 6 21 H18 Q21 21 20 19 L14 10 V3 M8 14 H16"),
    4 to glyph("M3 6 H7 M11 6 H21 M3 12 H13 M17 12 H21 M3 18 H7 M11 18 H21 M7 4 H11 V8 H7 Z M13 10 H17 V14 H13 Z M7 16 H11 V20 H7 Z")
) }

internal fun section(id:Int) = when(id) { 2 -> 1; 7 -> 4; else -> id }
internal val sections = listOf(0,1,5,3,6,8,4)
private val tile = RoundedCornerShape(14.dp)

internal val studioType = Typography().let { type ->
    type.copy(
        headlineSmall=type.headlineSmall.copy(fontWeight=FontWeight.Bold, letterSpacing=(-.6).sp),
        titleLarge=type.titleLarge.copy(fontWeight=FontWeight.SemiBold, letterSpacing=(-.4).sp),
        titleMedium=type.titleMedium.copy(fontWeight=FontWeight.SemiBold,letterSpacing=.1.sp),
        bodyLarge=type.bodyLarge.copy(fontSize=14.sp,lineHeight=20.sp),
        bodyMedium=type.bodyMedium.copy(fontSize=13.sp,lineHeight=18.sp),
        labelLarge=type.labelLarge.copy(fontSize=13.sp,fontWeight=FontWeight.SemiBold))
}

@Composable
private fun SideBar(tab:Int, titles:List<String>, wide:Boolean, logo:Boolean, choose:(Int)->Unit) {
    val colors=MaterialTheme.colorScheme
    val motion=LocalMotion.current
    Column(Modifier.width(if(wide) 148.dp else 96.dp).fillMaxHeight().background(colors.surface)
        .verticalScroll(rememberScrollState()).padding(horizontal=5.dp, vertical=4.dp),
        verticalArrangement=Arrangement.spacedBy(2.dp,Alignment.CenterVertically),
        horizontalAlignment=Alignment.CenterHorizontally) {
        if(logo) Row(Modifier.padding(bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
            Image(painterResource(R.drawable.mobicore),null,Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
            if(wide) Text("  MOBICORE", fontWeight=FontWeight.Bold, letterSpacing=1.sp, fontSize=11.sp)
        }
        sections.forEach { id ->
            val active=section(tab)==id
            val tint by animateColorAsState(if(active) colors.primary else colors.onSurface.copy(.72f),
                tween(if(motion) 145 else 0),label="navigation")
            val position by animateFloatAsState(if(active) 1f else 0f,tween(if(motion) 130 else 0),label="rail")
            Box(Modifier.fillMaxWidth().clip(tile)
                .background(Brush.horizontalGradient(listOf(colors.primary.copy(.17f*position),colors.primary.copy(.035f*position))))
                .selectable(active,role=androidx.compose.ui.semantics.Role.Tab,onClick={choose(id)})
                .heightIn(min=48.dp)) {
                Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(22.dp*position).background(tint,tile))
                @Composable fun Mark() = Icon(glyphs.getValue(id),null,Modifier.size(21.dp),tint=tint)
                @Composable fun Caption() = Text(titles[id],color=tint,fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,
                    fontSize=if(wide) 13.sp else 11.sp,lineHeight=14.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                if(wide) Row(Modifier.align(Alignment.CenterStart).padding(start=12.dp,end=4.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Mark(); Caption()
                } else Column(Modifier.align(Alignment.Center).padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(2.dp)) { Mark(); Caption() }
            }
        }
    }
}

internal data class SessionUi(val connected:Boolean, val busy:Boolean, val pending:Boolean,
    val writing:Boolean, val demo:Boolean, val status:String, val applicable:Boolean, val showV60:Boolean = true)

@Composable
private fun Toolbar(title:String, tab:Int, state:SessionUi, pt:Boolean, connect:()->Unit, applyLight:()->Unit) {
    fun t(a:String,b:String)=if(pt)a else b
    val colors=MaterialTheme.colorScheme
    val motion=LocalMotion.current
    val dot by animateColorAsState(if(state.connected) Color(0xff33c686) else Color(0xff89919f),
        tween(if(motion) 180 else 0),label="connection")
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=3.dp)) {
        val keyboard=tab==1 || tab==2
        val narrow=maxWidth<625.dp
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(9.dp,Alignment.Start)) {
            if(!narrow) {
                Column(Modifier.width(this@BoxWithConstraints.maxWidth - if(keyboard) 384.dp else 287.dp)) {
                    Text("MOBICORE",color=colors.primary, fontSize=10.sp,letterSpacing=2.sp,fontWeight=FontWeight.Bold,lineHeight=13.sp)
                    Text(title,style=MaterialTheme.typography.titleLarge)
                }
            }
            if (state.showV60) {
                val waiting=state.busy || state.pending
                if(waiting && motion) CircularProgressIndicator(Modifier.size(15.dp),strokeWidth=2.dp)
                else Canvas(Modifier.size(16.dp)) {
                    drawCircle(dot.copy(.2f))
                    drawCircle(dot,radius=size.width*.29f)
                }
                Text(state.status,style=MaterialTheme.typography.labelMedium,
                    modifier=Modifier.widthIn(max=if(narrow) 90.dp else if(keyboard) 118.dp else 170.dp))
                Action(connect,enabled=!waiting && !state.demo,
                    style=if(state.connected) ActionStyle.Outline else ActionStyle.Solid) {
                    Text(if(state.connected) t("Desconectar","Disconnect") else t("Conectar","Connect"))
                }
                if(keyboard) Action(applyLight,enabled=state.applicable && !waiting) {
                    Text(if(state.writing) t("Aplicando…","Applying…") else t("Aplicar","Apply"))
                }
            } else {
                if (narrow) Text(title, style = MaterialTheme.typography.titleMedium)
                Text(state.status, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                    modifier = Modifier.widthIn(max = if (narrow) 115.dp else 170.dp))
                Action(connect) { Text(t("Conectar", "Connect")) }
            }
        }
    }
}

@Composable
internal fun StudioShell(tab:Int, titles:List<String>, pt:Boolean, state:SessionUi,
    choose:(Int)->Unit, connect:()->Unit, applyLight:()->Unit, content:@Composable (Boolean)->Unit) {
    val colors=MaterialTheme.colorScheme
    val style=LocalStyle.current
    val wash=if(style.gradient) listOf(Color(0x24ff0088),Color(0x210088ff),Color(0x2100ffbb))
        else listOf(colors.primary.copy(if(style.theme==2) 0f else .047f),Color.Transparent,Color.Transparent)
    Surface(Modifier.fillMaxSize(),color=colors.background) {
        BoxWithConstraints(Modifier.background(Brush.linearGradient(wash)).safeDrawingPadding().imePadding()) {
            val wide=maxWidth>=1000.dp
            val rail=if(wide) 148.dp else 96.dp
            val split=maxWidth-rail>=545.dp
            val compact=maxHeight<155.dp && WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)>0
            Row(Modifier.fillMaxSize()) {
                SideBar(tab,titles,wide,this@BoxWithConstraints.maxHeight>=360.dp,choose)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if(!compact) {
                        Toolbar(titles[if(tab==2) 1 else tab],tab,state,pt,connect,applyLight)
                        HorizontalDivider(color=colors.onSurface.copy(.075f))
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        key(tab) { content(split) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeyboardStage(light:Lighting, profile:String?, pt:Boolean, editable:Boolean, selected:Set<Int>,
    preview:State<Int?>, spin:SpinCursor, select:(Int)->Unit) {
    val colors=MaterialTheme.colorScheme
    val live by remember { derivedStateOf { preview.value != null } }
    val accent by animateColorAsState(rgb(light.color), tween(if(LocalMotion.current) 190 else 0),label="glow")
    val rim=if(light.multi || light.mode==16) listOf(Color(0xff46e9d6),Color(0xff7077fc),Color(0xfffc60bc))
        else listOf(accent.copy(.4f),accent,accent.copy(.4f))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(
        Brush.linearGradient(listOf(Color(0xff202638),Color(0xff10131e),Color(0xff151b2d))))
        .padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("AURUM  V60",Modifier.weight(1f),color=Color.White,letterSpacing=1.3.sp,fontWeight=FontWeight.Bold)
            Text(if(pt) "PRÉVIA" else "PREVIEW", color=Color(0xffbbc6de), fontSize=10.sp,letterSpacing=1.2.sp)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xff090c14)).padding(6.dp)) {
            Board(light,selected,editable,preview,spin,select)
            Spacer(Modifier.padding(top=5.dp).height(2.dp).fillMaxWidth().background(Brush.horizontalGradient(rim)))
        }
        FlowRow(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(effectName(light.mode,pt), color=Color.White,style=MaterialTheme.typography.labelLarge)
            Text(profile?.takeUnless { live } ?: if(pt) "Rascunho" else "Draft",color=Color(0xffb1bcd1),
                style=MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun ModeStrip(pt:Boolean, painted:Boolean, choose:(Int)->Unit) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(tile).background(colors.onSurface.copy(.07f)).padding(3.dp)) {
        listOf(if(pt) "Iluminação" else "Lighting",if(pt) "Por tecla" else "Per key").forEachIndexed { i,label ->
            val active=painted==(i==1)
            val bg by animateColorAsState(if(active) colors.primary else Color.Transparent,
                tween(if(LocalMotion.current) 145 else 0),label="mode")
            Box(Modifier.weight(1f).clip(tile).background(bg).selectable(active,onClick={choose(i+1)})
                .heightIn(min=42.dp).padding(5.dp),contentAlignment=Alignment.Center) {
                Text(label,style=MaterialTheme.typography.labelLarge,color=if(active) colors.onPrimary else colors.onSurface)
            }
        }
    }
}

@Composable
internal fun Fold(title:String, expandedInitially:Boolean=false, content:@Composable ColumnScope.()->Unit) {
    val audio=LocalAudio.current
    var expanded by remember { mutableStateOf(expandedInitially) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clip(tile).clickable { audio.click(); expanded=!expanded }.heightIn(min=48.dp).padding(horizontal=10.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            Text(if(expanded) "−" else "+",color=MaterialTheme.colorScheme.primary, fontSize=22.sp)
        }
        if(LocalMotion.current) AnimatedVisibility(expanded,
            enter=fadeIn(tween(120))+expandVertically(tween(150)),exit=fadeOut(tween(80))+shrinkVertically(tween(110))) {
            Column(verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
        } else if(expanded) Column(verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}

@Composable
internal fun Destination(id:Int, name:String, detail:String, open:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(tile).background(c.onSurface.copy(.045f)).clickable(onClick=open)
        .padding(12.dp), verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Icon(glyphs.getValue(id),null,tint=c.primary,modifier=Modifier.size(25.dp))
        Column(Modifier.weight(1f)) {
            Text(name,style=MaterialTheme.typography.titleMedium)
            Text(detail,style=MaterialTheme.typography.bodyMedium,color=c.onSurface.copy(.73f))
        }
        Text("›",style=MaterialTheme.typography.titleLarge,color=c.primary)
    }
}
