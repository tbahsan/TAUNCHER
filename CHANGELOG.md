# Changelog

All notable changes to this project will be documented in this file.

## [0.6.2] — Phase 3: Retention

### Added
- Configurable gestures: `SwipeDownAction.NONE`, `DoubleTapAction` + `NOTIFICATION_SHADE` / `DRAWER_SEARCH`, and `IconSwipeAction` (`NONE` / `POPUP` / `APP_INFO`) on dock and home-grid icons.
- Ranked instant local search (`SearchLogic`) with recent search chips (deduped, capped at 8, clearable), keyboard `imePadding()` for bottom search placement, and keyboard dismiss on scroll/close.
- Custom web shortcuts (`WebShortcut`) with Customize Studio **Links** tab (filter, add, edit, delete, URL validation, plain-language disclosure) and drawer search action pills launching `ACTION_VIEW` on explicit tap only.
- Smart organization: per-app category overrides via context popover, non-empty category chips (`SmartOrganization`), opt-in grouped category drawer view, and Settings PIN-gated hidden-apps list with Unhide / Unhide all.
- JVM golden tests: `SearchLogicTest`, `WebShortcutTest`, plus expanded `BackupCodecTest` and `HomeOrderLogicTest`.
- Phase 4 schema groundwork: `oneHandedMode` and `controlCenterContrastMode` settings persisted and backed up (default `false`; UI wiring lands in `v0.7.0`).

### Fixed
- Repaired corrupted `LauncherSettings.kt`, missing DataStore keys in `HomeLayoutRepository.kt`, misplaced keys in `SettingsRepository.kt`, missing `BackupCodec.kt` fields, and `.gitignore` regressions.

### Security
- Offline-first, zero tracking, zero new permissions added.
- Maintains backward-compatible `taunch/1` JSON backup format.
