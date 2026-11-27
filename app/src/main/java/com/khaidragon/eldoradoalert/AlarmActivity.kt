package com.khaidragon.eldoradoalert

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AlarmActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "🚨 ORDER ELDORADO BARU"; textSize = 26f; gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = intent.getStringExtra("title") ?: ""; textSize = 18f
            gravity = Gravity.CENTER; setPadding(0, pad, 0, pad / 2)
        })
        root.addView(TextView(this).apply {
            text = intent.getStringExtra("body") ?: ""; textSize = 14f; gravity = Gravity.CENTER
        })
        root.addView(Button(this).apply {
            text = "TERIMA (matikan alarm)"
            setOnClickListener { accept(); finish() }
        })
        root.addView(Button(this).apply {
            text = "Terima & buka Eldorado"
            setOnClickListener {
                accept()
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.eldorado.gg/")))
                finish()
            }
        })
        setContentView(root)
    }

    private fun accept() {
        AlarmPlayer.stop()
        getSystemService(NotificationManager::class.java).cancel(2)
    }
}
