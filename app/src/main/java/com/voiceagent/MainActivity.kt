package com.voiceagent

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val perms = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.ANSWER_PHONE_CALLS)
        add(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(perms, 1)

        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48) }
        fun button(text: String, onClick: () -> Unit) =
            layout.addView(Button(this).apply { this.text = text; setOnClickListener { onClick() } })

        layout.addView(TextView(this).apply {
            textSize = 17f
            text = """
                Say "${Commands.WAKE}", then:
                • answer / pick up (add "on speaker" for speakerphone)
                • reject / hang up
                • speaker / speaker off
                • open <app name>

                Do steps 1–3 once, then tap Start.
            """.trimIndent()
        })
        button("1. Allow mic & phone permissions") { requestPermissions(perms, 1) }
        button("2. Allow opening apps (Display over other apps)") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        button("3. Keep running in background (battery)") {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        button("Start agent") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Microphone permission is needed", Toast.LENGTH_LONG).show()
            } else {
                startForegroundService(Intent(this, VoiceService::class.java))
                Toast.makeText(this, "Agent started — see notification", Toast.LENGTH_SHORT).show()
            }
        }
        button("Stop agent") { stopService(Intent(this, VoiceService::class.java)) }
        setContentView(layout)
    }
}
