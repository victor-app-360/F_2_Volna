# Volna

[Русская версия](README.ru.md)

Volna is an Android music player built with Kotlin, Jetpack Compose and Media3. This is the Android Studio project directory.

## Features

- Play music from selected folders, including their subfolders. Refresh the library or remove a folder without deleting audio.
- Use the full or mini player to pause, seek, select from the queue, skip, shuffle or repeat local tracks. Media3 handles background playback and system media controls.
- Keep a Top 100 based on actual listening and stream 12 built-in radio stations. English-language stations appear first.
- Choose English or Russian and a Dark or Light theme. Developer contacts are available in Settings.
- Pick up from a restored queue and position without autoplay.

## Run and Build

Use Android SDK 36 and JDK 17 or Android Studio's bundled Gradle JDK. Open this directory in Android Studio. If Gradle cannot find the SDK, set `sdk.dir` in the local `local.properties` file.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

Use Android Studio's Run button to install the debug build on a test device. On macOS/Linux, use `./gradlew` instead of `gradlew.bat`.

Generated release: `app/build/outputs/apk/release/app-release.apk`. The latest local copy is `releases/Volna-1.0.0-android.apk` and is not updated by Gradle. Version: **1.0.0 (build 1)**, package `dev.viktoryarmarkin.volna.kotlin`. This APK includes ARM64, ARMv7, x86 and x86_64 and requires Android 7.0 (API 24) or newer. It uses development signing.

## Architecture

Source: `app/src/main/java/dev/viktoryarmarkin/volna`.

| Block | Responsibility |
| --- | --- |
| Model (`models`) | Owns library and player state, listening rules and the radio catalog. `models/services` handles persistence, folder access and Media3. |
| View (`views`) | Compose screens read the models' `StateFlow` and pass actions to the controller. |
| Controller (`controllers/AppController.kt`) | Forwards user commands. It does not own observable UI state. |

`VolnaApplication` creates the shared objects; `MainActivity` hosts Compose. The playback service owns the audio engine. There is no ViewModel layer. UI text is in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ru/strings.xml`.

## Checks and Limits

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Recorded on 2026-11-27: 18 JVM tests and 11 Android emulator tests passed; lint reported 0 errors and 26 warnings. Full acceptance of the release APK on a physical device was not recorded. The Android tests do not check live radio streams.

The [radio catalog](app/src/main/java/dev/viktoryarmarkin/volna/models/RadioCatalog.kt) defines the stream URLs and bundled logo references. Stream access depends on the network and broadcaster. Review production signing and third-party logo/stream usage before store distribution.

