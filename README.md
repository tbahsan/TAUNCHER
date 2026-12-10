# Tauncher

By **Tasneem Bin Ahsan** · [github.com/tbahsan/TAUNCHER](https://github.com/tbahsan/TAUNCHER)
**Promo page:** [tbahsan.github.io/TAUNCHER](https://tbahsan.github.io/TAUNCHER/) — built from `docs/`, served by GitHub Pages

A beautiful, lightweight, fully open-source launcher for **Android 14+**, with its own icon pack.

> **Status:** `v0.3.0` — production-ready core launcher, Monochrome Geometry theming engine,
> Home folders, long-press context menus with live Android App Shortcuts, opt-in
> notification badges & double-tap lock service, 12/24h & locale-aware clock/calendar/prayer
> widgets, drawer auto-focus search, Android `AppWidgetHost`, SAF backup/restore & custom
> fonts, 5 locales (`en`, `bn`, `ar`, `in`, `es`), R8 release CI, F-Droid `fastlane`
> metadata, and 16-motif girih icon pack (68 app mappings). See [PROJECT.md](PROJECT.md)
> for the full plan and decision log.

## Modules

| Module | What it is |
|---|---|
| `app-launcher` | The launcher: home screen, app drawer, settings, theming engine |
| `iconpack` | Standalone icon pack (works in our launcher *and* Nova/Lawnchair-style launchers) |
| `theming-shared` | Design tokens (color, shape, typography) shared by both modules |

## Principles

- **Near-zero permissions.** No internet, no analytics, no ads, no background services.
  Everything planned happens permission-free; the few optional extras are benign or
  opt-in (tiered policy in PROJECT.md §9).
- **Lightweight.** Compose + Material 3, R8 minification, vector-only assets.
- **Monochrome Geometry by default.** System dark/light mode, subtle Islamic-inspired
  eight-point-star/girih linework, and original-color app icons. No wallpaper-tinted chrome.
- **Deeply customizable.** Dark/light override, geometry on/off, icon shapes, grid density,
  labels, and fonts — user controls, persisted locally. See PROJECT.md §11 for the design spec.
- **Open source.** GPL-3.0 (see [LICENSE](LICENSE)). Distributed via GitHub + F-Droid.

## Tech

Kotlin (AGP 9 built-in Kotlin support) · Jetpack Compose · Material 3 ·
DataStore · minSdk 34 (Android 14) · compileSdk 37 · Gradle 9.9.3

## Building

1. Install [Android Studio](https://developer.android.com/studio) (latest stable).
2. Open this folder (**File → Open**) and let it sync — the Gradle wrapper is committed.
3. Run `./gradlew assembleDebug` or `./gradlew assembleRelease` (R8-minified), or press ▶ in Android Studio.

APKs land in `app-launcher/build/outputs/apk/{debug,release}/` and
`iconpack/build/outputs/apk/{debug,release}/`.

Run all JVM golden tests (no device needed):

```sh
./gradlew :theming-shared:testDebugUnitTest :app-launcher:testDebugUnitTest
```

## Support development (optional)

Tauncher is free and open source (GPL-3.0). No ads, no tracking, no data collection. Donations are optional and never unlock features.

- **USDT (TRC20):** TSfCz3WpHhA9EXYTkt3BhrnwGaKGcGSjcs

## Using a build

1. Install the launcher APK (`adb install app-launcher-debug.apk`, or sideload).
2. Press Home → choose **Tauncher** → *Always* (or once, to test).
3. **Long-press empty home space** to open settings; **swipe up** for the app drawer; **swipe down** for the control center.
4. The icon pack installs like any APK; select it in Tauncher Settings → **Icon pack**, or from a Nova/Lawnchair-style launcher's icon picker.

## Credits

**Tauncher** is designed, built, and maintained by
**[Tasneem Bin Ahsan](https://github.com/tbahsan)** — solo, full-time, in the open.

- **Code:** GPL-3.0 (see [LICENSE](LICENSE)).
- **Girih linework & icon-pack artwork:** CC-BY-4.0 — remix it, with attribution.
- **Calendar engines:** hand-rolled tabular implementations. The honesty notes
  in [PROJECT.md](PROJECT.md) §11 record exactly where they diverge from
  Umm al-Qura and precise ephemeris.

## Roadmap

Full plan, decisions log, and weekly roadmap: **[PROJECT.md](PROJECT.md)**.
