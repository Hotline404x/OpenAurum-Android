package io.github.hotline404x.openaurum

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.MediaPlayer
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
    private val startup=StartupCue()
    private val pcm=mutableMapOf<Cue,ShortArray>()
    private var trackJob:Job?=null
    var checking by mutableStateOf(false)
        private set
    var output by mutableStateOf<OutputCheck?>(null)
        private set
    var policy by mutableStateOf(AudioStatus.LOADING)
        private set
    var mediaLevel by mutableIntStateOf(0)
        private set
    var mediaMaximum by mutableIntStateOf(0)
        private set
    private var foreground=false
    private var quietClick:Job?=null
    var options by mutableStateOf(prefs.audioOptions())
        private set
    // Hardware-specific choices stay on this phone, including opt-in for quiet ringer modes.
    var allowQuiet by mutableStateOf(prefs.getBoolean("allowQuietMedia",false))
        private set
    var compatibility by mutableStateOf(prefs.getBoolean("audioCompat",false))
        private set
    val companionBuild=app.packageName.endsWith(".soundcheck")
    var direct by mutableStateOf(prefs.getBoolean("directPCM",companionBuild && !compatibility))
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
    private fun stopTrack() {
        trackJob?.cancel()
        trackJob=null
        checking=false
        output=null
    }
    private fun unload() {
        stopTrack()
        pcm.clear()
        loading?.cancel()
        quietClick?.cancel()
        stopPlayer()
        pool?.release()
        pool=null
        samples.clear()
        paths.clear()
        ready.clear()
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
                    val (path,signal)=withContext(Dispatchers.IO) {
                        val file=File(app.cacheDir,"oa-sound2-${style.name}-${cue.name}.wav")
                        val wave=soundWave(cue,style)
                        if(!file.isFile || file.length()!=wave.size.toLong()) {
                            val temp=File.createTempFile("snd",".wav",app.cacheDir)
                            try {
                                temp.writeBytes(wave)
                                check(temp.renameTo(file) || file.isFile)
                            } finally { temp.delete() }
                        }
                        val shorts=ShortArray((wave.size-44)/2)
                        ByteBuffer.wrap(wave,44,wave.size-44).order(ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer().get(shorts)
                        file.path to shorts
                    }
                    ensureActive()
                    pcm[cue]=signal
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
    fun requestStartup() {
        startup.request()
        startIfPending()
    }
    private fun startIfPending() {
        val id=samples[Cue.START]
        val prepared=Cue.START in paths && (direct || compatibility || loaded || id in ready)
        if(startup.take(foreground,prepared)) play(Cue.START)
    }
    fun refreshPolicy() {
        mediaLevel=runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        mediaMaximum=runCatching { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        val current=status()
        if(policy!=current) {
            testResult=null
            if(current!=AudioStatus.READY) {
                pool?.autoPause()
                stopPlayer()
                stopTrack()
            }
        }
        policy=current
    }
    fun enableQuietAndTest() {
        changeQuietPolicy(true)
        testOutput()
    }
    fun chooseDirect(enabled:Boolean) {
        stopTrack()
        stopPlayer()
        pool?.autoPause()
        testResult=null
        direct=enabled
        if(enabled) compatibility=false
        prefs.edit().putBoolean("directPCM",enabled).putBoolean("audioCompat",compatibility).apply()
    }
    fun testOutput() {
        refreshPolicy()
        if(policy!=AudioStatus.READY || !foreground) { report(policy); return }
        quietClick?.cancel()
        stopPlayer()
        pool?.autoPause()
        testResult=null
        launchTrack(null,effectGain(options.volume,Cue.START),true)
    }
    private fun launchTrack(cue:Cue?,gain:Float,test:Boolean) {
        val data=cue?.let { pcm[it] }
        if(cue!=null && data==null) return
        stopTrack()
        checking=test
        trackJob=scope.launch {
            try {
                val result=withContext(Dispatchers.IO) {
                    playPcm(attributes,data ?: referencePcm(),gain) { status()==AudioStatus.READY }
                }
                if(test) {
                    output=result
                    android.util.Log.i("AurumAudio","PCM frames=${result.played} total=${result.total} route=${result.route}")
                }
            } catch(e:CancellationException) { throw e }
              catch(_:Exception) {
                if(test) report(AudioStatus.FAIL)
                else if(cue!=null && status()==AudioStatus.READY && foreground)
                    paths[cue]?.let { playFile(it,gain,false) }
            } finally { if(isActive) checking=false }
        }
    }
    fun changeQuietPolicy(value:Boolean) {
        allowQuiet=value
        prefs.edit().putBoolean("allowQuietMedia",value).apply()
        testResult=null
        refreshPolicy()
    }
    fun changeCompatibility(value:Boolean) {
        if(value) chooseDirect(false)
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
        refreshPolicy()
        if(!value.enabled) unload()
        else if(!old.enabled || old.style!=value.style || failed) load(value.style)
        else if(value.volume==0) { pool?.autoPause(); stopPlayer() }
    }
    private val volumeObserver=object:ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange:Boolean) { if(foreground) refreshPolicy() }
    }
    private val policyReceiver=object:BroadcastReceiver() {
        override fun onReceive(context:Context, intent:Intent) { if(foreground) refreshPolicy() }
    }
    fun resume() {
        if(foreground) return
        foreground=true
        runCatching { app.contentResolver.registerContentObserver(Settings.System.CONTENT_URI,true,volumeObserver) }
        runCatching {
            val filter=IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
            filter.addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            ContextCompat.registerReceiver(app,policyReceiver,filter,ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        refreshPolicy()
        startIfPending()
    }
    fun pause() {
        foreground=false
        runCatching { app.contentResolver.unregisterContentObserver(volumeObserver) }
        runCatching { app.unregisterReceiver(policyReceiver) }
        startup.cancel()
        stopTrack()
        quietClick?.cancel()
        pool?.autoPause()
        stopPlayer()
        testResult=null
    }
    fun close() { if(foreground) pause(); unload(); scope.cancel() }

    fun status():AudioStatus = runCatching {
        val filter=notifications.currentInterruptionFilter
        audioPolicy(options,manager.ringerMode!=AudioManager.RINGER_MODE_NORMAL,allowQuiet,
            filter!=NotificationManager.INTERRUPTION_FILTER_ALL && filter!=NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            manager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }.getOrDefault(AudioStatus.UNKNOWN)

    // Let the action's more specific sound replace the generic click.
    fun click() {
        if(!foreground || !options.enabled || checking) return
        quietClick?.cancel()
        quietClick=scope.launch { delay(35); play(Cue.CLICK) }
    }
    private fun report(result:AudioStatus) {
        testResult=result
        android.util.Log.i("AurumAudio","Preview ${result.name}")
    }
    fun play(cue:Cue, test:Boolean=false) {
        if(cue!=Cue.CLICK || test) quietClick?.cancel()
        if(!foreground || !options.enabled || checking && !test) return
        if(test) {
            stopTrack()
            refreshPolicy()
        }
        val status=status()
        if(!options.allowed(cue,test,status==AudioStatus.READY)) {
            if(test) report(status)
            return
        }
        val now=SystemClock.elapsedRealtime()
        val path=paths[cue]
        if(path==null) {
            if(test) report(if(failed) AudioStatus.FAIL else AudioStatus.LOADING)
            return
        }
        if(!test && !gate.accept(cue,now)) return
        val gain=effectGain(options.volume,cue)
        if(direct) return launchTrack(cue,gain,test)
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
