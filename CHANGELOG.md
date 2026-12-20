# Changelog

All notable changes to Tauncher will be documented in this file.

## [v0.8.0] - 2026-12-21

### Release Maintenance
- **Version bump** — `versionName` is now `0.8.0` and `versionCode` is `16` for both
  the launcher and the icon pack (previously `0.7.1` / `15` on the published `main` branch).
- **Documentation corrected** — README, changelog, version notes and the competitive
  roadmap now match the actual source: shipped, partial and planned features are
  listed separately instead of overstating tier completion.
- **No runtime feature changes** — the feature set is the same as v0.7.1.

## [v0.7.1] - 2026-12-21

### Features
- **Web Shortcuts Management** — add, edit and remove web shortcuts in Settings;
  persisted and synced to the home layout, with URL validation.
- **Icon Swipe Action Customization** — configure swipe-down action per icon
  (None, Quick menu, App info).
- **Recent Searches Management** — clear recent search history with one click.

### Manual Bug Fixes
- Removed duplicate `clearRecentSearches()` definition in `LauncherViewModel`.
- Removed redundant `@LaunchedEffect(webShortcuts)` block.
- Added missing `IconSwipeAction` import in `CustomizeStudioSheet`.
- Restored shortcuts studio tab visibility.

## [v0.7.0] - 2026-12-20

### Features Restored (Phase 4)
- **Web Shortcuts Management**
  - Add, edit, and remove web shortcuts in Settings
  - Web shortcuts are persisted and synced to the home layout
  - Uses `ShortcutsStudioTab` component for easy management
  - Validates URL format before adding
  
- **Icon Swipe Action Customization**
  - Configure swipe-down actions in Settings: None, Quick menu, or App info
  - Toggle icon swipe action preferences via Settings
  - Persistent settings saved to DataStore

- **Recent Searches Management**
  - Clear all recent search history with one click
  - "Clear" button added to Recent searches section in Settings

### Technical Details
- Added `webShortcuts` state in `MainActivity`
- Implemented web shortcuts callbacks in `LauncherViewModel`
  - `addWebShortcut(name: String, url: String)`
  - `updateWebShortcut(id: String, name: String, url: String)`
  - `removeWebShortcut(id: String)`
  - `clearRecentSearches()`
  - `setIconSwipeAction(iconSwipeAction: IconSwipeAction)`
- Updated `SettingsSheet` with new sections for web shortcuts, recent searches, and icon swipe action
- Added string resources:
  - `settings_shortcuts_title` = "Web Shortcuts"
  - `settings_recent_searches` = "Recent searches"
  - `recent_searches_clear` = "Clear"
  - `settings_swipe_down` = "Swipe-down action"

### Known Issues
- None at this time

## [v0.6.2] - Previous Release

### Features
- Monochrome Geometry theming engine
- Customize Studio UI
- Home folders
- Long-press context menus
- App Shortcuts
- Notification badges
- Double-tap lock service
- Clock/calendar/prayer widgets
- SAF backup/restore
- Smart category organization
- Hidden apps management
- 5 language locales
- 16-motif girih icon pack

---

[v0.6.2]: https://github.com/tbahsan/TAUNCHER/compare/v0.6.1...v0.6.2
