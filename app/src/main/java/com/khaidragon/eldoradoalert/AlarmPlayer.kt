package com.khaidragon.eldoradoalert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object AlarmPlayer {
    private var mp: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ctx: Context? = null
    private val autoStop = Runnable { stop() }

    private fun vib(c: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31)
            c.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else
            c.getSystemService(Vibrator::class.java)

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
            val pattern = LongArray(241) { i -> if (i == 0) 0L else if (i % 2 == 1) 600L else 400L }
            vib(c)?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (_: Exception) {}
        handler.removeCallbacks(autoStop)
        handler.postDelayed(autoStop, 120_000)
    }

    @Synchronized
    fun stop() {
        handler.removeCallbacks(autoStop)
        try { mp?.stop() } catch (_: Exception) {}
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        try { ctx?.let { vib(it)?.cancel() } } catch (_: Exception) {}
    }
}
