# Project Plan — Open-Source Android Launcher + Icon Pack

> **Living document.** Every significant decision gets logged here as we make it.
> Last updated: 2026-12-20 (synced through `v0.6.2`).
> **Launcher author:** Tasneem Bin Ahsan — [github.com/tbahsan](https://github.com/tbahsan).
> **Repository:** [github.com/tbahsan/TAUNCHER](https://github.com/tbahsan/TAUNCHER) · **Application ID:** `io.github.tbahsan.tauncher` (F-Droid convention for GitHub-hosted repos — changeable before first release) · **License:** GPL-3.0 (per README).

---

## 1. Vision

An aesthetic, lightweight, open-source launcher for **Android 9+ (API 28+)** — lowered
from API 34 in `v0.6.0` for the launcher and theming modules; the icon pack stays at
API 34+ — with its own icon pack and widget set, so the whole visual experience is
guaranteed, and the pack also works standalone in other theme-aware launchers
(Nova, Lawnchair).

**Non-goals (for now):** iOS-like clones, AI features, cloud sync, paid tier.
Every feature must justify its weight.

---

## 2. Decision log

| # | Decision | Choice | Why |
|---|----------|--------|-----|
| 1 | Scope | Launcher **+ icon pack + widgets** | Complete aesthetic ecosystem; pack doubles as standalone product |
| 2 | Base | From scratch | Full control, clean codebase, and it's a learning project |
| 3 | Language / UI | Kotlin + Jetpack Compose (Material 3) | Theming = state flowing through compositions; fastest iteration for a customizable UI |
| 4 | Min SDK | 34 (Android 14) | Project requirement; lets us drop all legacy compat code |
| 5 | Target SDK | 36 for now | Conservative until stable; bump to 37 deliberately, not accidentally |
| 6 | Persistence | DataStore Preferences | Settings are key-value; no database needed; lightweight |
| 7 | Permissions | **None** (not even INTERNET) | Trust signal, tiny attack surface, F-Droid-friendly, genuinely lighter |
| 8 | Distribution | GitHub + F-Droid | The classic OSS path; no Play Store fee or review |
| 9 | License | GPL-3.0 | Launcher norm (KISS, Lawnchair); keeps forks honest |
| 10 | DI framework | None (yet) | Manual wiring / singletons keep the APK lean; revisit only if pain |
| 11 | Name & packages | **Tauncher** · `com.tauncher.*` | Chosen 2026-12-04; one package-ID decision still open — see §10 |
| 12 | Default visual language | **Monochrome Geometry**: system dark/light, Islamic-inspired geometry, original-color app icons | User direction 2026-12-04; replaces wallpaper tinting as the default — full spec in §11 |
| 13 | Calendars & prayer features | **Gregorian · Hijri · Bangla** picker (all offline); prayer-times features **opt-in, hidden by default** | User decision 2026-12-04 — "available for anyone who wants it"; girih pattern stays default-on as base design (§11) |
| 14 | Icon packs | **Bundled set: Original (default) + Sketch · Girih · Line (opt-in; amended by rows 17–18)**; uncovered apps fall back to Original | User request 2026-12-04 — "sketch style etc."; packs redraw artwork only by explicit choice; chrome stays achromatic (§11 color contract); mock: Icon Packs studio |
| 15 | Wallpaper & girih styles | **Two-layer system**: user-owned wallpaper (bundled minimal + girih art, or any photo via the system Photo Picker — 0 permissions) *under* the girih lattice overlay; **4 pattern styles** (Lattice default · Zellij · Khatam · Mihrab) + weight Off/Subtle/Bold; home↔lock sync toggle | User request 2026-12-04 — "multiple style, so user can pick whatever they like"; wallpaper is never fixed; overlay stays achromatic (§11); mock: Wallpaper studio |
| 16 | Workshop scope | Layout & density lab (grid 4×5/5×6/6×6 · icon size · labels · dock 3–5) · gestures + in-launcher control center · drawer knobs (sort/index/search) · **backup & restore as one JSON file** (no cloud) | User directive 2026-12-04 — "add this" ×5; backup mirrors the #1 retention driver in launcher surveys (§9 boundaries respected); mock: parts seven–nine + trust layer |
| 17 | Sketch · Color pack | **Fifth bundled pack**: sketch linework tinted per element with each app’s original icon colors — WhatsApp #25D366 · YouTube #FF0000 · Spotify #1DB954 · Chrome tricolor ring + blue hub; still opt-in, Original stays the fallback | User request 2026-12-04 — "colorize one of the sketch…based on the original app icon color"; §11 color contract amended: opt-in packs may carry app-derived hue, launcher chrome stays achromatic |
| 18 | Girih · Color pack | **Sixth bundled pack**: girih geometry with the octagon frame left achromatic (ink) and the inner symbol tinted per app with original icon colors — the frame is ours, the hue is the app's | User request 2026-12-04 — "one of the girih icon pack also should have color based on the original color"; completes the ±Color pattern across line packs (§2 row 17 precedent) |
| 19 | Cloud backup via SAF delegation | Backup saves/opens through the system picker (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`): Google Drive, Proton Drive, OneDrive, Dropbox, Nextcloud, local — **manual only**, no cloud SDK, no account, still no INTERNET permission | User request 2026-12-04 — "backup to any cloud like google drive/proton drive"; unattended SAF writes are unreliable and direct Drive-API OAuth needs paid scope verification (§9); Proton caveats: app-lock must be off, single-file picker only |
| 20 | Motion system | Global speed multiplier (0.5–2×) over **five duration tokens** — drawer 320 · page-snap 300 · folder 240 · control center 340 · icon-tap 260 ms — with **per-surface effects** (drawer slide/fade/none · pages smooth/spring · folder scale/fade · CC slide/fade · tap bounce/ripple); reduce-motion forces 0 ms; app open/close + recents stay system-animated | User requests 2026-12-04 — "what about animation?" then "add more animation"; §11 motion rules; mock: part ten |
| 21 | Widget skins + program v2 | **Widget skin: Crisp (default) · Sketch match (opt-in)** — the five drawn widgets (analog · battery · moon · sun arc · Qibla) adopt the Sketch pack's ink; data widgets stay crisp. Research 2026-12-04: weather is the #1 "can't live without" (46%), agenda (25.9%), search-bar widget (22.9%) → program v2 candidates; music/notes/photos + widget stacks logged later-phase | User request 2026-12-04 — "deep research about the popular one… match some with our sketch icon pack"; §11 skin rules |
| 22 | Widget program v2 ships | Shelf **10 → 14**: **hourly weather** (4-slot strip · Now highlighted), **daily forecast** (5 rows · temp-range bars · today first), **agenda** (3 events · date line follows the calendar picker · READ_CALENDAR runtime permission, asked at first add, revocable), **search bar** (opens drawer search · tier 0). Weather glyphs become sketch-aware: in Sketch-match skin the sun/cloud/moon glyphs take the ink; data stays crisp. Honesty: weather is the only reason Tauncher holds INTERNET (normal · install-time · fetch code runs only if such a widget is placed → a zero-network F-Droid variant can ship without the two forecast cards) | User request 2026-12-04 — "fill the gaps" from the 2026-12-04 research (row 21) |
| 23 | Widget background · user choice | Placed widgets (home weather + minis · keyguard duo) ship **Transparent (default)** — the §11 rule stands — with a user-selectable **Soft scrim** (faint achromatic tint for busy photos) and **Solid card** (opaque surface + hairline). Control in the widget section, applied live to both devices, captured in the backup export as `widgets.{skin,background}`. **Settles the old Phase-4 "busy-photo scrim" decision**: the user decides, we never force one. Per-widget override = later candidate | User request 2026-12-04 — "can they have background or hide it? the widget background" |
| 24 | Line · Color — user-decided | **Seventh pack, optional by design**: the Line family ships both faces — monochrome **Line** (family default) and **Line · Color** (same 1.5px line work, brand hues, crisp — no turbulence). Original stays the contract; covered set stays 4 apps; uncovered always falls back | User request 2026-12-04 — "can we make it optional, may be user decide it" |
| 25 | Drawer power suite | New tour section: **hidden apps** (our list, our state, zero permission) + **PIN gate** (privacy screen for passing eyes — not a security boundary, stated in mock) · **notification badges** (NotificationListenerService — the one special access Tauncher could ever ask for: opt-in, off by default, revocable) · **per-icon swipe actions** (hide = our state, info = settings intent, uninstall always ends in system confirmation) · **search sheet designed** (apps + actions only; torch/hotspot hand off to system surfaces; no contacts, no web) | User request 2026-12-04 — backlog list: "Hidden apps + PIN + Search sheet design + Notification badges + Per-icon swipe actions" |
| 26 | Stacks + per-widget backgrounds | **Widget stacks**: one slot, up to four real widgets, our own composition (system draws one per slot; we scroll), **free** where Niagara charges Pro; each page keeps the ~30-min refresh budget; clock page follows the calendar picker. **Per-widget background override**: Inherit → None → Soft → Solid cycle per widget; None forces transparent against a global card; demoed live on home weather + minis | User request 2026-12-04 — "Widget stacks + Per-widget background overrides" |
| 27 | Charging animation | Boundary first: system charging UI (status bar, shade, AOD) is Android's — untouched (§9). Ours: the **battery widget's live state** — bolt pulse + time-to-full caption from BatteryManager's sticky broadcast, zero permissions; reduce-motion honored twice over (system animation scale + page prefers-reduced-motion): bolt stays, pulse stops | User request 2026-12-04 — "can we add charging animation?" |
| 28 | User-installed fonts | Fourth typeface slot **"Your font"**: file chosen via the system picker (SAF delegation — same as backup, zero permissions), copied app-private, applied to clock/date/drawer labels only. License stays the user's; launcher never redistributes; bundled three stay OFL; system text never touched | User request 2026-12-04 — "custom font so user can add there font" |
| 29 | Launch languages | **English-only launch, every string externalized from day one** (strings.xml discipline — zero hardcoded literals in Compose, review-enforced); **Bangla translation by the author** as the first community translation — "we can do it, so we don't have to wait for other community members." A translator's job becomes: copy `strings.xml` → `values-bn/`, translate, PR | User decision 2026-12-04 |
| 30 | Phase 1 executed | Package ID settled as `io.github.tbahsan.tauncher` (app) / `.iconpack` (pack) — F-Droid-friendly, matches the GitHub org. Calendar engine built offline (tabular Hijri at epoch 1948439 — numerically verified against the Umm al-Qura vector; Bangla solar with the verified 1433 anchor; mean-synodic moon) with **golden tests on the JVM** (`:theming-shared:test`). App list loading moved to Dispatchers.IO. All UI strings externalized. Tag-triggered release workflow. Icon-pack filter fixed: it must exclude the **iconpack module itself**, never the launcher | Agent execution 2026-12-04 |
| 31 | Phase 2 executed | Home pager (3 pages, indicator dots, long-press = settings), settings sheet (theme / calendar system / grid densities / labels / girih overlay / wallpaper — all wired to DataStore via one atomic `save()`), girih lattice as **code** (one drawing function doing Layer 0 wallpaper + Layer 2 overlay; no bitmap assets, builds stay reproducible), user-photo wallpaper via the zero-permission Photo Picker + persisted URI grant, live clock fixed (the skeleton's `androidx.compose.runtime.LocalDate` import never compiled) | Agent execution 2026-12-04 |
| 32 | Icon pack v1 + repo hygiene | 8 hand-drawn girih-motif vectors in `iconpack` (stroke-only, achromatic — style samples, artwork licensing separate from GPL-3.0), `tools/make_appfilter.py` generator + `app_map.json` source of truth (committed appfilter.xml is the generated artifact), explicit `foundation` deps in both modules, CI runs the golden tests before `assembleDebug` | Agent execution 2026-12-04 |
| 33 | Codespaces-ready | `.devcontainer/` added: JDK 17 image (matches CI) + idempotent Android SDK setup script; pinned cmdline-tools build number documented with update instructions. The project now builds in a browser, no local toolchain needed | Agent execution 2026-12-04 |
| 34 | Promo page | GitHub Pages site in `docs/` — fully self-contained (inline SVG girih, phone mockup built from the real icon-pack motifs, no external assets except the CI badge), with a **live triple-calendar demo**: the verified engine ported to JS, vector-tested in node against the same golden values before embedding | Agent execution 2026-12-04 |
| 35 | Promo page v2 — premium | Editorial redesign after owner feedback ("too generic"): serif-italic accent typography against the grotesque, rotating girih rosette medallion, film grain + vignette atmosphere, spec-sheet stats strip, numbered sections, hairline panels, scroll reveals (reduced-motion aware). Achromatic identity and the live triple-calendar engine unchanged — render test re-passed | Owner feedback + agent execution 2026-12-04 |
| 36 | First full build + download path | Both debug APKs built and verified with `aapt2`: launcher 35.7 MB (`provides-component: launcher`, minSdk 34 / targetSdk 36, adaptive-only icon — safe at minSdk 34, no bitmap fallback needed), icon pack 2.7 MB; golden tests still 7/7. Fixed on first full compile: `FLAG_GRANT_READ_URI_PERMISSION` (was abbreviated), cross-module smart-cast of `wallpaperUri` (local `val`), `androidx.core.graphics.drawable.toBitmap` import (the Compose `toBitmap` does not apply to `Drawable`), `compileSdkMinor = 2` in all modules (Compose 1.13.1 requires API ≥ 37.1; AGP 9.5 exposes `compileSdkMinor`), and `Theme.DeviceDefault.DayNight.NoActionBar` does not exist in API 37 → DayNight parent + `windowActionBar`/`windowNoTitle` flags. Devcontainer script corrected (`platforms;android-37.2`, `build-tools;36.0.0` — the bare `android-37` package does not exist). CI: checkout/setup-java bumped to v5; release.yml now attaches **both** APKs. Promo page: download section (launcher + icon-pack cards), nav Download anchor, explicit author credit (README Credits section, footer, status section) | Agent execution 2026-12-04 |
| 37 | Real-device bug: empty home & drawer — package visibility | Owner sideloaded v0.1.0 on Android 14+: no icons on home or drawer. Root cause: Android 11+ package-visibility rules hide every other app from any app that declares no `<queries>` — the manifest comment "deliberately zero permissions" was wrong on this point. Fix: `<queries>` declaring MAIN/LAUNCHER visibility — a declaration, not a runtime permission, no prompt, not QUERY_ALL_PACKAGES (§9 spirit intact). Version bumped to 0.1.1 (code 2) in both modules. Promo-page honesty pass: icon-pack card no longer implies Tauncher resolves packs yet; "mockued" typo fixed. Owner also noted widgets/absent features vs the mockup — ledger: widget engine, 7-pack gallery, motion studio, hidden apps, badges, stacks are mockup + §12 roadmap, not code; page Working/Next status columns stand | Owner report + agent execution 2026-12-04 |
| 38 | Status-strip increment (v0.1.2) — first differentiator shipped | Slim achromatic strip, top-right of home: network type · battery glyph · charge bolt · percent — the LineageOS-gap features from the differentiation brief. Battery: sticky ACTION_BATTERY_CHANGED broadcast + receiver (zero permissions). Network: ConnectivityManager default-network callback, fully event-driven (no polling timers). First Tier-1 permission taken: ACCESS_NETWORK_STATE — benign normal, no prompt, §9 intact. Labels stay coarse (Wi-Fi/Mobile/Ethernet/VPN/Offline): API 37's NetworkCapabilities exposes no radio-subtype constants (verified against android.jar), so the strip never fakes LTE/5G; signal bars stay rejected. Pure logic (`data/SystemStatus.kt`: classifier + percent math) covered by 9 new JVM golden tests (`:app-launcher:test`, §12 G6 discipline). Settings toggle, default ON, persisted like girih. Both modules bumped to 0.1.2 (code 3) | Agent execution 2026-12-04 |
| 39 | Icon-pack resolution increment (v0.1.3) | Tauncher now applies installed icon packs. Discovery: de-facto standard actions org.adw.launcher.THEMES + com.novalauncher.THEME, both added to <queries> (visibility declarations — still zero runtime permissions). Each pack's res/xml/appfilter.xml is parsed once (ConcurrentHashMap cache): ComponentInfo{pkg/class} → the pack's drawable, exact match beating the package-level wildcard (ComponentInfo{pkg/} — what tools/make_appfilter.py emits for package-wide entries). Drawables load from the pack's own Resources and cache per component. Original artwork is the permanent fallback: every failure path (no mapping, unreadable resource, pack uninstalled mid-session) returns null and keeps the app's icon — a pack can never blank or crash the launcher. Pure name logic (relative/absolute classes, ComponentInfo parsing, wildcards) lives in data/ComponentNames.kt with 7 new golden tests (:app-launcher:test now 16). Settings: Icon pack chip row (FlowRow; hidden when no pack installed), null = Original, persisted nullable like the wallpaper URI. AppInfo gained activityName; resolution layers reactively (flatMapLatest settings × raw apps, flowOn IO) so switching packs restyles home + drawer instantly. Both modules 0.1.3 (code 4). Build lesson, now documented in ComponentNames' KDoc: Kotlin block comments **nest** (unlike Java) — a literal slash-star sequence written inside a comment opens a phantom nested comment that silently swallows the rest of the file; one build cycle caught it | Agent execution 2026-12-04 |
| 40 | Home drag & drop + drawer home management (v0.1.4) | Completed increment #3 from the plan workspace: dedicated `home_layout` DataStore (`HomeLayoutRepository`), pure ordering engine (`HomeOrderLogic` + 12 new JVM golden tests, `:app-launcher:testDebugUnitTest` now 28), per-page `LazyGridState` & window origins in `HomeScreen` with long-press lift/drag, auto page-hop, bottom drop-to-remove zone, `Modifier.animateItem()`, drawer long-press Add/Remove from home, scrollable `SettingsSheet` with "Reset home layout" escape hatch, and CI updated to run both `:theming-shared:testDebugUnitTest` and `:app-launcher:testDebugUnitTest`. Also fixed a v0.1.3 bug where `SettingsRepository.save()` omitted `Keys.ICON_PACK_PACKAGE` so icon pack selection never persisted. Both modules bumped to 0.1.4 (code 5) | Agent execution 2026-12-04 |
| 41 | Full Phase 2 Theming + Drawer Power Suite + Control Center + QS Tile + SAF Backup + Bangla i18n (v0.1.5) | Shipped the complete core feature set across all 3 modules: (1) `theming-shared` — 4 procedural girih patterns (`Lattice`/`Zellij`/`Khatam`/`Mihrab`) + overlay weight (`Off`/`Subtle`/`Bold`), `IconShapes` (`Adaptive`/`Circle`/`Squircle`/`Rounded`/`Teardrop` clipping silhouette only), `IconSize` (`S`/`M`/`L`), `ClockStyle` (`Hero`/`Mono`/`Halo`/`Plate`), `FontChoice` (`Sans`/`Serif`/`Mono`), `MotionTokens` with reduce-motion 0 ms floor, and offline `PrayerSolarEngine` (14 bundled cities, sunrise/sunset, Salah times, Qibla bearing — golden-tested against the Dhaka 2026-12-04 vector); (2) `app-launcher` — swipe-up multi-column drawer (`drawerGridColumns` 4–7, A–Z/Recent sort, hidden apps + local privacy PIN gate, App Info & system Uninstall actions), swipe-down `ControlCenterSheet` (volume/brightness/torch + system panel shortcuts, Tier 0), floating monochrome pinned `Dock` (3–5 slots), live `BroadcastReceiver` for package installs/removals, `BatteryTileService` Quick Settings tile + one-tap `requestAddTileService`, zero-dependency `BackupCodec` (`taunch/1` JSON) wired to SAF `CreateDocument`/`OpenDocument` with confirm-first restore, Android 13+ `<monochrome>` adaptive launcher icon layer, and full Bangla translation (`values-bn/strings.xml`); (3) `iconpack` — doubled original girih vector motifs from 8 → 16 and expanded `app_map.json` / `appfilter.xml` to 36 entries. Total JVM golden tests: **45/45 green**. Both modules bumped to 0.1.5 (code 6) | Agent execution 2026-12-04 |
| 42 | Hardening & polish pass (v0.1.6) | Fixed edge-case bugs found in v0.1.5 review: (1) `HomeScreen` now scales home page count dynamically (`maxOf(3, ceil(apps/perPage))`), attaches/cleans per-page `LazyGridState` via `DisposableEffect`, supports dropping onto sparse/empty trailing pages, adds bottom clearance above the floating dock, removes the full-screen tap ripple on empty-space `combinedClickable`, memoizes `PrayerSolarEngine.compute()` per day/city rather than per clock tick, downsamples large user wallpaper photos to ≤2048 px on `Dispatchers.IO`, and wires `MotionTokens` + `ANIMATOR_DURATION_SCALE` reduce-motion into page-hop and lift animations; (2) `MainActivity` moves SAF backup read/write off the main thread onto `Dispatchers.IO` and checks for null output streams; (3) `IconPackRepository` clears caches on package changes; (4) `SystemStatusRepository` unregisters receivers/callbacks on `ViewModel.onCleared()`; (5) `ControlCenterSheet` syncs live torch state via `TorchCallback` and adds an Auto brightness reset; (6) `AppDrawerSheet` adds `navigationBarsPadding()`, bottom `contentPadding`, and `animateItem()`; (7) `docs/index.html` and `README.md` updated for `v0.1.6` honesty. Both modules bumped to 0.1.6 (code 7) | Agent review + execution 2026-12-04 |
| 43 | Full Launcher & Production Release Pipeline (v0.2.0) | Completed the remaining core launcher, widget, and release-engineering milestones: (1) **Widgets & stacks (`WidgetShelf.kt` + `TauncherWidgets.kt`)** — built-in horizontal widget stack (Analog clock in 4 dial styles, Triple calendar, Moon & sun arc, Battery with reduce-motion charge pulse, opt-in Prayer & Qibla), global + per-widget background overrides (`Inherit`/`None`/`Soft`/`Solid`), Crisp vs Sketch widget skin, Android `AppWidgetHost` picker/hosting, and 3 lock-screen-eligible `AppWidgetProvider`s (`Clock`, `Calendar`, `Battery`); (2) **Drawer & Typography** — alphabetical A–Z index scrubber rail, apps + launcher/system quick-actions search, SAF user-installed `.ttf/.otf` font loader (`FontChoice.CUSTOM`), and `WindowSizeClass`-aware column/width scaling (`600dp`/`840dp`); (3) **QS & Triage** — second `ControlCenterTileService` QS tile, debug `StrictMode` policy, and zero-network local crash recorder with Settings "Copy last crash" clipboard triage; (4) **Engines** — leap-year-aware multi-year Bangla calendar stepping + configurable `PrayerMethod` (`Karachi`/`MWL`/`ISNA`/`Umm al-Qura`) and `hanafiAsr` toggle + expanded golden tests; (5) **Icon Pack** — native preview UI in `IconPackActivity` (`com.novalauncher.THEME` + `org.adw.launcher.THEMES`) and `tools/app_map.json` expanded to 68 app entries; (6) **Production Build & F-Droid** — R8 `assembleRelease` CI verification + `≤ 12 MB` APK size budget check, env-var release keystore signing (with `CI_SIGN_WITH_DEBUG` fallback when secrets aren't set), ProGuard keep rules, and `fastlane/metadata/android/en-US/` listing assets. Both modules bumped to `0.2.0` (`versionCode = 8`) | Agent execution 2026-12-05 |
| 44 | International Polish, Folders, Shortcuts & Gestures (v0.3.0) | Competitive launcher polish while preserving §9 near-zero permissions: (1) **Home Folders (`HomeLayout.folders`)** — create/add/remove/rename monochrome home folders strip + modal grid backed by DataStore & `taunch/1` JSON backup; (2) **Home Context Menus & App Shortcuts (`ShortcutHelper`)** — hold-without-drag on Home or long-press on Dock/Drawer opens shared `AppActionDialog` showing live Android dynamic/manifest shortcuts (`LauncherApps.getShortcuts`), pin/home/folder controls, App info, and Uninstall; (3) **Opt-In Notification Count Badges** — `TauncherNotificationListener` (strictly local, ignoring ongoing/summary notifications, OFF by default) rendering monochrome pill counts across Home, Dock, Folders & Drawer; (4) **Configurable Double-Tap Home & Lock Service** — `DoubleTapAction` (`Off`/`Lock screen`/`App drawer`/`Control center`/`Settings`) plus opt-in `TauncherLockService` accessibility action (`canRetrieveWindowContent="false"`); (5) **Clock 12/24h & Internationalization** — `ClockTimeFormat` (`System`/`24h`/`12h`), `Locale`-aware Gregorian formatting, localized moon phases & prayer names, TalkBack headings & content descriptions, non-blocking Android Lint CI report, "About Tauncher" card, and complete 5-locale translations (`en`, `bn`, `ar`, `in`, `es`). Both modules bumped to `0.3.0` (`versionCode = 9`) | Agent execution 2026-12-05 |
| 45 | Polish release (v0.4.0) | Sparse home grid, live Customize Studio, universal icons, frosted drawer (`77ea150`, `8a5ae20`). Both modules bumped to `0.4.0` (`versionCode = 10`) | Git history 2026-12-05 |
| 46 | Polish release (v0.5.0) | Premium SIM top bar, on-home widget controls, clock/widget polish, control center redesign. Both modules bumped to `0.5.0` (`versionCode = 11`) | Git history 2026-12-08 |
| 47 | Premium polish pass 1+2 (v0.6.0–v0.6.1) | Contrast/surfaces pass, presets, opt-in Material You, donation support; **launcher + theming-shared minSdk lowered 34 → 28 (Android 9+)** while the icon pack stays at minSdk 34; second contrast pass in v0.6.1 (`605b3b8`, `e24a5a4`, `2ca3530`, `68edff3`, `52dab18`, `897992c`). Both modules bumped to `0.6.1` (`versionCode = 13`) | Git history 2026-12-10 → 2026-12-17 |
| 48 | Phase 3 retention (v0.6.2) | Configurable gestures (`SwipeDownAction.NONE`, `DoubleTapAction` notification shade / drawer search, `IconSwipeAction`), ranked instant local search + recent search chips, custom web shortcuts with Customize Studio Links tab + drawer action pills, smart category organization + Settings PIN-gated hidden-apps Unhide / Unhide all, new golden tests (`SearchLogicTest`, `WebShortcutTest`), and Phase 4 settings schema groundwork (`oneHandedMode`, `controlCenterContrastMode` — persisted/backed up, UI wiring deferred to `v0.7.1`). Both modules bumped to `0.6.2` (`versionCode = 14`). Full notes: [CHANGELOG.md](CHANGELOG.md) | Agent execution 2026-12-20 |

---

## 3. Toolchain (verified 2026-12-04 against Google Maven / Maven Central)

| Component | Version | Note |
|---|---|---|
| Android Gradle Plugin | **9.5.3** | Stable. AGP 9 = **built-in Kotlin** |
| Gradle | **9.9.3** | Current; wrapper committed (jar + properties) |
| Kotlin | **2.5.0** via Compose compiler plugin | ⚠️ Do **NOT** apply `org.jetbrains.kotlin.android` — AGP 9 rejects it. The `org.jetbrains.kotlin.plugin.compose` plugin pins the Kotlin version |
| JDK | 17+ | Android Studio bundles a compatible JDK — nothing to install |
| compileSdk | 37 (Android 17) | Required by Compose BOM 2026.12+ |
| Compose BOM | 2026.12.00 | Keeps all Compose artifacts aligned |
| AndroidX | activity-compose 1.13.0 · lifecycle 2.11.1 · core-ktx 1.19.1 · datastore 1.3.0 | |

Key docs: [Built-in Kotlin migration](https://developer.android.com/build/migrate-to-built-in-kotlin) ·
[AGP release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) ·
[Compose compiler guide](https://kotlinlang.org/docs/compose-compiler-migration-guide.html)

---

## 4. Architecture

```
┌────────────────────────────────────────────────────────────┐
│                        app-launcher                        │
│                                                            │
│  MainActivity (HOME + DEFAULT intent)                      │
│    ├── HomeScreen      — clock, icon grid, pages (Phase 1) │
│    ├── AppDrawer       — swipe-up drawer + search (Phase 1)│
│    ├── Settings UI     — the customization surface (Ph. 2) │
│    ├── LauncherViewModel / AppRepository / SettingsRepository
│    └── Widget host     — AppWidgetHost (Phase 4)           │
│              │ reads                                      │
│              ▼                                            │
│  DataStore Preferences  (launcher_settings)                │
└──────────────┬─────────────────────────────────────────────┘
               │ depends on
┌──────────────▼─────────────────────────────────────────────┐
│                      theming-shared                        │
│   LauncherSettings (the single source of truth)            │
│   launcherColorScheme() — System / Light / Dark monochrome │
│   TauncherDesignTokens + IconShape + typography tokens     │
└────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────┐
│                          iconpack                          │
│   Vector icons + adaptive masks + appfilter.xml            │
│   Detected by any launcher via org.adw.launcher.THEMES     │
│   (works standalone in Nova/Lawnchair, and inside ours)    │
└────────────────────────────────────────────────────────────┘
```

**The theming seam:** every pixel of color/shape/type flows from
`LauncherSettings → launcherColorScheme() → MaterialTheme`. The settings UI can
never drift from the rendered UI because they read the same object.

---

## 5. Roadmap (solo, full-time — tight iterations)

> **Status as of `v0.8.0` (2026-12-21):** Phases 0–4 are shipped through v0.7.1 (web shortcuts management, icon swipe action customization, recent searches management). v0.8.0 is a version-bump and documentation-correction release with no runtime feature changes. Phase 5 features are next — settings schema groundwork for `oneHandedMode` and `controlCenterContrastMode` is already persisted and backed up.
> The checklists below are the original plan and are not maintained line-by-line — see
> the decision log (§2) and [CHANGELOG.md](CHANGELOG.md) for what actually shipped.

### Phase 0 — Skeleton ✅ (done in this scaffold)
- [x] Monorepo: 3 modules, verified toolchain, CI workflow, GPL-3.0
- [x] Home intent filter, clock + icon grid + searchable drawer placeholder
- [x] DataStore-backed settings + System/Light/Dark monochrome color plumbing
- [ ] **You:** get it running on an emulator (checklist below)

### Phase 1 — Core launcher (week 1)
- [ ] Real app drawer: swipe-up gesture from home, full-screen grid
- [ ] Multi-page home workspace (HorizontalPager), swipe between pages
- [ ] Move app loading off the main thread; cache the list
- [ ] App launch hardening: missing launch intents, multi-window apps
- [ ] Settings screen v0: grid density, show/hide labels, dynamic color toggle
- [ ] Predictive back support
- [ ] Calendar golden tests — the verified 2026-12-04 vectors become fixtures: Fri 4 Dec → Hijri 24 Jumada II 1448 · Bangla ১৯ অগ্রহায়ণ ১৪৩৩ · moon ~20% · Dhaka sun 6:26→17:13 · Qibla 277° (§12 G6)
- [ ] StrictMode `penaltyDeath` in debug + macrobenchmark module + WindowSizeClass-aware layout from day one (§12 G1/G4)
- [ ] String hygiene rule from day one: every user-facing string in `strings.xml`, no hardcoded literals in Compose (§2 row 29); author's Bangla `values-bn` lands right after the v0.1 string freeze

### Phase 2 — Theming engine + settings (weeks 2–3) ← *the soul of the project*
- [ ] Color: System/Light/Dark monochrome schemes (§11); **no wallpaper tint on launcher chrome**
- [ ] Geometry: subtle girih layer — on/off, **4 pattern styles** (Lattice · Zellij · Khatam · Mihrab), weight Off/Subtle/Bold, below-content contrast; seamless vector tiles, cached (§11)
- [ ] **Layout & density**: home grid presets (4×5 · 5×6 · 6×6), icon size S–L, label toggle, dock 3–5; drawer columns 4–7 (§2 row 16)
- [ ] **"Calendar & prayer" settings section** — collapsed/hidden by default: Gregorian/Hijri/Bangla picker + prayer-times toggle (§2 row 13, §11)
- [ ] **Clock & widget style controls** — digital ×4, dial ×4, triple-calendar ×3, font ×3 bundled + **user-font slot** (SAF-delegated .ttf/.otf, row 28); transparent widgets on home & keyguard with **per-widget background override** (row 26) (§11 · Clock Studio mock)
- [ ] Icon shapes: original adaptive / circle / squircle / rounded / teardrop clipping (never recolor artwork)
- [ ] Typography: bundled open fonts + size scale
- [ ] Dock configuration (pinned apps row)
- [ ] **Customizable top strip** on home: clock, battery %, network type, optional live ↑↓ speed arrows (§9)
- [ ] Motion: shared-element transitions home→drawer, sheet springs
- [ ] Settings UI polish: live preview thumbnails

### Phase 3 — Icon pack v1 (weeks 3–4)
- [x] Decide the visual language first — **decided 2026-12-04: Original + six redraw languages — monochrome (Sketch · Girih · Line) + tinted (Sketch · Color · Girih · Color · Line · Color; Line · Color added row 24, user-decided)**, 2 normal + statement-style range (§2 rows 14 + 17–18 + 24, §11; mock: Icon Packs studio)
- [ ] ReactList pipeline: pack metadata + script that generates `appfilter.xml` per bundled pack
- [ ] First 30–60 icons for the most-installed apps in the six redraw languages (⚠️ original designs only — never trace trademarked artwork)
- [ ] **Fallback engine**: uncovered apps render Original artwork — never blank, never broken (§11)
- [ ] Adaptive-icon masks per shape (masks clip, packs redraw — two independent axes)
- [ ] Validate in Nova/Lawnchair + our own launcher

### Phase 4 — Widgets, search, gestures (week 5)
- [ ] Widget host + Glance/RemoteViews starter widgets styled to the pack: digital clock, **analog clock**, weather, battery, network speed, **triple-calendar (Gregorian + Hijri + Bangla in one widget)**, **moon phase**, **sun arc** + **opt-in** Salah-times & Qibla widgets — §11
- [ ] **Widget skins**: Crisp (default) + **Sketch match** — analog/battery/moon/sun/Qibla redrawn in the Sketch ink language (same turbulence filter); data widgets stay crisp (§11, §2 row 21)
- [ ] **Widget program v2 · remaining** (v1 of the three research gaps shipped 2026-12-04 — see row 22): music/media controls, notes quick-capture, photos widget + widget stacks (Niagara Pro · Smart Launcher pattern) as later-phase candidates; respect the 30-minute widget-update budget (clocks-with-seconds aside)
- [ ] **GPS opt-in flow** for Salah/Qibla region: `ACCESS_FINE_LOCATION` runtime prompt only when "Auto-detect region" is enabled; bundled city list stays the zero-permission fallback — §9 tier 2b
- [ ] Launcher search integration (system "app search" from any home screen)
- [ ] Gesture options: swipe-up drawer (default), long-press actions
- [ ] **"Control center" panel**: volume + brightness sliders, torch, shortcuts to system panels (§9)
- [ ] **Motion system**: duration-token family (drawer 320 · pages 300 · folder 240 · control center 340 · icon-tap 260 ms) × global speed multiplier (0.5–2×) · per-surface effects (slide/fade/none · smooth/spring snap · scale/fade pop · bounce/ripple tap) · reduce-motion = 0 ms floor (§11, §2 row 20)
- [ ] **Tauncher QS tiles** via `TileService` (≤2 per Google guidance): e.g. battery % + "open control center" (§9)
- [ ] **Wallpaper picker**: bundled monochrome + girih-art wallpapers, or any user photo via the system **Photo Picker** (`ACTION_PICK_IMAGES` — zero permissions, never `READ_MEDIA_IMAGES`); home↔lock sync toggle (§9, §11)
- [ ] **Drawer knobs**: sort (A–Z · installed · most-used), A–Z index rail, search placement (none · top · floating); hidden apps behind a local PIN — the whole drawer-power suite is designed in the mock (row 25), these are the build reminders
- [ ] **Backup & restore**: one `taunch/1` JSON file — grid, packs, wallpaper, pattern style, clocks, calendar, opt-in flags; confirm-first restore; **cloud destinations by SAF delegation only** (`ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT` — Drive · Proton · OneDrive · Nextcloud · local; the picker does the I/O, still no INTERNET permission, no SDK); manual saves, never scheduled (§2 row 19)
- [ ] Keyboard-safe search, haptics
- [ ] **Lock-screen readiness**: no `not_keyguard` opt-out; dynamic color + dynamic resizing (Android 16 QPR2+ lock-screen widget page) + a "sync lock-screen wallpaper" toggle (§9)

### Phase 5 — Hardening + release (week 6+)
- [ ] Test matrix: emulator API 34/35/36/37 + a low-RAM physical device
- [ ] Memory/perf audit (JankStats, leaks), R8 release build verification
- [ ] CI gate green on every release tag: unit tests + lint + R8 build + APK size budget ≤ 12 MB (§12 G1)
- [ ] Branding: real launcher icon, screenshots, one-page website (GitHub Pages)
- [ ] Signed release build (keystore — **never** committed)
- [ ] F-Droid submission: account on the lab, MR to `fdroiddata`, reproducible-build flags
- [ ] Tag `v0.1.0`, publish release artifacts on GitHub

> ⚠️ F-Droid MRs take weeks to merge — prepare the metadata early (Phase 5 start),
> don't wait until everything is polished.

---

## 6. First steps (this weekend)

1. **Install Android Studio** (latest stable) → https://developer.android.com/studio
   - It will prompt to download SDK components — accept (you need **SDK Platform 37** + Build-Tools; the IDE offers to install them automatically on first sync).
2. **Copy this project** to your machine, open the folder (**File → Open**).
   - First sync downloads Gradle 9.9.3 + dependencies (a few minutes). ☕
3. **Create an emulator**: Device Manager → Create Device → e.g. Pixel 8 →
   pick a system image **API 34 or newer** (Android 14+).
4. **Run** (▶) → the skeleton home screen appears.
5. Press **Home** on the emulator → Android asks which app to use → pick ours → *Always*.
   That's the launcher handoff — the single most "real launcher" moment of the project.
6. **If sync/build shows any error**: copy the *full* error text and bring it back.
   Toolchain drift happens; we fix versions together in minutes.

---

## 7. Learn-list (launcher-specific concepts, in order)

| Concept | Where | Why it matters |
|---|---|---|
| HOME/DEFAULT intent & default-home handoff | [Manifest activity docs](https://developer.android.com/guide/topics/manifest/activity-element) | What makes an app a launcher |
| PackageManager queries & package visibility | Android docs: *Package visibility* | Listing apps correctly on modern Android |
| Compose fundamentals | https://developer.android.com/develop/ui/compose | The whole UI language |
| Material 3 | https://m3.material.io | Color system, typography, motion |
| Adaptive icons | Android docs: *App icons* | Icon masks; the icon pack's foundation |
| Icon pack format (appfilter) | Community knowledge (ADW/Nova) — no official doc | Standalone-pack compatibility; validate empirically in Phase 3 |
| App widgets | https://developer.android.com/develop/ui/views/appwidgets | Phase 4 widget host |
| Compose performance | `Lazy layouts`, `remember`, stability | A launcher that janks = uninstalled |

---

## 8. Risks & notes

- **Don't daily-drive it on your main phone** until Phase 2+ — a buggy launcher
  means a confused user every time they press Home. (Emulator first, always.)
- **Icon copyright:** only original artwork in the pack. "Inspired-by" generic
  icons are fine; tracing Google/Apple/WhatsApp icons is not.
- **R8/minification** can break reflection-based code — we have none today;
  keep it that way or add keep rules when needed.
- **AGP major versions** move fast (9.x now, 10.x eventually). Pin versions
  (done — the catalog), upgrade deliberately, never mid-release.
- **compileSdk 37** requires the SDK platform download in Studio — one-time, automatic.

---

## 9. System-UI boundaries — what a launcher can & can't touch

The system status bar and the notification shade ("shutter") belong to **SystemUI**,
a privileged system app. No launcher — not even the best commercial ones — can inject
content into them. Only custom ROMs can. But launchers own everything *inside* the
screen, and that's where we play:

| Desired feature | System mechanism | Verdict |
|---|---|---|
| Custom battery/wifi/signal icons **inside the system status bar** | SystemUI (system app) | ❌ Impossible for any launcher |
| Tint / transparent-ize the system status bar, light-vs-dark icons | Window insets API | ✅ Easy |
| Hide the status bar on home only (immersive) and draw our own strip | Fullscreen flags | ✅ Our choice |
| Custom top strip: clock, **battery %**, **network type**, notification count | BatteryManager (no permission) · ACCESS_NETWORK_STATE (benign) · NotificationListenerService (user opts in) | ✅ Phase 2 |
| Signal-strength **bars** / wifi RSSI | Needs READ_PHONE_STATE or location permission | ⛔ Rejected — breaks the zero-permission principle, and readings are flaky |
| Modify the **notification shade layout** itself | SystemUI | ❌ Impossible (ROM-level only) |
| Add a **tile to the Quick Settings panel** | `TileService` — public to ANY app, no special permission | ✅ **Possible — see below. This changes the game** |
| In-launcher **"control center"**: volume slider, brightness slider, torch | AudioManager · window brightness · CameraManager | ✅ Phase 4 |
| Toggle wifi / bluetooth / mobile data directly | System privilege required | ⚠️ Standard workaround: open the system panel instead |
| Screenshot button in launcher | Only public API = MediaProjection → consent dialog each time + foreground service | 🕳️ Backlog — Power+Vol already does this; revisit only if users ask |
| Replace / restyle the **lock screen UI** | Keyguard/SystemUI — Android 17 is expanding lock-screen customization, but first-party/OEM only | ❌ Impossible for any app |
| Set the **lock-screen wallpaper** | `WallpaperManager` + `FLAG_LOCK` (API 24+, benign) | ✅ Settings toggle — pairs with the bundled wallpaper set (§11) |
| Pick **any photo** as wallpaper | System **Photo Picker** — per-pick user grant; **no `READ_MEDIA_IMAGES`, no storage permission** | ✅ Wallpaper studio — bundled art + user photos; zero-permission stance intact |
| Save/open a backup **to a cloud** (Drive, Proton, OneDrive…) | Storage Access Framework — per-file grant through the system picker; **no permission, no INTERNET, no SDK** | ✅ Backup studio — delegation only; manual saves, since unattended SAF writes are unreliable |
| Get widgets onto the **lock screen** | Android 16 QPR2+ (AOSP): standard widgets are eligible for the lock-screen widget page unless they opt out (`not_keyguard`); Google advises dynamic color + dynamic resizing | ✅ Phase 4 — no special API, just build widgets lock-screen-ready |
| Overlay "lock screen companion" (YoLock/KLCK style) | `setShowWhenLocked()` (API 27+) + `SYSTEM_ALERT_WINDOW` special grant | ⚠️ Backlog — technically possible without system privileges, but needs draw-over special access; off by default per the permission policy below |

### The big find: Quick Settings tiles are open to any app (`TileService`)

We can't restyle SystemUI — but Android lets **any app contribute tiles to the
real Quick Settings panel**, fully supported:

- Declare a `TileService` (intent filter `android.service.quicksettings.action.QS_TILE`);
  **no special permission** — the `BIND_QUICK_SETTINGS_TILE` in the manifest is for
  the system to bind *to* us, not one we request.
- Users add it: QS panel → edit → **"From apps you installed"** → drag it in.
- On Android 13+ we can show a one-tap "add tile" prompt (`requestAddTileService()`)
  at the right moment.
- Tiles can update live while shown (`onStartListening`) → a **battery-% tile**, a
  **network-speed tile**, or a tile that **opens our control center** are all legal.
- Google's guidance: max ~2 tiles per app, don't use tiles merely to launch apps.
- Proven FOSS precedent: *QuickTiles* (on F-Droid) is built entirely on this.

Docs: [Create custom Quick Settings tiles](https://developer.android.com/develop/ui/views/quicksettings-tiles) ·
[SystemUI qs-tiles.md](https://android.googlesource.com/platform/frameworks/base/+/76769dc120ba/packages/SystemUI/docs/qs-tiles.md)

### Positioning vs. custom ROMs (the LineageOS question)

LineageOS already ships battery % and traffic arrows *inside the system status bar*
— but only because those features live in **their SystemUI fork**. That layer is
reachable by no app, Tauncher or otherwise (true system-bar surgery = ROM
development on LineageOS Gerrit, a different discipline entirely — noted, not pursued).

Tauncher's answer: deliver the same information through the layers apps *do* own —
top strip, QS tiles, control center — on stock Android (where these gaps are worst),
OEM skins, **and** custom ROMs alike. Universal reach is the differentiator.

### Permission policy (what F-Droid actually cares about)

F-Droid does **not** reject apps for requesting permissions. Its inclusion policy
targets non-FOSS licenses, proprietary tracking/ad/analytics dependencies
(GMS, Firebase, Crashlytics…), silent executable downloads, and undisclosed
anti-features. Permissions are simply **displayed** on the listing — users judge.
So the real constraint is *trust*, not policy. Our tiers:

| Tier | Examples | Rule |
|---|---|---|
| **0 — none** | Battery %, volume & brightness sliders, torch (`CameraManager.setTorchMode` needs no permission since API 23), device-wide speed arrows (`TrafficStats.getTotalRx/TxBytes` — no permission), QS tiles | Default. Everything currently planned lives here |
| **1 — benign normal** | `ACCESS_NETWORK_STATE` (network type for the top strip) | Only when it powers a visible feature |
| **2 — special access, opt-in** | `NotificationListenerService` (notification count on home) | Feature OFF by default, explained in settings, one system toggle |
| **2b — dangerous runtime, opt-in** | `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (GPS auto-region for Salah & Qibla) | Feature OFF by default; the runtime prompt fires **only after** "Auto-detect region" is enabled; the bundled city list stays as the zero-permission fallback |
| **Never** | Phone state, contacts, storage, camera, overlays | Breaks trust — this is why signal bars are out |

(Per-app network breakdown would need `PACKAGE_USAGE_STATS` → rejected; device-wide
totals are free. Historical/other-app data of any kind → rejected. Signal-bar
location stays rejected — flaky, invisible readings; location as an **opt-in
region source** for Salah/Qibla is tier 2b: a visible feature, disclosed on the
F-Droid listing, with a zero-permission fallback that keeps a default install
clean. Every Muslim prayer app does exactly this.)

---

## 10. Conventions

- `main` branch always builds (CI enforces it). Feature branches: `phase1-drawer`, etc.
- Small commits, imperative mood: *"Add swipe-up drawer gesture"*.
- **Naming: decided 2026-12-04 — "Tauncher"**, applied everywhere:
  `rootProject.name = "tauncher"`, packages `io.github.tbahsan.tauncher` /
  `io.github.tbahsan.tauncher.iconpack` / `io.github.tbahsan.tauncher.theming`, strings "Tauncher".
  The spelling also sidesteps the "TLauncher" Minecraft-brand collision.
  `applicationId` is locked to `io.github.tbahsan.tauncher` (app) and
  `io.github.tbahsan.tauncher.iconpack` (pack) per F-Droid convention (row 30).
- Versioning: SemVer (`0.1.0-dev` → `0.1.0` → `0.2.0` …), `versionCode` increments per release.

---

## 11. Visual design spec — Monochrome Geometry v4

**Status:** default direction chosen 2026-12-04. Live source mockup:
[`design/preview.html`](design/preview.html). It contains one design with working
System/Light/Dark and geometry on/off controls; the phones cover home, drawer,
and the notification shade.

### The color contract

- Tauncher's own chrome is **achromatic**: background, surfaces, dock, widgets,
  labels, controls, separators, and geometric ornament use neutral tokens only.
- **Original app-icon artwork is the only default color source.** Render the
  adaptive icon supplied by Android without recoloring, duotone conversion,
  wallpaper tinting, or a colored backplate. A shape mask may clip the
  silhouette but must not alter its pixels.
- **Icon packs are the opt-in exception, never automatic.** The bundled packs
  (Sketch · Girih · Line · Sketch Color · Girih Color) may redraw covered
  icons — the first three in monochrome line languages, the two Color
  variants tinted with each app’s own brand hues (Sketch Color per element;
  Girih Color tints the symbol while the octagon frame stays ink — §2 rows
  17–18) — but only when the user explicitly picks one.
  Uncovered apps always fall back to Original artwork — never a blank tile,
  never a broken icon — and the launcher chrome stays achromatic regardless
  of the active pack. Pack assets are self-made (F-Droid Non-Free Assets safe).
- Album art, if added later, is monochrome in this default theme; notification
  app icons retain their original color because they are app icons.
- Wallpaper-derived Material You color is **not** used by the default theme.
  This is a deliberate replacement of the earlier Fusion/dynamic-accent idea.

### Theme tokens

| Token group | Dark | Light |
|---|---|---|
| Background | `#090909` | `#F5F5F1` |
| Surface / widgets | `#151515` | `#FFFFFF` |
| Secondary surface | `#1D1D1D` | `#EAEAE5` |
| Primary ink | `#F5F5F2` | `#111111` |
| Secondary ink | `#D4D4CF` | `#333330` |
| Outline | `#62625F` | `#999992` |

`ThemeMode.SYSTEM` is the default and resolves via `isSystemInDarkTheme()`;
Light and Dark are explicit overrides. Shared values live in
`theming-shared/.../DesignTokens.kt` and `Theme.kt`.

### Islamic-inspired visual language

- Use **structure, not ornament**: eight-point stars, interlocking girih-style
  linework, symmetry, and restrained arch-inspired curves in widget details.
- Geometry sits only in empty space, defaults to **6% opacity**, and never
  reduces text/icon contrast. It is optional (`geometryEnabled`, default on).
- **No sacred text as decoration**, no mosque/crescent clichés, no copied
  religious artwork. The reference is mathematical craft and proportion.
- Base geometry should be generated as lightweight vector/path drawing, not a
  large bitmap. Cache the static pattern; do not animate it by default.
- **Wallpaper is user-owned; the lattice is a layer** (§2 row 15). Any wallpaper —
  bundled monochrome/girih art or a user photo via the system Photo Picker (zero
  permissions) — sits *under* the girih overlay. The overlay is achromatic,
  weight-controlled (off · subtle · bold), never above content contrast, so the
  identity reads on any photo. One toggle syncs home ↔ keyguard (`FLAG_LOCK`).
- Pattern styles — Lattice (default) · Zellij · Khatam · Mihrab — are seamless
  72×72 SVG line tiles: lightweight vectors, cached per style, no bitmaps, no
  animation. Final tiles get a designer pass before Phase 3 ships.
- **Motion is a token family, not ad-hoc timings.** Every Tauncher animation
  draws from shared duration tokens — drawer 320 ms · page-snap 300 · folder
  240 · control center 340 · icon-tap 260 — scaled by one user multiplier
  (0.5–2×), with per-surface effects (slide/fade/none · smooth/spring snap ·
  scale/fade pop · bounce/ripple tap); the system "remove animations" /
  reduce-motion flag forces 0 ms — an accessibility floor, never a preference.
  App open/close and recents stay system-animated; we inherit the Developer
  Options scale and never fight it (§2 row 20).
- **Widget skins: Crisp is the default; Sketch match is opt-in.** The five
  drawn widgets (analog clock · battery · moon phase · sun arc · Qibla) can
  adopt the Sketch pack's ink — wobbled double-stroke through the same
  turbulence filter — while data widgets (digits, rates, tables) stay crisp.
  Skins never change information density, transparency rules, or the color
  contract (§2 row 21).
- **Widget honesty clauses (row 22).** The two forecast cards (hourly · 5-day)
  are the only reason Tauncher would hold INTERNET — a normal, install-time
  permission with no runtime prompt; the fetch code runs only when a weather
  widget is actually placed, so a zero-network F-Droid variant ships without
  them. Agenda reads the system calendar through READ_CALENDAR — a dangerous
  runtime permission asked at first add and revocable in system settings. The
  search-bar widget needs nothing (tier 0). No widget self-updates faster
  than the platform's ~30-minute budget.
- **Drawer power honesty (row 25).** Hidden apps live only in our drawer's
  list; the PIN is a privacy screen, not a security boundary — and the mock
  says so on the card. Badges are the single special-access permission
  Tauncher could ever request (NotificationListenerService): opt-in, off by
  default, revocable in system settings. Swipe actions need nothing; the
  search sheet searches apps and actions only.
- **Charging & user fonts (rows 27–28).** The battery widget's charging
  state is the only charging animation we draw — system charging UI stays
  Android's. User fonts arrive through SAF delegation like backups, stay
  app-private, and license responsibility stays with the user.
- **DECIDED 2026-12-04 — opt-in, hidden by default:** prayer-times + Hijri-date
  features live under a "Calendar & prayer" settings section and are OFF until
  the user enables them ("available for anyone who wants it" — nothing religious
  or cultural is imposed by default). The girih pattern keeps its own
  default-on toggle as part of the base design.
  - **Three calendar systems**, user-choice, all offline: **Gregorian · Hijri ·
    Bangla** (Bangla months e.g. বৈশাখ–ফালগুন via bundled era tables; Hijri via
    tabular conversion). The picker drives the clock, date strip, and single-date
    widgets; the **triple-calendar widget** (added 2026-12-04) shows all three
    systems at once and highlights the active row — mocked on home, the widget
    shelf, and the keyguard zone in the full-tour preview.
  - Open Phase-4 decisions: Hijri convention (tabular vs Umm al-Qura) and
    prayer-time calculation method (offer regional conventions — e.g. for
    Bangladesh — alongside MWL/ISNA/Karachi).
  - Mockup data (full-tour preview, 4 Dec 2026): Hijri per Umm al-Qura
    **24 Jumada II 1448 AH**; Bangla per Bangla Academy (2019 revision, the
    official calendar of Bangladesh) **১৯ অগ্রহায়ণ ১৪৩৩** — the West Bengal
    tradition reads ১৮ the same day, the concrete reason the engine needs a
    convention choice rather than one hardcoded table.
  - Salah engine: astronomical algorithm, fully offline. Region source is a
    user choice: **GPS auto-detect** (opt-in, tier 2b — the runtime prompt
    fires only after "Auto-detect region" is enabled) **or the bundled city
    list** (zero permissions). Qibla bearing follows the same source; the
    widget shows bearing + direction, while the live compass needle lives
    in-app / in a tile (sensors are permission-free). Widgets land on the
    Android 16+ lock-screen widget page (§9), framed per the geometry rules
    above — structure, not ornament.

### Shape, spacing, and screen rules

- Widget corner 24 dp · small widget 18 dp · dock 26 dp · illustrative icon
  corner 13 dp when a user-selected squircle mask is active.
- Widgets render **transparent by default** on home and keyguard — content
  only, no card backgrounds or borders (weather widget and the lock-screen duo
  included). The background is the user's choice (§2 row 23): **soft scrim**
  (faint achromatic tint for busy wallpapers) or **solid card** (opaque
  surface + hairline). This settles the old Phase-4 scrim question — the user
  decides; we never force one. Per-widget overrides are a later candidate.
- Clock/calendar **style variants** are a customisation axis, curated
  **2 normal + 2 statement** per clock: digital — Hero · Mono (normal),
  **Halo** (outlined digits) · **Plate** (corner-frame + badge) (statement);
  analog — Index · Numerals (normal), **Girih** (construction star) ·
  **Arc** (minute-sweep ring) (statement); 3 triple-calendar layouts
  (Rows · Columns · Lines); plus **three bundled typefaces** (Sans / Serif /
  Mono — OFL-licensed, shipped in the APK, no web fonts) **and a user-font
  slot**: a personal .ttf/.otf read through SAF delegation (the same path as
  backups — zero permissions), copied app-private, applied to clock/date/
  drawer labels only, license responsibility staying with the user (row 28).
  Mock: the Clock Studio section of the full-tour preview; the Settings rows
  mirror it.
- Home: prominent clock, date/battery/network strip, weather + two compact
  widgets, one four-icon row, quiet All apps affordance, floating four-icon dock.
- Drawer: five columns by default (user-adjustable), monochrome search pill,
  original-color icons, A–Z index; labels remain monochrome.
- Dark and Light are the **same layout**, not separate themes. Only tokens
  invert; app-icon artwork remains unchanged between them.
- The notification-shade phone is a **platform boundary demonstration**, not a
  promise to theme SystemUI. Stock shade elements remain system-owned; only the
  Tauncher `TileService` battery tile carries our outlined monochrome identity.

---

## 12. Gap-closure plan — "no gaps" (2026-12-04)

The six gaps named in the pre-build review. Each has a mechanism, an
acceptance bar, and a home phase — every one becomes a checklist line a
future release tag must satisfy. Nothing here is aspirational.

### G1 · "Lightweight" must be measured, not claimed — CI-enforced budgets
- **Budgets:** release APK ≤ 12 MB (vector-only, R8 full mode, no bitmaps) ·
  cold start p50 ≤ 500 ms on the API 34 emulator (`androidx.benchmark`
  macrobenchmark + baseline profiles) · home RSS ≤ 200 MB · drawer-swipe
  over-deadline frames ≤ 1%.
- **Mechanism:** macrobenchmark module from Phase 1; StrictMode
  `penaltyDeath` in debug builds; GitHub Actions job fails the build when the
  size budget breaks (Phase 5 checklist).
- **Acceptance:** CI green on every release tag; the numbers published in a
  README performance table.

### G2 · Accessibility — a definition-of-done per screen
- Semantics from day one (icon cells, roles, labels); touch targets ≥ 48dp;
  reduce-motion ⇒ every motion token 0 (the motion system already enforces it).
- **Checks:** a 10-step TalkBack smoke script per release (home → drawer →
  open → settings → shelf); layout screenshots at 100/150/200% font scale —
  clock, date line, drawer labels must not clip; token contrast re-verified
  ≥ WCAG AA whenever tokens change (ink-on-surface already ≈ 16–19:1).
- **Acceptance:** smoke passes; no clipping at 200%; UIAutomator semantic dump
  shows no null contentDescription on interactive cells.

### G3 · Icon coverage — ecosystem first, drawing second
- **Standard `appfilter.xml` compatibility** (ReactList pipeline, Phase 3):
  community ADW/Nova-format packs load from day one → 1,000+ app coverage
  without us drawing a single icon. The biggest lever in the plan.
- Self-made top 60 installed apps × six redraw languages, original designs
  only — never trace trademarked artwork.
- **Contribution pipeline:** per-language SVG templates + `docs/icon-guide.md`
  + a sample PR; all assets committed in-repo (F-Droid-clean, no binary blobs).
- **Acceptance:** loader tested against two community appfilter formats;
  60 × 6 shipped in v0.1; the guide live in-repo.

### G4 · Tablets & folds — decided, not silently skipped
- **Phone-first at launch, WindowSizeClass-aware from day one** (cheap in
  Compose now, expensive to retrofit): compact/medium/expanded; home grid
  scales 4×5 → 6×7; drawer columns 4–7 (already designed); dock scales.
- v0.2: tablet QA on 600dp/800dp emulators. v0.3: foldables, hinge-aware via
  Jetpack WindowManager — deferred with a stated reason, not silence.
- **Acceptance:** no crash, no clipped layout on tablet emulators; grid
  presets render correctly at medium+.

### G5 · Pre-listing assets + weather data source — decided
- **Launcher icon:** hand-built SVG adaptive icon — girih-star foreground,
  achromatic background, Android 13+ monochrome layer — committed as source
  and exported at build time (no binary blobs, F-Droid-clean).
- **F-Droid metadata:** featureGraphic 1020×500 + icon 512×512 + per-device
  screenshots, source SVGs in-repo, fastlane-style directory; metadata prep
  starts at Phase 5 open (the merge-wait warning above already applies).
- **Weather: Open-Meteo** — free, no API key, CC-BY 4.0 (credits screen).
  Contract: fetched **only when a forecast widget is placed** (row 22);
  cached locally with an honest stale-state UI ("updated 42 min ago");
  refresh inside the ~30-minute platform budget, never background polling.
- **Acceptance:** icon + monochrome variant in the v0.1 APK; metadata passes
  F-Droid lint; the weather widget renders stale-state and works offline.

### G6 · Stability — hardening as engineering, not vibes
- **Calendar golden tests** (Phase 1): the verified vectors above are fixtures
  for the Hijri (Umm al-Qura) and Bangla (Bangla Academy) engines.
- Launch-intent hardening (vanished apps, multi-window); widget update paths
  try/catch + stale UI; crash triage without telemetry — "copy stack trace"
  to clipboard + GitHub issue template (zero-network, F-Droid style).
- **CI on every PR:** unit tests + lint + R8 release build; pre-release track
  via GitHub Releases before the F-Droid listing.
- **Acceptance:** golden tests green; R8 build passes a home → drawer → open
  smoke on API 34; zero ANRs on a 10-minute monkey run of the launcher
  activity.
