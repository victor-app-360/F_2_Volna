# Volna

[Русская версия](README.ru.md)

Volna is a native Android music player built with Kotlin, Jetpack Compose and Media3. This documentation covers its first release, version 1.0.0.

## Features

- **Top 100:** ranks up to 100 local tracks by qualified listens. Pauses, buffering, seeks and radio do not count as listening.
- **Playlists:** selected device folders, including nested tracks. You can refresh the library or remove a folder without deleting any files.
- **Player:** play, pause, stop, seek, previous/next, queue selection, shuffle and repeat for local music. A mini player and full player share the same queue. Media3 provides background playback and system media controls.
- **Radio:** 12 built-in stations with bundled logos, with English-language stations listed first. Stream availability depends on the broadcaster and network.
- **Settings:** English by default, Russian as an option, Dark and Light themes, and developer contact details.
- Folder selections, play counts, settings, the queue and its position are saved locally. The queue is restored without autoplay.

## Install or Build

The current [Volna 1.0.0 APK](F_5_Implementation/volna/releases/Volna-1.0.0-android.apk) supports Android 7.0 (API 24) or newer and includes ARM64, ARMv7, x86 and x86_64. It uses a development signing key.

Open [the Android project](F_5_Implementation/volna/README.md) in Android Studio and run it on an emulator or a phone with USB debugging enabled. Use Android SDK 36 and JDK 17 or Android Studio's bundled Gradle JDK. Use the project's Gradle wrapper.

From this directory on Windows:

```powershell
cd F_5_Implementation/volna
.\gradlew.bat :app:assembleRelease
```

Gradle writes the APK to `app/build/outputs/apk/release/app-release.apk` inside the Android project. The copy in `releases` does not update automatically.

## Documentation

- [MVC architecture and file guide](D_1_Architecture.md)
- [Test results and release checklist](D_2_Testing.md)

The latest recorded checks passed **18 JVM tests and 11 Android emulator tests**. Full acceptance on a physical phone and live reception of every station are not confirmed for this build.
