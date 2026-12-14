package io.github.hotline404x.openaurum

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

internal enum class Timbre(val pt:String,val en:String) {
    FUTURE("Futurista","Futuristic"), MINIMAL("Minimalista","Minimalist"), AERO("Frutiger Aero","Frutiger Aero")
}

internal data class AudioOptions(val enabled:Boolean=true, val volume:Int=35, val startup:Boolean=true,
                                val style:Timbre=Timbre.FUTURE) {
    init { require(volume in 0..100) }
    fun allowed(cue:Cue, test:Boolean, audible:Boolean) =
        enabled && volume>0 && audible && (test || cue!=Cue.START || startup)
}

internal enum class Cue(val pt:String,val en:String, val duration:Int, val gain:Float, vararg val notes:Int) {
    START("Inicialização","Startup",455,.78f, 62,69,76,78),
    CONNECT("Conexão","Connect",238,.76f, 69,76),
    DISCONNECT("Desconexão","Disconnect",225,.72f, 71,64),
    APPLY("Aplicar","Apply",126,.55f, 64,69),
    NAV("Navegação","Navigation",80,.38f, 66),
    CLICK("Clique","Click",42,.32f, 74),
    SELECT("Seleção","Selection",68,.42f, 78),
    SUCCESS("Sucesso","Success",282,.76f, 69,73,81),
    ERROR("Erro","Error",256,.70f, 62,57)
}

// Original synthesized motifs. PCM16 mono, 24 kHz. No network, decoding library or user audio.
internal fun soundWave(cue:Cue, style:Timbre):ByteArray {
    val rate=24000
    val count=(cue.duration*24*(if(style==Timbre.MINIMAL) .70 else 1.0)).toInt()
    val buffer=ByteBuffer.allocate(44+count*2).order(ByteOrder.LITTLE_ENDIAN)
    fun word(value:String) { buffer.put(value.toByteArray(Charsets.US_ASCII)) }
    word("RIFF"); buffer.putInt(36+count*2); word("WAVE"); word("fmt ")
    buffer.putInt(16); buffer.putShort(1); buffer.putShort(1); buffer.putInt(rate)
    buffer.putInt(rate*2); buffer.putShort(2); buffer.putShort(16)
    word("data"); buffer.putInt(count*2)
    val samples=DoubleArray(count)
    val gap=(count*.63/max(1,cue.notes.size-1)).toInt()
    val length=if(cue.notes.size==1) count else count-gap*(cue.notes.size-1)
    for((index,note) in cue.notes.withIndex()) {
        val f=440.0*2.0.pow((note-69)/12.0)
        for(i in 0 until length) {
            val t=i.toDouble()/rate
            val x=i.toDouble()/length
            val attack=(i/96.0).coerceAtMost(1.0)
            val envelope=attack*exp(-3.0*x)*min(1.0,(1-x)*10)
            val phase=2*PI*f*t
            val tone=when(style) {
                Timbre.MINIMAL -> sin(phase)
                Timbre.FUTURE -> sin(phase + .54*sin(2*phase)*exp(-10*x)) +
                    .21*sin(phase*.5)+.15*sin(phase*2.005)
                Timbre.AERO -> {
                    val p=phase*(1.0-.19*exp(-9*x))
                    sin(p)+.27*sin(2*p)+.13*sin(p*3.01)
                }
            }
            samples[index*gap+i]+=tone*envelope
        }
    }
    val scale=20500.0/samples.maxOf { abs(it) }
    samples.forEach { buffer.putShort((it*scale).roundToInt().toShort()) }
    return buffer.array()
}

internal class CueGate {
    private var lastUi=-1000L
    private var lastConnection=-1000L
    private var connection:Cue?=null
    fun accept(cue:Cue, now:Long):Boolean {
        when(cue) {
            Cue.CLICK, Cue.SELECT, Cue.NAV -> {
                if(now-lastUi<72) return false
                lastUi=now
            }
            Cue.CONNECT, Cue.DISCONNECT -> {
                // A single dongle can be announced both by InputManager and USB Host.
                if(connection==cue && now-lastConnection<650) return false
                connection=cue
                lastConnection=now
            }
            else -> Unit
        }
        return true
    }
}

internal enum class AudioStatus(val pt:String, val en:String) {
    OFF("Efeitos desligados","Effects off"),
    QUIET("Aumente o volume dos efeitos.","Turn up effects volume."),
    DND("Não perturbe está ativo.","Do Not Disturb is on."),
    SILENT("Celular no silencioso ou em vibração.","Phone is silent or vibrating."),
    MEDIA("Aumente o volume de mídia do celular.","Turn up your phone’s media volume."),
    UNKNOWN("Não foi possível verificar o áudio do Android.","Could not check Android audio settings."),
    LOADING("Preparando áudio…","Loading sounds…"),
    FAIL("O Android não iniciou o som. Tente recarregar.","Android could not start playback. Try reloading."),
    POOL("Teste iniciado pelo SoundPool.","SoundPool started the test."),
    PLAYER("Teste iniciado pelo MediaPlayer.","MediaPlayer started the test."),
    READY("Saída de mídia","Media output")
}

internal fun audioPolicy(options:AudioOptions, quietPhone:Boolean, allowQuiet:Boolean,
                         dnd:Boolean, media:Int):AudioStatus = when {
    !options.enabled -> AudioStatus.OFF
    options.volume==0 -> AudioStatus.QUIET
    dnd -> AudioStatus.DND
    quietPhone && !allowQuiet -> AudioStatus.SILENT
    media<=0 -> AudioStatus.MEDIA
    else -> AudioStatus.READY
}

internal fun effectGain(volume:Int, cue:Cue) =
    sqrt(volume.coerceIn(0,100)/100f)*cue.gain

// Launch can run before onResume or sample loading. Consume only once after both complete.
internal class StartupCue {
    private var pending=false
    fun request() { pending=true }
    fun cancel() { pending=false }
    fun take(foreground:Boolean, prepared:Boolean):Boolean {
        if(!pending || !foreground || !prepared) return false
        pending=false
        return true
    }
}
