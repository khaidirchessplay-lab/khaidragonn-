package com.khaidragon.eldoradoalert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator

/** Bunyi alarm berulang sampai ditekan TERIMA (auto berhenti selepas 2 minit). */
object AlarmPlayer {
    private var mp: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ctx: Context? = null
    private val autoStop = Runnable { stop() }

    @Synchronized
    fun start(c: Context) {
        if (mp != null) return
        ctx = c.applicationContext
        try {
            val am = c.getSystemService(AudioManager::class.java)
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (_: Exception) {}
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        try {
            mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(c.applicationContext, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) { mp = null }
        try {
            c.getSystemService(Vibrator::class.java)
                .vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
        } catch (_: Exception) {}
        handler.postDelayed(autoStop, 120_000)
    }

    @Synchronized
    fun stop() {
        handler.removeCallbacks(autoStop)
        try { mp?.stop(); mp?.release() } catch (_: Exception) {}
        mp = null
        try { ctx?.getSystemService(Vibrator::class.java)?.cancel() } catch (_: Exception) {}
    }
}
