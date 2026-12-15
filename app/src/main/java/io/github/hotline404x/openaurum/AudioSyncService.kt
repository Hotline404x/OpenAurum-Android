package io.github.hotline404x.openaurum

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.input.InputManager
import android.hardware.lights.LightState
import android.hardware.lights.LightsRequest
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicInteger

internal data class SyncTarget(val id: Int, val descriptor: String, val vid: Int, val pid: Int, val name: String)
internal enum class SyncOutput { PREVIEW, STARTING, SENT, UNAVAILABLE }
internal data class SyncStatus(
    val running: Boolean = false,
    val bands: AudioBands = AudioBands(),
    val output: SyncOutput = SyncOutput.PREVIEW,
    val target: SyncTarget? = null,
    val failed: Boolean = false
)

internal object AudioSyncRuntime {
    val status = MutableStateFlow(SyncStatus())
    val settings = MutableStateFlow(MusicSettings())
    val generation = AtomicInteger()
}

internal class AudioSyncService : Service() {
    companion object {
        private const val STOP = "audioSync.stop"
        private const val ID = 850
        private const val CHANNEL = "mobicore.audiosync"
        private const val RATE = 48_000
        private const val WINDOW = 2_048

        fun start(context: Context, consent: Intent?, target: SyncTarget?) {
            val intent = Intent(context, AudioSyncService::class.java)
            if (consent != null) intent.putExtra("projection", consent)
            if (target != null) {
                intent.putExtra("device", target.id)
                intent.putExtra("descriptor", target.descriptor)
                intent.putExtra("vid", target.vid)
                intent.putExtra("pid", target.pid)
                intent.putExtra("name", target.name)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AudioSyncService::class.java))
        }
    }

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var stopping = false
    @Volatile private var recorder: AudioRecord? = null
    private var projection: MediaProjection? = null
    private var worker: Thread? = null
    private var owner = 0

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (worker != null) return START_NOT_STICKY
        owner = AudioSyncRuntime.generation.incrementAndGet()
        val consent = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra("projection", Intent::class.java)
            else intent.getParcelableExtra<Intent>("projection")
        val target = intent.getStringExtra("descriptor")?.let {
            SyncTarget(intent.getIntExtra("device", -1), it, intent.getIntExtra("vid", 0),
                intent.getIntExtra("pid", 0), intent.getStringExtra("name").orEmpty())
        }
        try {
            val note = notification()
            if (Build.VERSION.SDK_INT >= 34) {
                val type = if (consent != null) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    else ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                startForeground(ID, note, type)
            } else if (consent != null && Build.VERSION.SDK_INT >= 29) {
                startForeground(ID, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else startForeground(ID, note)

            val source = if (consent != null) {
                check(Build.VERSION.SDK_INT >= 29)
                getSystemService(MediaProjectionManager::class.java)
                    .getMediaProjection(Activity.RESULT_OK, consent).also {
                        it.registerCallback(object : MediaProjection.Callback() {
                            override fun onStop() { stopSelf() }
                        }, main)
                        projection = it
                    }
            } else null

            publish(SyncStatus(true, output = if (target == null) SyncOutput.PREVIEW else SyncOutput.STARTING, target = target))
            worker = Thread({ capture(source, target) }, "MobiCore-AudioSync").also { it.start() }
        } catch (_: Exception) {
            publish(SyncStatus(failed = true))
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val pt = getSharedPreferences("settings", 0).getString("lang", "").let {
            if (it.isNullOrEmpty()) resources.configuration.locales[0].language == "pt" else it.startsWith("pt")
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "AudioSync", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, ID, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, ID, Intent(this, AudioSyncService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("MobiCore AudioSync")
            .setContentText(if (pt) "Analisando áudio ao vivo" else "Analyzing live audio")
            .setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true)
            .addAction(Notification.Action.Builder(null, if (pt) "Parar" else "Stop", stop).build())
            .build()
    }

    private fun publish(status: SyncStatus) {
        if (AudioSyncRuntime.generation.get() == owner && !stopping) AudioSyncRuntime.status.value = status
    }

    private fun capture(source: MediaProjection?, target: SyncTarget?) {
        val pcm = ShortArray(WINDOW)
        var failed = false
        var output = if (target == null) SyncOutput.PREVIEW else SyncOutput.STARTING
        val lights = if (target != null && Build.VERSION.SDK_INT >= 31) runCatching {
            SyncLights(this, target)
        }.getOrNull() else null
        if (target != null && lights == null) output = SyncOutput.UNAVAILABLE
        try {
            val format = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
            val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            check(min > 0)
            val builder = AudioRecord.Builder().setAudioFormat(format).setBufferSizeInBytes(maxOf(min * 2, WINDOW * 4))
            if (source != null && Build.VERSION.SDK_INT >= 29) {
                builder.setAudioPlaybackCaptureConfig(AudioPlaybackCaptureConfiguration.Builder(source)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA).excludeUid(applicationInfo.uid).build())
            } else builder.setAudioSource(MediaRecorder.AudioSource.MIC)
            val record = builder.build()
            recorder = record
            check(record.state == AudioRecord.STATE_INITIALIZED)
            if (stopping) return
            record.startRecording()
            val spectrum = AudioSpectrum(WINDOW, RATE)
            while (!stopping) {
                var offset = 0
                while (offset < pcm.size && !stopping) {
                    val copied = record.read(pcm, offset, pcm.size - offset, AudioRecord.READ_BLOCKING)
                    check(copied > 0)
                    offset += copied
                }
                if (stopping) break
                val bands = spectrum.measure(pcm)
                if (lights != null && output != SyncOutput.UNAVAILABLE) {
                    output = if (lights.frame(AudioSyncRuntime.settings.value, bands)) SyncOutput.SENT else SyncOutput.UNAVAILABLE
                }
                publish(SyncStatus(true, bands, output, target))
            }
        } catch (_: Exception) {
            failed = !stopping
        } finally {
            lights?.close()
            pcm.fill(0)
            recorder?.let { record ->
                runCatching { record.stop() }
                record.release()
            }
            recorder = null
            main.post {
                if (!stopping) {
                    publish(SyncStatus(failed = failed))
                    stopSelf()
                }
            }
        }
    }

    override fun onDestroy() {
        stopping = true
        runCatching { recorder?.stop() }
        projection?.stop()
        projection = null
        if (AudioSyncRuntime.generation.get() == owner) AudioSyncRuntime.status.value = SyncStatus(
            failed = AudioSyncRuntime.status.value.failed
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}

@androidx.annotation.RequiresApi(31)
private class SyncLights(context: Context, private val target: SyncTarget) {
    private val input = context.getSystemService(InputManager::class.java)
    private val prefs = context.getSharedPreferences("settings", 0)
    private val device = checkNotNull(input.getInputDevice(target.id))
    init { check(matches() && !prefs.getBoolean("demo", false)) }
    private val leds = device.keyboardLeds().filter { it.hasRgbControl() }
    init { check(leds.isNotEmpty()) }
    private val session = device.lightsManager.openSession()
    private var last: List<Int>? = null
    private var closed = false

    private fun matches(): Boolean = input.getInputDevice(target.id)?.let {
        it.descriptor == target.descriptor && it.vendorId == target.vid && it.productId == target.pid
    } == true && !matchesV60(target.vid, target.pid)

    fun frame(settings: MusicSettings, bands: AudioBands): Boolean = try {
        check(matches() && !prefs.getBoolean("demo", false))
        val colors = leds.indices.map { index ->
            musicColor(settings, bands, index.toFloat() / maxOf(1, leds.lastIndex)) or 0xff000000.toInt()
        }
        if (colors != last) {
            val request = LightsRequest.Builder()
            leds.zip(colors).forEach { (light, color) ->
                request.addLight(light, LightState.Builder().setColor(color).build())
            }
            session.requestLights(request.build())
            last = colors
        }
        true
    } catch (_: Exception) {
        close()
        false
    }

    fun close() {
        if (!closed) {
            closed = true
            runCatching { session.close() }
        }
    }
}
