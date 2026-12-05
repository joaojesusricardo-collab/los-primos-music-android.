# Los Primos Music

A Material 3 music client for Android — fork of [InnerTune](https://github.com/z-huang/InnerTune) under GPL-3.0.

> **Working codename only.** The product name, icon and brand identity are not final yet.
> Everything that touches branding — `app_name`, launcher icon, splash logo, default
> seed color — is isolated so that renaming later is a one-commit change.

## Status

| Item | State |
|---|---|
| Namespace / applicationId | `com.losprimos.music` |
| Min SDK | 27 (Android 8.1 Oreo MR1) |
| Target SDK | 35 (Android 15) |
| Compile SDK | 35 |
| Java | 17 |
| Default flavor for CI | `foss` (no Firebase, no ML Kit) |
| License | GPL-3.0 (inherited from upstream) |

## Features

Inherited from InnerTune:

- Play songs from YouTube / YouTube Music without ads
- Background playback & lock-screen controls
- Search songs, videos, albums, playlists
- Google / YT Music login
- Download for offline playback
- Synchronized lyrics (LrcLib + KuGou)
- Lyrics translator
- Skip silence, audio normalization, tempo/pitch
- Material You dynamic theme (Android 12+) with a brand fallback below
- Android Auto support
- Discord Rich Presence

## Building

Requirements: JDK 17.

```bash
./gradlew --no-daemon --stacktrace assembleFossDebug
```

Output: `app/build/outputs/apk/foss/debug/*.apk`

CI: `.github/workflows/build-foss-apk.yml`.

## Branding checklist (pending final identity)

Everything below lives in a predictable place so that picking the final name,
color and logo is a focused change rather than a hunt:

| Asset | Path |
|---|---|
| App name (visible) | `app/src/main/res/values/app_name.xml` + locale copies |
| Debug suffix name | `app/src/debug/res/values/app_name.xml` |
| Application ID | `app/build.gradle.kts` → `applicationId` |
| Kotlin namespace | `com.losprimos.music` (all of `app/src/*/java/com/losprimos/music`) |
| Default seed color | `app/src/main/java/com/losprimos/music/ui/theme/Theme.kt` → `DefaultThemeColor` |
| Launcher background | `app/src/main/res/values/ic_launcher_background.xml` |
| Launcher foreground | `app/src/main/res/drawable/launcher_foreground.xml` |
| Launcher monochrome | `app/src/main/res/drawable/launcher_monochrome.xml` |
| Splash background | `colors.xml` → `splash_background` (light & night) |
| Splash icon | `app/src/main/res/drawable/ic_splash_logo.xml` |
| Window background | `colors.xml` → `window_background` (light & night) |
| Splash theme | `values/styles.xml` → `Theme.LosPrimos.Starting` |
| Updater URL | `app/src/main/java/com/losprimos/music/utils/Updater.kt` |
| About screen attribution | `AboutScreen.kt` |

## Credits

This project is a derivative of **InnerTune** by [Zion Huang](https://github.com/z-huang),
distributed under GPL-3.0. The original copyright notices, `LICENSE` file and the
in-app upstream link in the About screen are preserved as required by the license.

If you redistribute binaries, you must also distribute the corresponding source code.
