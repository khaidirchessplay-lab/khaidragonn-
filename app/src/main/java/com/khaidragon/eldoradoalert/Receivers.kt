package com.khaidragon.eldoradoalert

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        AlarmPlayer.stop()
        c.getSystemService(NotificationManager::class.java).cancel(2)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            if (Prefs.getBool(c, "enabled")) {
                ContextCompat.startForegroundService(c, Intent(c, WatcherService::class.java))
            }
        } catch (_: Exception) {
            // Sesetengah versi Android menghalang mula auto selepas reboot; buka app sekali.
        }
    }
}
