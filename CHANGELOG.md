# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

#### Architecture Modernization (Phase 1)
- Core infrastructure under `app/src/main/java/org/avmedia/gshockGoogleSync/core/`:
  - `WatchEventBus` (`callbackFlow` adapter over `ProgressEvents`) for lifecycle-safe, testable event observation.
  - `UiEffect` and `SnackbarController` for decoupled one-shot UI messages.
  - `AppStateHolder` for centralized navigation/connection state.
- Unit test coverage under `app/src/test/java/org/avmedia/gshockGoogleSync/`:
  - `AppStateHolderTest`, `SnackbarControllerTest`, `PreConnectionFormatterTest`, `SettingsParserTest`, and `WatchArtMapperTest` (22/22 unit tests passing).

#### Material 3 UI Overhaul (Phase 2)
- Hybrid Material 3 Expressive + G-Shock Hero Telemetry design system:
  - Added `Spacing` and `SemanticColors` tokens; refined `Color` (Carbon & Cobalt fallback palette with `surfaceContainer*` tokens + Material You dynamic color on Android 12+), `Shape`, `Type` (tabular numeric styles for clocks, timers, alarms, and telemetry), and `Theme`.
- New shared UI primitives under `ui/common/`:
  - `AppHeroCard`, `SegmentedOptionRow`, `ValueChip`, and `WatchArtMapper`.
  - Modernized `AppCard`, `AppButton` (`Primary`/`Tonal`/`Outlined` styles + optional icon), `ButtonsRow` (sticky footer with divider), `ScreenTitle` (with optional `subtitle` and `trailing`), `AppText`, `InfoButton`, and `AppSnackbar`.
- Redesigned navigation shell and all 6 screens:
  - **Navigation & Permissions:** Non-truncated bottom navigation labels (`alwaysShowLabel = true`, `Icons.AutoMirrored.Rounded.EventNote`), smooth fade transitions, and an inline `PermissionGateScreen` with `ON_RESUME` re-checking.
  - **Pre-Connection:** Clean `WatchShowcase` with tonal halo and non-overlapping `GuidePill` hints, conditional `PairedWatchesCard` (hidden when empty), and full-width `+ Add Watch` button.
  - **Time:** Signature Hero Telemetry card with watch artwork thumbnail, brand/model header, `Connected` indicator, voice command trigger + feedback chip, pure Compose Canvas battery capsule, temperature readout, full-width Home Time pill, tabular digital clock, and rounded timer dialog.
  - **Alarms:** Distinct active/muted alarm cards, full-width `Signal (chime)` card, rounded picker dialog, and sticky `Send to Phone` / `Send to Watch` footer.
  - **Events:** Active-slot badge (`X / 5 active`), `Calendar | Manual` segmented control, icon-annotated reminder rows with italic empty-slot placeholders, and sticky `Send to Watch Reminders` footer.
  - **Actions:** Direct spaced layout with `40.dp` tonal icon badges, `PhotoView` segmented camera selector, uppercase `EMERGENCY ACTIONS` header, and tappable `ValueChip` for emergency phone number.
  - **Settings:** Segmented controls (`12h/24h`, `MM:DD/DD:MM`, illumination period, font), switches replacing checkboxes, `ValueChip` pickers (`30 m`, `0 ms`), rounded language dropdown, and sticky `Auto-Fill` / `Send to Watch` footer with leading info button.

#### Non-Intrusive Loading & Sync UX
- Added `SyncProgressBar`: reserved `3.dp` animated linear progress indicator directly beneath `ScreenTitle` across all screens with zero layout shift.
- Added `BusyLockContainer`: softly dims screen controls (`50%` alpha) and intercepts pointer input during active watch reads/writes without modal overlays.
- Added inline `isLoading` spinner and disabled state on `AppButton` / `ButtonData` to prevent duplicate BLE writes.
- Added `ensureMinBusyDuration` (`core/ui/BusyTiming.kt`) so non-suspending, fire-and-forget `GShockAPI` BLE writes (`setSettings`, `setAlarms`, `setEvents`, `setTimer`) keep the linear indicator and locked controls visible during transmission.
- Added contextual status subtitles (`"Syncing …"`, `"Sending …"`, `"Connecting to watch…"`, `"Pairing watch…"`) and race-safe sequence counters across all ViewModels.

### Changed
- Refactored all 6 ViewModels and screens (**Pre-Connection**, **Time**, **Alarms**, **Events**, **Actions**, **Settings**) to MVI/UDF with `@Immutable` UI states, sealed intents/actions, `Channel`-backed effects, and stateless hoisted `*Screen` composables.
- Migrated `parseSettingsFromJson` to `Gson` `JsonParser` so pure JVM unit tests run without Android `org.json` stubs.
- Removed redundant nested themes and fixed `LaunchedEffect(System.currentTimeMillis())` → `LaunchedEffect(Unit)` in `GShockApplication.kt`.
- Updated deprecated Material icons to `Icons.AutoMirrored.Rounded.*` variants in `BottomNavigationItem.kt` and `WatchImageWithOverlay.kt`.

### Fixed
- Skipped redundant self-triggered BLE re-reads after tapping **Send to Watch** in `SettingsViewModel`, `AlarmViewModel`, `EventViewModel`, and `TimeViewModel` (timer) while preserving refreshes from voice commands and reconnects.
- Switched `SettingsViewModel.initializeSettings()` to `current.copy(...)` so controls never reset to default values during external refreshes.
- Fixed active paired watch row showing `"No Watch"` when CDM/per-address device names are blank by falling back to `LastDeviceName`.
- Normalized legacy `\n` line breaks inside `AppButton` so button labels (`Send to Watch`, `Send to Phone`, `Send to Watch Reminders`) no longer truncate with ellipsis.
- Moved **Home Time** to its own full-width telemetry pill in `WatchNameView` to prevent city-name truncation (e.g., `"CALCU..."` → `"CALCUTTA"`).
- Fixed `InfoButton` horizontal alignment next to wrapped labels in `TimeAdjustment` and removed the trailing colon from the `EMERGENCY ACTIONS` header.
- Removed accessibility-breaking font-scale division hack from `AppText` and fixed double-click handling in `InfoButton`.
- Prevented `Snackbar` from colliding with the bottom navigation bar (`bottom = 92.dp`).
