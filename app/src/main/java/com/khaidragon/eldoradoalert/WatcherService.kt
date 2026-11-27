package com.khaidragon.eldoradoalert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.sun.mail.imap.IMAPFolder
import java.util.Properties
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Part
import javax.mail.Session
import javax.mail.UIDFolder
import javax.mail.internet.MimeMultipart

/** Pantau Gmail (IMAP) di latar belakang dan bunyikan alarm bila order Eldorado masuk. */
class WatcherService : Service() {
    @Volatile private var running = false
    private var worker: Thread? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        createChannels()
        ServiceCompat.startForeground(
            this, 1, statusNotif("Memulakan..."),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        )
        if (!running) {
            running = true
            worker = Thread { loop() }.also { it.start() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        worker?.interrupt()
        super.onDestroy()
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("status", "Status", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("alert", "Order baru", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false)
        })
    }

    private fun statusNotif(text: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, "status")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Eldorado Alert")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    private fun status(text: String) {
        getSystemService(NotificationManager::class.java).notify(1, statusNotif(text))
    }

    private fun loop() {
        while (running) {
            try {
                watch()
            } catch (e: InterruptedException) {
                return
            } catch (e: Throwable) {
                status("Ralat: ${e.javaClass.simpleName} ${e.message?.take(80)}")
                try { Thread.sleep(15_000) } catch (_: InterruptedException) { return }
            }
        }
    }

    private fun watch() {
        val user = Prefs.get(this, "user")
        val pass = Prefs.get(this, "pass")
        if (user.isEmpty() || pass.isEmpty()) { status("Tetapan belum lengkap"); Thread.sleep(30_000); return }

        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", "imap.gmail.com")
            put("mail.imaps.port", "993")
            put("mail.imaps.ssl.enable", "true")
            put("mail.imaps.connectiontimeout", "15000")
            put("mail.imaps.timeout", "30000")
        }
        val store = Session.getInstance(props).getStore("imaps")
        status("Menyambung ke Gmail...")
        store.connect("imap.gmail.com", user, pass)
        val folder = store.getFolder("INBOX") as IMAPFolder
        folder.open(Folder.READ_ONLY) // READ_ONLY: emel kekal "belum dibaca"
        try {
            var lastUid = Prefs.getLong(this, "lastUid")
            if (lastUid <= 0) {
                lastUid = folder.uidNext - 1
                Prefs.putLong(this, "lastUid", lastUid)
            }
            status("Memantau emel Eldorado...")
            while (running) {
                folder.doCommand(IMAPFolder.ProtocolCommand { p -> p.simpleCommand("NOOP", null); null })
                val msgs = folder.getMessagesByUID(lastUid + 1, UIDFolder.LASTUID)
                for (m in msgs) {
                    if (m == null) continue
                    val uid = folder.getUID(m)
                    if (uid <= lastUid) continue
                    lastUid = uid
                    Prefs.putLong(this, "lastUid", uid)
                    handle(m)
                }
                Thread.sleep(20_000)
            }
        } finally {
            try { folder.close(false) } catch (_: Exception) {}
            try { store.close() } catch (_: Exception) {}
        }
    }

    private fun handle(m: Message) {
        val from = (m.from?.joinToString { it.toString() } ?: "").lowercase()
        val subject = m.subject ?: ""
        val fromFilter = Prefs.get(this, "from", "eldorado").lowercase().trim()
        val keywords = Prefs.get(this, "kw", "order,pesanan,sold,new")
            .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (fromFilter.isNotEmpty() && !from.contains(fromFilter)) return
        if (keywords.isNotEmpty() && keywords.none { subject.lowercase().contains(it) }) return
        val snippet = try { textOf(m).take(300) } catch (_: Exception) { "" }
        raiseAlert(subject, snippet)
    }

    private fun textOf(p: Part): String = when {
        p.isMimeType("text/plain") -> p.content as String
        p.isMimeType("text/html") ->
            (p.content as String).replace(Regex("(?s)<(style|script).*?</\\1>"), " ")
                .replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
        p.isMimeType("multipart/*") -> {
            val mp = p.content as MimeMultipart
            (0 until mp.count).joinToString(" ") { textOf(mp.getBodyPart(it)) }
        }
        else -> ""
    }

    private fun raiseAlert(subject: String, snippet: String) {
        AlarmPlayer.start(this)
        val full = PendingIntent.getActivity(
            this, 2,
            Intent(this, AlarmActivity::class.java)
                .putExtra("title", subject).putExtra("body", snippet)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getBroadcast(
            this, 3, Intent(this, StopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, "alert")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 ORDER ELDORADO BARU")
            .setContentText(subject)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$subject\n$snippet"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(0, "TERIMA", stop)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(2, n)
    }
}
