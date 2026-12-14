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
private fun OutputSummary(audio:AppAudio,pt:Boolean) {
    if(audio.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
    audio.output?.let { check ->
        Text(check.describe(pt),style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun AudioHint(pt:Boolean) {
    val audio=LocalAudio.current
    val reason=audio.policy
    if(!audio.options.enabled) return
    if(reason==AudioStatus.READY && audio.companionBuild) {
        Column(Modifier.fillMaxWidth()) {
            OutlinedButton(audio::testOutput,enabled=!audio.checking) {
                Text(if(pt) "Testar saída de áudio" else "Test audio output")
            }
            OutputSummary(audio,pt)
            if(audio.testResult==AudioStatus.FAIL)
                Text(if(pt) AudioStatus.FAIL.pt else AudioStatus.FAIL.en)
        }
        return
    }
    if(reason !in setOf(AudioStatus.SILENT,AudioStatus.MEDIA,AudioStatus.DND,AudioStatus.UNKNOWN)) return
    Column(Modifier.fillMaxWidth()) {
        Text(if(pt) reason.pt else reason.en,style=MaterialTheme.typography.bodyMedium)
        if(reason==AudioStatus.SILENT) {
            Text(if(pt) "Permitir sons do OpenAurum mesmo no silencioso?" else "Allow OpenAurum sounds even in silent mode?",
                style=MaterialTheme.typography.bodySmall)
            OutlinedButton(audio::enableQuietAndTest) { Text(if(pt) "Ativar e testar" else "Enable and test") }
        }
    }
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
                    Text(message(audio.testResult ?: audio.policy),Modifier.weight(1f),
                        style=MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(audio::testOutput,enabled=!audio.checking) {
                Text(t("Testar saída de áudio","Test audio output"))
            }
            OutputSummary(audio,pt)
            if(audio.policy==AudioStatus.SILENT) {
                Text(t("Ative a opção abaixo para permitir sons só neste app.",
                    "Enable the option below to allow sounds in this app."),style=MaterialTheme.typography.bodySmall)
            }
            Setting(t("Tocar no silencioso e na vibração","Play in silent and vibrate modes"),
                audio.allowQuiet,audio::changeQuietPolicy)
            Setting(t("Modo de compatibilidade","Compatibility mode"),
                audio.compatibility,audio::changeCompatibility)
            Setting(t("Usar áudio direto","Use direct audio"),audio.direct,audio::chooseDirect)
            Text(t("Se ouvir só as três notas, use áudio direto. Se a saída for USB ou Bluetooth, confira a saída de mídia no Android.",
                "If only the three notes play, use direct audio. For USB or Bluetooth, check Android media output."),
                style=MaterialTheme.typography.bodySmall)
            Text(t("Mídia do celular","Phone media")+"  ·  "+audio.mediaLevel+" / "+audio.mediaMaximum,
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
