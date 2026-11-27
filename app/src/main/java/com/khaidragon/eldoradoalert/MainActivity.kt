package com.khaidragon.eldoradoalert

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.widget.*
import androidx.core.content.ContextCompat

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        fun label(t: String) { root.addView(TextView(this@MainActivity).apply { text = t; setPadding(0, pad / 2, 0, 0) }) }
        fun field(hint: String, key: String, pwd: Boolean = false, def: String = ""): EditText {
            val e = EditText(this@MainActivity)
            e.hint = hint
            e.setText(Prefs.get(this@MainActivity, key, def))
            e.setSingleLine()
            if (pwd) e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            root.addView(e)
            return e
        }
        fun button(text: String, action: () -> Unit) {
            root.addView(Button(this@MainActivity).apply { this.text = text; setOnClickListener { action() } })
        }

        label("Gmail (yang terima emel Eldorado)")
        val user = field("emel@gmail.com", "user")
        label("Gmail App Password (16 huruf, bukan password biasa)")
        val pass = field("xxxx xxxx xxxx xxxx", "pass", pwd = true)
        label("Tapis pengirim (teks dalam alamat pengirim Eldorado)")
        val from = field("eldorado", "from", def = "eldorado")
        label("Kata kunci subjek (pisah koma, kosong = semua emel Eldorado)")
        val kw = field("order,pesanan,sold,new", "kw", def = "order,pesanan,sold,new")

        button("SIMPAN & MULA PANTAU") {
            val old = Prefs.get(this, "user")
            val newUser = user.text.toString().trim()
            Prefs.put(this, "user", newUser)
            Prefs.put(this, "pass", pass.text.toString().replace(" ", ""))
            Prefs.put(this, "from", from.text.toString().trim())
            Prefs.put(this, "kw", kw.text.toString().trim())
            if (old != newUser) Prefs.putLong(this, "lastUid", 0)
            Prefs.putBool(this, "enabled", true)
            askNotificationPermission()
            ContextCompat.startForegroundService(this, Intent(this, WatcherService::class.java))
            Toast.makeText(this, "Pemantauan dimulakan", Toast.LENGTH_SHORT).show()
        }
        button("BERHENTI") {
            Prefs.putBool(this, "enabled", false)
            stopService(Intent(this, WatcherService::class.java))
            Toast.makeText(this, "Dihentikan", Toast.LENGTH_SHORT).show()
        }
        button("UJI ALARM") {
            AlarmPlayer.start(this)
            startActivity(
                Intent(this, AlarmActivity::class.java)
                    .putExtra("title", "Ujian alarm").putExtra("body", "Kalau awak dengar bunyi, semuanya OK.")
            )
        }
        button("BERI KEBENARAN (bateri & skrin penuh)") { askSystemPermissions() }

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun askSystemPermissions() {
        askNotificationPermission()
        val pm = getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val nm = getSystemService(NotificationManager::class.java)
            if (!nm.canUseFullScreenIntent()) {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
            }
        }
    }
}
