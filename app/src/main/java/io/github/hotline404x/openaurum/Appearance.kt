package io.github.hotline404x.openaurum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import android.content.SharedPreferences
import androidx.compose.ui.graphics.*

internal data class Appearance(val theme:Int=0, val accent:Int=-1, val gradient:Boolean=false,
    val glass:Boolean=false, val opacity:Int=100, val motion:Int=100) {
    init { require(theme in 0..5 && accent in -1..0xffffff && opacity in 50..100 && motion in 0..100) }
    fun save(p:SharedPreferences) = p.edit().putInt("theme",theme).putInt("accent",accent)
        .putBoolean("gradient",gradient).putBoolean("glass",glass)
        .putInt("opacity",opacity).putInt("motion",motion).apply()

    val lightBars get() = theme==1 || theme==3
    fun colors():ColorScheme {
        val light = lightBars
        val base = when(theme) {
            1 -> lightColorScheme(primary=Color(0xff00685e))
            2 -> darkColorScheme(background=Color.Black,surface=Color.Black,surfaceVariant=Color(0xff111111),
                primary=Color(0xff76fbe1))
            3 -> lightColorScheme(background=Color(0xffc5effd),surface=Color(0xfff0fff9),
                primary=Color(0xff00598a),secondaryContainer=Color(0xffb3f3bc),surfaceVariant=Color(0xffcdeaf9))
            4 -> darkColorScheme(background=Color(0xff120923),surface=Color(0xff241032),
                surfaceVariant=Color(0xff321646),primary=Color(0xffff69cb),secondaryContainer=Color(0xff462e64))
            5 -> darkColorScheme(
                background=Color(0xff0d090b), surface=Color(0xff170d11),
                surfaceVariant=Color(0xff241318), onSurface=Color(0xfffff1f2),
                onSurfaceVariant=Color(0xffefcdd2), primary=Color(0xffff3b45),
                primaryContainer=Color(0xff800c22),onPrimaryContainer=Color.White,
                secondary=Color(0xffff7279),secondaryContainer=Color(0xff650d20),
                onSecondaryContainer=Color(0xffffe1e5), tertiary=Color(0xffff994d),
                outline=Color(0xffb26972),outlineVariant=Color(0xff59252e))
            else -> darkColorScheme(primary=Color(0xff68efd4),background=Color(0xff090d15),
                surface=Color(0xff0e1420),surfaceVariant=Color(0xff161d2b), onSurface=Color(0xffeef3fb),
                secondaryContainer=Color(0xff23364a),onSecondaryContainer=Color(0xffdeecff),
                outline=Color(0xff536074),outlineVariant=Color(0xff313d51))
        }
        var tone = if(accent<0) base.primary else rgb(accent)
        // Keep text legible even with a near-black or near-white custom accent.
        while(if(light) tone.luminance()>.155f else tone.luminance() < (if(theme==5) .245f else .32f))
            tone=lerp(tone, if(light) Color.Black else Color.White,.1f)
        return base.copy(primary=tone,onPrimary=if(light) Color.White else Color.Black,
            surfaceContainerHighest=base.surfaceVariant)
    }
}
internal fun SharedPreferences.appearance() = Appearance(getInt("theme",if(getBoolean("dark",true)) 0 else 1),
    getInt("accent",-1),getBoolean("gradient",false),getBoolean("glass",false),getInt("opacity",100),getInt("motion",100))
internal val LocalStyle = compositionLocalOf { Appearance() }

@Composable
internal fun AppearanceTools(a:Appearance, pt:Boolean, set:(Appearance)->Unit) {
    fun t(br:String,en:String)=if(pt) br else en
    val audio=LocalAudio.current
    var editor by remember { mutableStateOf(false) }
    Panel(t("Personalização","Appearance")) {
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(t("Escuro","Dark"),t("Claro","Light"),"AMOLED","Frutiger Aero","Cyberpunk",t("Vermelho Pichau","Pichau Red")).forEachIndexed { i,label ->
                Choice(i==a.theme,{set(a.copy(theme=i))},{Text(label)})
            }
        }
        val color = MaterialTheme.colorScheme.primary.toArgb() and 0xffffff
        OutlineAction({editor=true}) { Text(t("Destaque","Accent")+"  "+hexColor(color)) }
        if(a.accent>=0) LabelAction({set(a.copy(accent=-1))}) {Text(t("Cor padrão","Default color"))}
        if(editor) HexEditor(if(a.accent<0) color else a.accent,{editor=false}) {set(a.copy(accent=it)); editor=false}
        Text(t("O contraste do destaque é ajustado ao tema.","Accent contrast adapts to the theme."))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Choice(a.gradient,{set(a.copy(gradient=!a.gradient))},{Text(t("Gradiente RGB","RGB gradient"))})
            Choice(a.glass,{set(a.copy(glass=!a.glass))},{Text(t("Vidro líquido","Liquid glass"))})
        }
        Text(t("Opacidade dos cartões","Card opacity")+"  ·  ${a.opacity}%")
        Slider(a.opacity.toFloat(),{set(a.copy(opacity=it.toInt()))},onValueChangeFinished={audio.play(Cue.SELECT)},steps=9,valueRange=50f..100f)
        Text(t("Intensidade das animações","Motion intensity")+"  ·  ${a.motion}%")
        Slider(a.motion.toFloat(),{set(a.copy(motion=it.toInt()))},onValueChangeFinished={audio.play(Cue.SELECT)},steps=9,valueRange=0f..100f)
    }
}
