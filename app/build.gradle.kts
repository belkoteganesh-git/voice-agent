import java.util.UUID

plugins {
    id("com.android.application") // AGP 9 compiles Kotlin itself
}

android {
    namespace = "com.voiceagent"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.voiceagent"
        minSdk = 28 // TelecomManager.endCall() needs Android 9
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.alphacephei:vosk-android:0.3.47@aar")
    implementation("net.java.dev.jna:jna:5.13.0@aar")
    testImplementation("junit:junit:4.13.2")
}

// Downloads the offline English speech model (~40 MB) into the app once, on first build.
val modelDir = file("src/main/assets/model-en-us")
val fetchModel = tasks.register("fetchModel") {
    onlyIf { !modelDir.exists() }
    doLast {
        val zip = layout.buildDirectory.file("model.zip").get().asFile
        zip.parentFile.mkdirs()
        uri("https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip").toURL()
            .openStream().use { input -> zip.outputStream().use { input.copyTo(it) } }
        copy {
            from(zipTree(zip))
            into(modelDir)
            eachFile { path = path.substringAfter('/') } // drop the zip's top folder
            includeEmptyDirs = false
        }
        // Vosk's StorageService re-unpacks the model on the phone only when this id changes.
        File(modelDir, "uuid").writeText(UUID.randomUUID().toString())
    }
}
tasks.named("preBuild") { dependsOn(fetchModel) }
