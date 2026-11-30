# Voice Agent (offline, Android)

Say **"sam"**, then: `answer` · `answer on speaker` · `reject` / `hang up` · `speaker` / `speaker off` · `open <app>`.
Speech recognition runs fully on the phone (Vosk). The internet is only used once, on the PC, to download the build tools and speech model.

## Build and install
1. Install Android Studio: https://developer.android.com/studio
2. Android Studio → **Open** → pick this `VoiceAgent` folder. Wait for "Gradle sync" to finish.
3. On the phone: Settings → About phone → tap **Build number** 7 times, then Developer options → turn on **USB debugging**.
4. Plug the phone in by USB, choose it in the device list at the top, and press the green **Run ▶** button.
   (Or Build → Build APK(s) and copy `app/build/outputs/apk/debug/app-debug.apk` to the phone.)

## First run on the phone
Open **Voice Agent** and tap buttons 1, 2, 3 (permissions, "display over other apps", battery), then **Start agent**.
A notification shows what it heard and did.

## Change the wake word
Edit `WAKE` in `app/src/main/java/com/voiceagent/Commands.kt`. Pick a common English word (the small offline model only knows common words).
