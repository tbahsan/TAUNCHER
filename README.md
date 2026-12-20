# Tauncher

By **Tasneem Bin Ahsan** · [github.com/tbahsan/TAUNCHER](https://github.com/tbahsan/TAUNCHER)
**Promo page:** [tbahsan.github.io/TAUNCHER](https://tbahsan.github.io/TAUNCHER/) — built from `docs/`, served by GitHub Pages

A beautiful, lightweight, fully open-source launcher for **Android 9+ (API 28+)**, with its own icon pack (**Android 14+**).

> **Status:** `v0.8.0` (versionCode 16) — release metadata and documentation correction
> release. There are **no runtime feature changes** from v0.7.1: the launcher keeps the
> ranked drawer search, gesture engine, web shortcuts, smart organization, widget drag &
> resize, control-center contrast, live Customize Studio, offline Gregorian/Hijri/Bangla
> calendars with prayer widgets, 5 locales (`en`, `bn`, `ar`, `in`, `es`), SAF backup/restore
> and opt-in Material You accent.

## What changed in v0.8.0

- `versionName` bumped from `0.7.1` to `0.8.0` and `versionCode` from `15` to `16` in
  both `app-launcher` and `iconpack` (continuing from the published `main` release).
- README, CHANGELOG, version notes and the competitive roadmap corrected to match the
  actual source. Features that are not implemented yet are now marked **Planned**.
- No code paths, resources or permissions changed.

## Feature status

### Tier 1 — Universal core

| Feature | Status | Notes |
|---|---|---|
| Instant Search | ✅ Shipped | Ranked drawer search, recent searches, web shortcuts |
| Customizable Gestures | ✅ Shipped | Swipe-down, double-tap and per-icon swipe actions |
| Icon Pack & Icon System | ✅ Shipped | Girih icon pack, 5 shapes / 3 sizes, third-party packs |
| Widget System | ✅ Shipped | Widget stacks, drag & resize, on-home controls |
| Smart Organization | ✅ Shipped | Priority positioning and auto-sorting |
| Drawer Organization | ⚠️ Partial | Hidden apps + PIN, A–Z/Recent sort, A–Z rail; drawer folders and Most-used sort planned |

### Tier 2 — Differentiation

| Feature | Status | Notes |
|---|---|---|
| Material You Integration | ✅ Shipped | Opt-in accent palette |
| CC Contrast Control | ✅ Shipped | Control-center contrast mode |
| Widget Drag & Resize | ✅ Shipped | Resize widgets on home |
| Settings UI Expansion | ✅ Shipped | Grouped settings categories |
| Customize Studio Live Preview | ✅ Shipped | Real-time theme preview |
| Status Strip | ✅ Shipped | Clock, SIM and network-speed strip (full At-a-Glance composition planned) |
| Suggestions System | 🔄 Planned | Local-only usage-based suggestions — not implemented |
| Foldable / Tablet Support | 🔄 Planned | Hinge-aware / width-class layouts — not implemented |

### Tier 3 — Moat & distribution

| Feature | Status | Notes |
|---|---|---|
| Prayer / Hijri Calendar | ✅ Core shipped | Prayer times, Hijri & Bangla calendars, qibla widget; Ramadan mode and event markers planned |
| Multi-language Support | ✅ Partial | 5 locales: `en`, `bn`, `ar`, `in`, `es` |
| Privacy-first | ✅ Shipped | Near-zero permissions; `INTERNET` is only used by optional weather widgets |
| F-Droid Publishing | ✅ Available | Per project README: distributed via GitHub + F-Droid |
| Google Play Distribution | 🔄 Planned | fastlane assets prepared; store listing not published |
| Calculator Engine (inline search) | 🔄 Planned | Not implemented |
| Unit Converter (inline search) | 🔄 Planned | Not implemented |
| Settings Search | 🔄 Planned | Not implemented |

See [TAUNCHER_COMPETITIVE_ROADMAP.md](TAUNCHER_COMPETITIVE_ROADMAP.md) for the full
breakdown and remaining work.

## Modules

| Module | What it is |
|---|---|
| `app-launcher` | The launcher: home screen, app drawer, settings, theming engine |
| `iconpack` | Standalone icon pack (works in our launcher *and* Nova/Lawnchair-style launchers) |
| `theming-shared` | Design tokens (color, shape, typography) shared by both modules |

## Principles

- **Near-zero permissions.** No analytics, no ads, no background services.
  Everything planned happens permission-free; the few optional extras are benign or
  opt-in (tiered policy in PROJECT.md §9). `INTERNET` is declared — the weather widgets
  are the only code that ever opens a socket; fetch runs only while a forecast widget
  is placed (PROJECT.md §2 row 22 honesty clause).
- **Lightweight.** Compose + Material 3, R8 minification, vector-only assets.
- **Monochrome Geometry by default.** System dark/light mode, subtle Islamic-inspired
  eight-point-star/girih linework, and original-color app icons. No wallpaper-tinted chrome
  by default — the Material You accent is strictly opt-in.
- **Deeply customizable.** Dark/light override, geometry on/off, icon shapes, grid density,
  labels, fonts, theme presets, gestures, and icon swipe actions — user controls, persisted
  locally. See PROJECT.md §11 for the design spec.
- **Open source.** GPL-3.0 (see [LICENSE](LICENSE)). Distributed via GitHub + F-Droid.

## Tech

Kotlin (AGP 9 built-in Kotlin support) · Jetpack Compose · Material 3 ·
DataStore · minSdk 28 (Android 9; icon pack: 34) · compileSdk 37 · Gradle 9.9.3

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

Tauncher is free and open source (GPL-3.0). No ads, no tracking, no data collection.
Donations are optional and never unlock features.

- **USDT (TRC20):** TSfCz3WpHhA9EXYTkt3BhrnwGaKGcGSjcs

## Using a build

1. Install the launcher APK (`adb install app-launcher-debug.apk`, or sideload).
2. Press Home → choose **Tauncher** → *Always* (or once, to test).
3. **Long-press empty home space** to open settings; **swipe up** for the app drawer;
   **swipe down** for the control center.
4. The icon pack installs like any APK; select it in Tauncher Settings → **Icon pack**,
   or from a Nova/Lawnchair-style launcher's icon picker.

## Customize Studio

A built-in theme and icon customizer with real-time live preview: theme mode, Girih
geometry, icon shapes/sizes, grid density, labels, fonts, motion, widget backgrounds
and color accents (monochrome by default, Material You accent opt-in).

## Credits

**Tauncher** is designed, built, and maintained by
**[Tasneem Bin Ahsan](https://github.com/tbahsan)** — solo, full-time, in the open.

- **Code:** GPL-3.0 (see [LICENSE](LICENSE)).
- **Girih linework & icon-pack artwork:** CC-BY-4.0 — remix it, with attribution.
- **Calendar engines:** hand-rolled tabular implementations. The honesty notes
  in [PROJECT.md](PROJECT.md) §11 record exactly where they diverge from
  Umm al-Qura and precise ephemeris.

## Roadmap & documentation

- Full plan, decisions log, and weekly roadmap: **[PROJECT.md](PROJECT.md)**
- Competitive feature plan (what's shipped, what's next): **[TAUNCHER_COMPETITIVE_ROADMAP.md](TAUNCHER_COMPETITIVE_ROADMAP.md)**
- Release notes: **[CHANGELOG.md](CHANGELOG.md)**
- Detailed version history: [version_implimention.md](https://github.com/tbahsan/TAUNCHER/blob/master/version_implimention.md)
- GitHub Pages documentation: [tbahsan.github.io/TAUNCHER](https://tbahsan.github.io/TAUNCHER/)
