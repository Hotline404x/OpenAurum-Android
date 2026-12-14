package io.github.hotline404x.openaurum

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.MediaPlayer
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

// Pool and player callbacks run on the main thread. WAV synthesis and file I/O never do.
internal class AppAudio(context:Context, private val prefs:SharedPreferences) {
    private val app=context.applicationContext
    private val manager=app.getSystemService(AudioManager::class.java)
    private val notifications=app.getSystemService(NotificationManager::class.java)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val gate=CueGate()
    private var pool:SoundPool?=null
    private var player:MediaPlayer?=null
    private var loading:Job?=null
    private val samples=mutableMapOf<Cue,Int>()
    private val paths=mutableMapOf<Cue,String>()
    private val ready=mutableSetOf<Int>()
    private var pendingIntro=0L
    private var foreground=false
    private var quietClick:Job?=null
    var options by mutableStateOf(prefs.audioOptions())
        private set
    // Hardware-specific choices stay on this phone, including opt-in for quiet ringer modes.
    var allowQuiet by mutableStateOf(prefs.getBoolean("allowQuietMedia",false))
        private set
    var compatibility by mutableStateOf(prefs.getBoolean("audioCompat",false))
        private set
    var loaded by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var testResult by mutableStateOf<AudioStatus?>(null)
        private set

    init { if(options.enabled) load(options.style) }

    private fun stopPlayer() {
        player?.release()
        player=null
    }
    private fun unload() {
        loading?.cancel()
        quietClick?.cancel()
        stopPlayer()
        pool?.release()
        pool=null
        samples.clear()
        paths.clear()
        ready.clear()
        pendingIntro=0L
        loaded=false
        testResult=null
    }
    fun reload() = load(options.style)
    private fun load(style:Timbre) {
        unload()
        failed=false
        val bank=runCatching {
            SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
        }.getOrNull()
        pool=bank
        bank?.setOnLoadCompleteListener { source,id,status ->
            if(source!==pool) return@setOnLoadCompleteListener
            if(status==0) ready.add(id)
            if(samples[Cue.START]==id) startIfPending()
        }
        loading=scope.launch {
            try {
                for(cue in Cue.entries) {
                    val path=withContext(Dispatchers.IO) {
                        val file=File(app.cacheDir,"oa-sound2-${style.name}-${cue.name}.wav")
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
                    paths[cue]=path
                    val id=runCatching { bank?.load(path,1) }.getOrNull() ?: 0
                    if(id!=0) samples[cue]=id
                    if(cue==Cue.START && (id==0 || compatibility)) startIfPending()
                }
                loaded=true
                startIfPending()
            } catch(e:CancellationException) { throw e }
              catch(_:Exception) { failed=true }
        }
    }
    private fun startIfPending() {
        if(SystemClock.elapsedRealtime()<pendingIntro) play(Cue.START)
    }
    fun changeQuietPolicy(value:Boolean) {
        allowQuiet=value
        prefs.edit().putBoolean("allowQuietMedia",value).apply()
        testResult=null
        if(!value && status()!=AudioStatus.READY) { pool?.autoPause(); stopPlayer() }
    }
    fun changeCompatibility(value:Boolean) {
        compatibility=value
        prefs.edit().putBoolean("audioCompat",value).apply()
        testResult=null
        stopPlayer()
        pool?.autoPause()
    }
    fun configure(value:AudioOptions) {
        val old=options
        options=value
        prefs.edit().audio(value).apply()
        testResult=null
        if(!value.enabled) unload()
        else if(!old.enabled || old.style!=value.style || failed) load(value.style)
        else if(value.volume==0) { pool?.autoPause(); stopPlayer() }
    }
    fun resume() { foreground=true }
    fun pause() {
        foreground=false
        pendingIntro=0L
        quietClick?.cancel()
        pool?.autoPause()
        stopPlayer()
        testResult=null
    }
    fun close() { unload(); scope.cancel() }

    fun status():AudioStatus = runCatching {
        val filter=notifications.currentInterruptionFilter
        audioPolicy(options,manager.ringerMode!=AudioManager.RINGER_MODE_NORMAL,allowQuiet,
            filter!=NotificationManager.INTERRUPTION_FILTER_ALL && filter!=NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            manager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }.getOrDefault(AudioStatus.UNKNOWN)

    // Let the action's more specific sound replace the generic click.
    fun click() {
        if(!foreground || !options.enabled) return
        quietClick?.cancel()
        quietClick=scope.launch { delay(35); play(Cue.CLICK) }
    }
    private fun report(result:AudioStatus) {
        testResult=result
        android.util.Log.i("AurumAudio","Preview ${result.name}")
    }
    fun play(cue:Cue, test:Boolean=false) {
        if(cue!=Cue.CLICK || test) quietClick?.cancel()
        if(!foreground || !options.enabled) return
        val status=status()
        if(!options.allowed(cue,test,status==AudioStatus.READY)) {
            if(test) report(status)
            return
        }
        val now=SystemClock.elapsedRealtime()
        val path=paths[cue]
        if(path==null) {
            if(cue==Cue.START && !test) pendingIntro=now+480
            if(test) report(if(failed) AudioStatus.FAIL else AudioStatus.LOADING)
            return
        }
        if(!test && !gate.accept(cue,now)) return
        pendingIntro=0L
        val gain=effectGain(options.volume,cue)
        val id=samples[cue]
        val stream=if(!compatibility && id!=null && id in ready) runCatching {
            pool?.play(id,gain,gain,1,0,1f)
        }.getOrNull() else null
        if(stream!=null && stream>0) {
            if(test) report(AudioStatus.POOL)
        } else playFile(path,gain,test)
    }

    // Decode the same short WAV asynchronously if SoundPool rejects it or returns stream ID zero.
    private fun playFile(path:String,gain:Float,test:Boolean) {
        stopPlayer()
        if(test) testResult=AudioStatus.LOADING
        fun finish(source:MediaPlayer?, error:Boolean) {
            if(source!==player) return
            stopPlayer()
            if(test && error) report(AudioStatus.FAIL)
        }
        try {
            val next=MediaPlayer()
            player=next
            next.setAudioAttributes(attributes)
            next.setDataSource(path)
            next.setVolume(gain,gain)
            next.setOnCompletionListener { finish(it,false) }
            next.setOnErrorListener { mp,_,_ -> finish(mp,true); true }
            next.setOnPreparedListener { mp ->
                if(mp!==player) return@setOnPreparedListener
                val policy=status()
                if(!foreground || policy!=AudioStatus.READY) {
                    finish(mp,false)
                    if(test) report(policy)
                } else runCatching { mp.start() }
                    .onSuccess { if(test) report(AudioStatus.PLAYER) }
                    .onFailure { finish(mp,true) }
            }
            next.prepareAsync()
        } catch(_:Exception) { finish(player,true) }
    }
}
