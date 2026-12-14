package io.github.hotline404x.openaurum

import androidx.compose.foundation.layout.*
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
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(name,Modifier.weight(1f))
            Toggle(checked,change)
        }
    }
    Panel(t("Áudio","Audio")) {
        Setting(t("Efeitos sonoros","Sound effects"),state.enabled) { audio.configure(state.copy(enabled=it)) }
        if(state.enabled) {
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
            when {
                audio.failed -> Text(t("Áudio indisponível. Desative e reative os sons.",
                    "Audio unavailable. Switch sounds off and on again."),color=MaterialTheme.colorScheme.error)
                !audio.loaded -> LinearProgressIndicator(Modifier.fillMaxWidth())
                else -> {
                    var muted by remember { mutableStateOf(false) }
                    Text(t("Ouvir efeitos","Preview sounds"),style=MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        Cue.entries.forEach { cue ->
                            OutlinedButton({
                                muted=!audio.audible()
                                audio.play(cue,test=true)
                            }, enabled=state.volume>0) {Text(if(pt)cue.pt else cue.en)}
                        }
                    }
                    if(muted) Text(t("Confira o modo silencioso, Não perturbe e o volume do sistema.",
                        "Check silent mode, Do Not Disturb and system volume."))
                }
            }
        }
    }
}
