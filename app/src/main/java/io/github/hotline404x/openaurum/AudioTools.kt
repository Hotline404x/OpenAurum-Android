package io.github.hotline404x.openaurum

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun Choice(selected:Boolean, onClick:()->Unit, label:@Composable ()->Unit,
                    leadingIcon:(@Composable ()->Unit)?=null) {
    val audio=LocalAudio.current
    FilterChip(selected,{audio.play(Cue.SELECT); onClick()},label,leadingIcon=leadingIcon)
}

@Composable
internal fun Toggle(checked:Boolean, change:(Boolean)->Unit, enabled:Boolean=true) {
    val audio=LocalAudio.current
    Switch(checked,{ change(it); audio.play(Cue.SELECT) },enabled=enabled)
}

@Composable
internal fun AudioTools(pt:Boolean) {
    val audio=LocalAudio.current
    val state=audio.options
    fun t(a:String,b:String)=if(pt)a else b
    @Composable fun Setting(name:String,checked:Boolean,change:(Boolean)->Unit) {
        Row(Modifier.fillMaxWidth().toggleable(checked,role=Role.Switch) {
            change(it)
            audio.play(Cue.SELECT)
        }.heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(name,Modifier.weight(1f))
            Switch(checked,onCheckedChange=null)
        }
    }
    Panel(t("Áudio","Audio")) {
        Setting(t("Efeitos sonoros","Sound effects"),state.enabled) { audio.configure(state.copy(enabled=it)) }
        if(state.enabled) {
            fun message(status:AudioStatus)=if(pt) status.pt else status.en
            if(audio.failed) {
                Text(message(AudioStatus.FAIL),color=MaterialTheme.colorScheme.error)
                OutlinedButton({audio.reload()}) { Text(t("Recarregar","Reload")) }
            } else if(!audio.loaded) LinearProgressIndicator(Modifier.fillMaxWidth())
            else {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Button({audio.play(Cue.START,test=true)}) { Text(t("Testar som","Test sound")) }
                    Text(message(audio.testResult ?: audio.status()),Modifier.weight(1f),
                        style=MaterialTheme.typography.bodySmall)
                }
            }
            Setting(t("Tocar no silencioso e na vibração","Play in silent and vibrate modes"),
                audio.allowQuiet,audio::changeQuietPolicy)
            Setting(t("Modo de compatibilidade","Compatibility mode"),
                audio.compatibility,audio::changeCompatibility)
            Text(t("Use o volume de mídia. Se o teste continuar mudo, ative a compatibilidade e teste de novo.",
                "Use media volume. If the test is still silent, enable compatibility and try again."),
                style=MaterialTheme.typography.bodySmall)
            var volume by remember(state.volume) { mutableFloatStateOf(state.volume.toFloat()) }
            Text(t("Volume dos efeitos","Effects volume")+"  ·  "+volume.roundToInt()+"%")
            Slider(volume,{volume=it},valueRange=0f..100f,onValueChangeFinished={
                audio.configure(state.copy(volume=volume.roundToInt()))
                audio.play(Cue.SELECT)
            })
            Setting(t("Som de inicialização","Startup sound"),state.startup) { audio.configure(state.copy(startup=it)) }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Timbre.entries.forEach { style ->
                    FilterChip(state.style==style,{audio.configure(state.copy(style=style))},
                        { Text(if(pt)style.pt else style.en) })
                }
            }
            if(audio.loaded) {
                Text(t("Ouvir efeitos","Preview sounds"),style=MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Cue.entries.forEach { cue ->
                        OutlinedButton({audio.play(cue,test=true)}) {Text(if(pt)cue.pt else cue.en)}
                    }
                }
                audio.testResult?.let { Text(message(it),style=MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
