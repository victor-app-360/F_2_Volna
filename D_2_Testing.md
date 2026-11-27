# Testing and Limitations

[Русская версия](D_2_Testing.ru.md) | [Project overview](README.md)

## Recorded Results

**2026-11-27, Volna 1.0.0 (version code 1):**

| Check | Result |
| --- | --- |
| JVM tests (`DomainTest.kt`) | 18 passed. Covers listening and Top 100 rules, queue bounds, MVC dependencies and translation keys. |
| Android tests (`AppTest.kt`) | 11 passed on an Android 16 emulator. Covers navigation, settings, local WAV playback, queue and seek controls, landscape, background playback, player error recovery and folder grant selection rules. |
| Android Lint (`lintDebug`) | 0 errors, 26 warnings. Warnings include dependencies, backup configuration, resources, icons and KTX suggestions. |
| Release APK | Built successfully and its signature was verified. The latest rebuild also passed all 18 JVM tests. |

The Android tests ran against the debug build, not the release APK. Full acceptance on a physical phone and live playback of all stations are not recorded for this build.

## Reproduce

From the Android project directory, use a test emulator or spare device for the last command: the tests modify app settings and the playback queue.

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:lintDebug :app:assembleRelease
.\gradlew.bat :app:connectedDebugAndroidTest
```

Reports are written to `app/build/reports`.

## Physical-Device Checklist

- Install the exact release APK. Record device model, Android version, app version and APK SHA-256.
- Add and cancel folder selection; open nested tracks and refresh after files change. Remove a folder and check that files remain and queued tracks keep playing. Clear the queue and verify that unused folder access is released.
- Check local MP3/WAV, pause, seek, previous/next, queue selection, stop, repeat and shuffle.
- Check Top 100, theme and language persistence, and queue restoration without autoplay.
- Check compact screens, landscape, long titles and large text.
- Check the notification and lock-screen media controls, interruption by a call, headphone disconnect, Bluetooth and playback in the background.
- Check offline local playback, revoked folder access and unavailable files. Test each station on the target network and record failures separately.

## Release APK

- File: [Volna-1.0.0-android.apk](F_5_Implementation/volna/releases/Volna-1.0.0-android.apk), 6,305,655 bytes.
- Package: `dev.viktoryarmarkin.volna.kotlin`; Android API 24 minimum, target API 36.
- ABIs in one APK: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
- SHA-256: `aca86c9057c7ab8e41712a4db49e02f1a37609e92bf0a8e1a3fc682b00849d4c`.
- Signing: development key. Configure production signing and review broadcaster/logo distribution terms before store distribution. This build is not a store-readiness assessment.

## Known Limits

Radio depends on external HTTPS streams and may be unavailable on some networks. Automated tests check the catalog UI, not station availability. Local tracks use a shared cover. Supported audio formats depend on the media source and device. There are no downloads, favorites, manually edited playlists, custom stations, equalizer or cloud sync.

For a bug report, include steps, expected and actual results, device and Android version, app version, and network context for radio. Do not include private files or credentials.


