package com.voiceagent

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

/** Always-on foreground service: listens offline with Vosk and runs voice commands. */
class VoiceService : Service(), RecognitionListener {
    private var model: Model? = null
    private var speech: SpeechService? = null
    private var armedUntil = 0L
    private val handler = Handler(Looper.getMainLooper())
    // shortcut: app list is read once at start, restart the agent after installing new apps
    private lateinit var apps: Map<String, String> // label -> package

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Voice agent", NotificationManager.IMPORTANCE_LOW))
        val loading = note("Loading speech model…")
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, loading, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(1, loading)

        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(launcher, 0)
            .associate { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }

        StorageService.unpack(this, "model-en-us", "model",
            { m ->
                model = m
                speech = SpeechService(Recognizer(m, 16000f), 16000f).also { it.startListening(this) }
                status("Listening. Say \"${Commands.WAKE}\" then a command.")
            },
            { e -> status("Model error: ${e.message}") })
    }

    override fun onDestroy() {
        speech?.stop()
        speech?.shutdown()
        model?.close()
        super.onDestroy()
    }

    override fun onResult(hypothesis: String) {
        val text = JSONObject(hypothesis).optString("text")
        val armed = SystemClock.elapsedRealtime() < armedUntil
        val cmd = Commands.extract(text, armed) ?: return
        if (cmd.isEmpty()) {
            armedUntil = SystemClock.elapsedRealtime() + 5000
            status("Yes? (waiting for command)")
            return
        }
        armedUntil = 0
        run(cmd)
    }

    @SuppressLint("MissingPermission") // granted in MainActivity; SecurityException caught below
    private fun run(cmd: String) {
        val telecom = getSystemService(TelecomManager::class.java)
        try {
            when {
                cmd.startsWith("open ") || cmd.startsWith("launch ") -> openApp(cmd.substringAfter(" "))
                listOf("answer", "pick up", "accept").any { it in cmd } -> {
                    @Suppress("DEPRECATION") telecom.acceptRingingCall()
                    // Call audio switches on only after the call connects.
                    if ("speaker" in cmd) handler.postDelayed({ speaker(true) }, 1500)
                    status("Answered: $cmd")
                }
                listOf("reject", "decline", "hang up", "end call", "cut").any { it in cmd } -> {
                    @Suppress("DEPRECATION") telecom.endCall()
                    status("Ended call")
                }
                "speaker off" in cmd -> speaker(false)
                "speaker" in cmd -> speaker(true)
                else -> status("Didn't understand: $cmd")
            }
        } catch (e: SecurityException) {
            status("Permission missing: open Voice Agent and allow phone access")
        }
    }

    private fun openApp(name: String) {
        if (!Settings.canDrawOverlays(this)) return status("Allow \"Display over other apps\" to open apps")
        val label = Commands.bestApp(name, apps.keys) ?: return status("No app like \"$name\"")
        packageManager.getLaunchIntentForPackage(apps.getValue(label))
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?.let { startActivity(it) }
        status("Opened $label")
    }

    private fun speaker(on: Boolean) {
        @Suppress("DEPRECATION")
        getSystemService(AudioManager::class.java).isSpeakerphoneOn = on
        status("Speaker ${if (on) "on" else "off"}")
    }

    private fun note(text: String): Notification = Notification.Builder(this, CHANNEL)
        .setContentTitle("Voice agent")
        .setContentText(text)
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setOngoing(true)
        .build()

    private fun status(text: String) = getSystemService(NotificationManager::class.java).notify(1, note(text))

    override fun onPartialResult(hypothesis: String) {}
    override fun onFinalResult(hypothesis: String) = onResult(hypothesis)
    override fun onError(e: Exception) = status("Mic error: ${e.message}")
    override fun onTimeout() {}

    companion object { const val CHANNEL = "agent" }
}
