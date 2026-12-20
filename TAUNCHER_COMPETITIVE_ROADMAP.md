# Tauncher Competitive Feature Roadmap — v0.8.0

> **Status key:** ✅ Shipped · ⚠️ Partial · 🔄 Planned
>
> This document reflects the **actual source tree** at v0.8.0. The v0.8.0 release itself
> only bumps the version (`0.8.0` / versionCode `16`) and corrects documentation — the
> shipped feature set is identical to v0.7.1.

---

## Tier overview

| Tier | Focus | Shipped state at v0.8.0 |
|---|---|---|
| **Tier 1** | Parity — core features all launchers have | Mostly shipped (1 partial) |
| **Tier 2** | Differentiation — where Tauncher can excel | 5 shipped, 2 planned, 1 partial (status strip) |
| **Tier 3** | Moat & distribution — niche + distribution | 2 shipped, 2 partial/core, 4 planned |

---

## Tier 1 — Universal core features

| # | Feature | Status | What exists / what's left |
|---|---|---|---|
| 1 | **Instant Search** | ✅ Shipped | Ranked drawer search (recency/usage), recent searches management, web shortcuts + management, quick actions, auto-focus |
| 2 | **Customizable Gestures** | ✅ Shipped | Swipe-down action, double-tap home action, per-icon swipe action; empty-home swipe directions planned |
| 3 | **Icon Pack & Icon System** | ✅ Shipped | Standalone Girih icon pack, 5 shapes / 3 sizes, universal icons, third-party pack resolution; per-pack normalization, per-app override and themed icons planned |
| 4 | **Widget System** | ✅ Shipped | Built-in widgets (clock, calendar, prayer/qibla, battery, etc.), widget stacks (≤4/slot), per-widget backgrounds, drag & resize |
| 5 | **Smart Organization** | ✅ Shipped | Auto-categorization and priority-based ordering; drawer folders and "Most used" sort planned |
| 6 | **Drawer Organization** | ⚠️ Partial | Hidden apps + PIN, A–Z / Recent sort, A–Z rail, category groups, drawer layout controls; user-defined drawer folders planned |

### Competitor comparison (Tier 1)

| Feature | Tauncher | Nova | Lawnchair | Niagara |
|---|---|---|---|---|
| Instant Search | ✅ | ✅ | ✅ | ✅ |
| Gestures | ✅ | ✅ | ✅ | ✅ |
| Icon Packs | ✅ | ✅ | ✅ | ✅ |
| Widgets | ✅ | ✅ | ✅ | ✅ |
| Organization | ⚠️ Partial | ✅ | ✅ | ✅ |

---

## Tier 2 — Differentiation features

| # | Feature | Status | What exists / what's left |
|---|---|---|---|
| 1 | **Material You Integration** | ✅ Shipped | Opt-in accent palette derived from wallpaper colors; recompute on wallpaper change to verify |
| 2 | **Suggestions System** | 🔄 Planned | Local-only launch counter, 7×24 buckets, 14-day half-life decay — not implemented |
| 3 | **At-a-Glance Strip** | ⚠️ Partial | Status strip (clock, SIM, network speed) shipped; composed At-a-Glance rows (date, agenda, battery, weather) planned |
| 4 | **Foldable / Tablet Support** | 🔄 Planned | Hinge-aware / per-width-class layouts — not implemented (only general tablet QA notes) |
| 5 | **CC Contrast Control** | ✅ Shipped | Control-center contrast mode setting |
| 6 | **Widget Drag & Resize** | ✅ Shipped | Drag widgets on home and resize via edge handles |
| 7 | **Settings UI Expansion** | ✅ Shipped | Grouped settings categories |
| 8 | **Customize Studio Live Preview** | ✅ Shipped | Live theme/icon preview before applying |

### Competitor comparison (Tier 2)

| Feature | Tauncher | Nova | Lawnchair | Niagara |
|---|---|---|---|---|
| Material You | ✅ | ⚠️ Partial | ⚠️ Limited | ⚠️ Basic |
| Suggestions | 🔄 Planned | ⚠️ Limited | ⚠️ Basic | ⚠️ Limited |
| At-a-Glance Strip | ⚠️ Partial | ⚠️ Basic | ⚠️ Limited | ⚠️ Basic |
| Foldable/Tablet | 🔄 Planned | ⚠️ Partial | ⚠️ Limited | ⚠️ Basic |
| CC Contrast | ✅ | ⚠️ Limited | ⚠️ Basic | ⚠️ Basic |
| Widget Resize | ✅ | ⚠️ Limited | ⚠️ Basic | ⚠️ Basic |
| Settings UI | ✅ | ⚠️ Standard | ⚠️ Standard | ⚠️ Standard |
| Live Preview | ✅ | ⚠️ Basic | ⚠️ Limited | ⚠️ Basic |

