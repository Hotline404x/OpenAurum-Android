package io.github.hotline404x.openaurum

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.io.File

internal fun SharedPreferences.audioOptions() = AudioOptions(
    getBoolean("soundOn",true),getInt("soundLevel",35).coerceIn(0,100),getBoolean("soundIntro",true),
    Timbre.entries.getOrNull(getInt("soundStyle",0)) ?: Timbre.FUTURE)

internal fun SharedPreferences.Editor.audio(value:AudioOptions):SharedPreferences.Editor =
    putBoolean("soundOn",value.enabled).putInt("soundLevel",value.volume)
        .putBoolean("soundIntro",value.startup).putInt("soundStyle",value.style.ordinal)

internal val LocalAudio = staticCompositionLocalOf<AppAudio> { error("Missing audio host") }

// All pool operations and callbacks run on the main thread. Only synthesis and cache I/O run on IO.
internal class AppAudio(context:Context, private val prefs:SharedPreferences) {
    private val app=context.applicationContext
    private val manager=app.getSystemService(AudioManager::class.java)
    private val notifications=app.getSystemService(NotificationManager::class.java)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val gate=CueGate()
    private var pool:SoundPool?=null
    private var loading:Job?=null
    private val samples=mutableMapOf<Cue,Int>()
    private val ready=mutableSetOf<Int>()
    private var pendingIntro=0L
    private var foreground=false
    private var quietClick:Job?=null
    var options by mutableStateOf(prefs.audioOptions())
        private set
    var loaded by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    init { if(options.enabled) load(options.style) }

    private fun unload() {
        loading?.cancel()
        quietClick?.cancel()
        pool?.release()
        pool=null
        samples.clear()
        ready.clear()
        pendingIntro=0L
        loaded=false
    }
    private fun load(style:Timbre) {
        unload()
        failed=false
        val bank=runCatching {
            SoundPool.Builder().setMaxStreams(3).setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        }.getOrNull() ?: run { failed=true; return }
        pool=bank
        bank.setOnLoadCompleteListener { source,id,status ->
            if(source!==pool) return@setOnLoadCompleteListener
            if(status!=0) { failed=true; return@setOnLoadCompleteListener }
            ready.add(id)
            loaded=ready.size==Cue.entries.size
            if(samples[Cue.START]==id && SystemClock.elapsedRealtime()<pendingIntro) play(Cue.START)
        }
        loading=scope.launch {
            try {
                for(cue in Cue.entries) {
                    val path=withContext(Dispatchers.IO) {
                        val file=File(app.cacheDir,"oa-sound1-${style.name}-${cue.name}.wav")
                        if(!file.isFile || file.length()<=44) {
                            val temp=File.createTempFile("snd",".wav",app.cacheDir)
                            try {
                                temp.writeBytes(soundWave(cue,style))
                                check(temp.renameTo(file) || file.isFile)
                            } finally { temp.delete() }
                        }
                        file.path
                    }
                    ensureActive()
                    val id=bank.load(path,1)
                    if(id==0) failed=true else samples[cue]=id
                }
            } catch(e:CancellationException) { throw e }
              catch(_:Exception) { failed=true }
        }
    }
    fun configure(value:AudioOptions) {
        val old=options
        options=value
        prefs.edit().audio(value).apply()
        if(!value.enabled) unload()
        else if(!old.enabled || old.style!=value.style || failed) load(value.style)
        else if(value.volume==0) pool?.autoPause()
    }
    fun resume() { foreground=true }
    fun pause() {
        foreground=false
        pendingIntro=0L
        quietClick?.cancel()
        pool?.autoPause()
    }
    fun close() { unload(); scope.cancel() }

    fun audible() = runCatching {
        manager.ringerMode==AudioManager.RINGER_MODE_NORMAL &&
            notifications.currentInterruptionFilter==NotificationManager.INTERRUPTION_FILTER_ALL &&
            manager.getStreamVolume(AudioManager.STREAM_SYSTEM)>0
    }.getOrDefault(false)

    // Let the action's more specific sound (navigation, write, etc.) replace the generic click.
    fun click() {
        if(!foreground || !options.enabled) return
        quietClick?.cancel()
        quietClick=scope.launch { delay(35); play(Cue.CLICK) }
    }
    fun play(cue:Cue, test:Boolean=false) {
        if(cue!=Cue.CLICK || test) quietClick?.cancel()
        if(!foreground || !options.enabled || !options.allowed(cue,test,audible())) return
        val id=samples[cue]
        val now=SystemClock.elapsedRealtime()
        if(id==null || id !in ready) {
            if(cue==Cue.START && !test) pendingIntro=now+350
            return
        }
        if(!test && !gate.accept(cue,now)) return
        pendingIntro=0L
        val gain=options.volume*.01f*cue.gain
        pool?.play(id,gain,gain,1,0,1f)
    }
}
