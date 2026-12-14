package io.github.hotline404x.openaurum

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlin.math.*

internal const val sampleRate=24000

// Three sustained, gently gated notes. No WAV decoder, microphone or external file.
internal fun referencePcm():ShortArray {
    val notes=intArrayOf(440,660,880)
    val slot=sampleRate*4/10
    val length=slot-sampleRate*60/1000
    return ShortArray(slot*notes.size) { i ->
        val n=i%slot
        if(n>=length) 0 else {
            val ramp=min(1.0,min(n,length-1-n)/480.0)
            val phase=2*PI*notes[i/slot]*n/sampleRate
            (ramp*15000*sin(phase)).roundToInt().toShort()
        }
    }
}

internal data class OutputCheck(val played:Int,val total:Int,val route:Int) {
    fun describe(pt:Boolean):String {
        val destination=when(route) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE ->
                if(pt) "Alto-falante" else "Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> if(pt) "Auricular" else "Earpiece"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_HEARING_AID -> "Bluetooth"
            AudioDeviceInfo.TYPE_USB_ACCESSORY,AudioDeviceInfo.TYPE_USB_DEVICE,AudioDeviceInfo.TYPE_USB_HEADSET -> "USB"
            AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADPHONES ->
                if(pt) "Fone com fio" else "Wired headphones"
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI"
            else -> if(pt) "Saída não identificada" else "Unknown output"
        }
        val progress=if(played==0) {
            if(pt) "Reprodução parada" else "Playback stalled"
        } else if(pt) "Android reproduziu ${played*100/total}%" else "Android played ${played*100/total}%"
        return "$destination · $progress"
    }
}

// A short static track avoids streaming callbacks and does not request a different system route.
internal suspend fun playPcm(attributes:AudioAttributes, data:ShortArray, gain:Float,
                             permitted:()->Boolean):OutputCheck {
    val track=AudioTrack.Builder().setAudioAttributes(attributes)
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setSampleRate(sampleRate).build())
        .setBufferSizeInBytes(data.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
    try {
        check(track.write(data,0,data.size,AudioTrack.WRITE_BLOCKING)==data.size)
        check(track.setVolume(gain)==AudioTrack.SUCCESS)
        currentCoroutineContext().ensureActive()
        check(permitted())
        track.play()
        val deadline=SystemClock.elapsedRealtime()+data.size*1000L/sampleRate+900
        var route=0
        var frames=0
        while(SystemClock.elapsedRealtime()<deadline && frames<data.size) {
            delay(30)
            if(route==0) route=track.routedDevice?.type ?: 0
            frames=max(frames,track.playbackHeadPosition.coerceIn(0,data.size))
            if(track.playState==AudioTrack.PLAYSTATE_STOPPED) break
        }
        delay(80)
        return OutputCheck(frames,data.size,route)
    } finally {
        track.release()
    }
}