---

## Tier 3 — Moat & distribution

| # | Feature | Status | What exists / what's left |
|---|---|---|---|
| 1 | **Prayer / Hijri Calendar** | ✅ Core shipped | Prayer times, Hijri and Bangla calendars, triple-calendar widget, qibla widget; Ramadan mode, Hijri event markers, next-prayer countdown planned |
| 2 | **Calculator Engine** | 🔄 Planned | Inline expression parser in search — not implemented |
| 3 | **Unit Converter** | 🔄 Planned | Inline natural-language unit conversion — not implemented |
| 4 | **Settings Search** | 🔄 Planned | Jump-to-setting search — not implemented |
| 5 | **Multi-language Support** | ⚠️ Partial | 5 locales: `en`, `bn`, `ar`, `in`, `es` |
| 6 | **Google Play Distribution** | 🔄 Planned | fastlane Play assets prepared; store listing not published |
| 7 | **F-Droid Distribution** | ✅ Available | Per project README, distributed via GitHub + F-Droid |
| 8 | **Privacy-first** | ✅ Shipped | Near-zero permissions; `INTERNET` only used by optional weather widgets; no analytics |

### Competitor comparison (Tier 3)

| Feature | Tauncher | Nova | Lawnchair | Niagara |
|---|---|---|---|---|
| Prayer/Hijri | ✅ (core) | ❌ No | ❌ No | ❌ No |
| Calculator | 🔄 Planned | ✅ Yes | ❌ No | ❌ No |
| Unit Converter | 🔄 Planned | ❌ No | ❌ No | ❌ No |
| Settings Search | 🔄 Planned | ⚠️ Limited | ⚠️ Basic | ⚠️ Basic |
| Multi-language | ⚠️ Partial | ✅ Yes | ✅ Yes | ✅ Yes |
| Google Play | 🔄 Planned | ✅ Yes | ❌ No | ❌ No |
| F-Droid | ✅ Yes | ✅ Yes | ✅ Yes | ❌ No |
| Privacy-first | ✅ Yes | ✅ Yes | ✅ Yes | ✅ Yes |

---

## Version history & feature completion

| Version | Focus | Tier 1 | Tier 2 (shipped) | Tier 3 (shipped) |
|---|---|---|---|---|
| **v0.6.2** | Base release | Core shipped | Material You | Prayer/Hijri core |
| **v0.7.0** | Phase 4 | Core shipped | + Widget resize, CC contrast, live preview | Prayer/Hijri core |
| **v0.7.1** | Phase 4 management + fixes | + web shortcuts management, icon swipe actions, recent searches | Same as v0.7.0 | Same as v0.7.0 |
| **v0.8.0** | Version bump + docs correction | Same as v0.7.1 | Same as v0.7.1 | Same as v0.7.1 |

**Tier 1:** 5 shipped, 1 partial (Drawer Organization).
**Tier 2:** 5 shipped (Material You, CC Contrast, Widget Drag & Resize, Settings UI, Live Preview), 1 partial (At-a-Glance / status strip), 2 planned (Suggestions, Foldable/Tablet).
**Tier 3:** 2 shipped (Privacy-first, F-Droid), 2 partial/core (Prayer/Hijri core, Multi-language), 4 planned (Calculator, Unit Converter, Settings Search, Google Play).

---

## Key differentiators

| Advantage | Description |
|---|---|
| **Monochrome Geometry** | Unique Islamic-inspired geometric aesthetic |
| **Girih Patterns** | Geometric icon pack that also works in other launchers |
| **Gesture customization** | Swipe-down, double-tap and per-icon swipe actions |
| **Near-zero permissions** | Offline-first; no analytics; `INTERNET` limited to optional weather widgets |
| **Live preview** | Real-time customization preview in Customize Studio |
| **Offline calendars** | Hand-rolled Gregorian, Hijri and Bangla calendar engines with prayer widgets |

---

## Planned work (post-v0.8.0)

| Feature | Tier | Priority |
|---|---|---|
| Local-only Suggestions (`score()` + golden tests) | 2 | High |
| Inline Calculator & Unit Converter in search | 1 / 3 | High |
| Settings Search | 3 | Medium |
| Per-pack icon normalization, per-app override, themed icons | 1 | Medium |
| Drawer folders + "Most used" sort | 1 | Medium |
| At-a-Glance strip composition | 2 | Medium |
| Foldable/tablet hinge-aware layouts | 2 | Medium |
| Ramadan mode, Hijri event markers, prayer countdown | 3 | Medium |
| Google Play store listing / privacy policy page | 3 | Low |

---

*Last updated: December 2026*
*Version: v0.8.0*
*Status: matches source tree — see status key above*
