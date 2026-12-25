# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

#### Merged Upstream `v42.9.49` Architecture & Features
- Adopted upstream multi-module structure (`:app`, `:ui-common`, `:h5600-support`) and `GShockAPI 2.0.9`.
- Preserved upstream session & state architecture: `SessionManager`, derived `AppScreenState`, `ChangeTracker` (`isModified`), and `HomeSnapshotStore`.
- Preserved upstream features and screens: `Plugins` (`PluginHub`, `PluginActionRows`), `Health` tab, `SmartAlarm`, `AboutScreen`, `AppLogScreen`, `PhoneNotificationsCard`, `NotificationAccessBanner`, `WatchHealthLinks`, `Tide`, `WorkoutSettings`, `NotificationSettings`, and `WatchFace`.
- Preserved handle-based `ProgressEvents.subscribe(...)` cleanup, optional `RECORD_AUDIO` handling, instant Actions scratchpad saving, and the full upstream test suite.
- Added `WatchImagesTest` covering `watchImageResId` (including `DW-H5600`, `OCW-S400`, `ABL-100WE`, `GA-B2100`, `GW-B5600`, `DW-B5600`, `ECB-30`), `isAlwaysConnectedWatch`, and `formatWatchModelTitle`.

#### Material 3 Expressive UI Overhaul (ported onto `:ui-common` and `:app`)
- Carbon & Cobalt fallback palette with `surfaceContainer*` tokens + Material You dynamic color on Android 12+, `Spacing` and `SemanticColors` tokens, and tabular numeric typography for clocks, timers, alarms, and telemetry.
- New/modernized `:ui-common` components: `AppHeroCard`, `SegmentedOptionRow`, `ValueChip`, `SyncProgressBar`, `BusyLockContainer`, `ScreenTitle` (with optional `subtitle` and `trailing`), `AppCard`, `AppButton` (`Primary`/`Tonal`/`Outlined` styles, inline `isLoading` spinner, `\n`-normalized single-line labels), `ButtonsRow` (sticky footer with divider and `leadingContent`), `InfoButton` (M3 rounded `AlertDialog`), `AppText`, and `AppSubScreen`.
- Modernized navigation shell and all core screens:
  - **Navigation & Permissions:** Non-truncated bottom navigation labels (`alwaysShowLabel = true`, rounded icons), smooth fade transitions, `AppSnackbar` lifted above bottom bar (`bottom = 92.dp`), and inline `PermissionGateScreen` with `ON_RESUME` re-checking.
  - **Pre-Connection:** `WatchShowcase` with tonal halo and `GuidePill` hints, modernized `PairedDeviceList` (preserving `PAIRED_DEVICES_TAG`, always-connected switch, and remove semantics), and full-width `+ Add Watch` button.
  - **Time:** Hero telemetry card with watch artwork thumbnail, brand/model header, connection/snapshot status badge, voice command trigger, pure Compose Canvas battery capsule, temperature readout, full-width Home Time pill, tabular digital clock, and rounded timer dialog.
  - **Alarms:** Distinct active/muted alarm cards, full-width `Signal (chime)` card, `SmartAlarmSection`, and sticky `Send to Phone` / `Send to Watch` footer.
  - **Events:** Active-slot badge (`X / 5 active`), `Calendar | Manual` segmented control, reminder rows with italic empty-slot placeholders, and sticky `Send to Watch Reminders` footer.
  - **Actions:** Spaced layout with `40.dp` tonal icon badges, `PhotoView` segmented camera selector, uppercase `EMERGENCY ACTIONS` header, tappable `ValueChip` for emergency phone number, and preserved `onConfigure` plugin action rows.
  - **Settings:** Segmented controls (`12h/24h`, `MM:DD/DD:MM`, illumination period, font), switches replacing checkboxes, `ValueChip` pickers (`30 m`, `0 ms`), rounded language dropdown, preserved `WatchHealthLinks` / `PhoneNotificationsCard` / `SettingsBottomLinks`, and sticky `Auto-Fill` / `Send to Watch` footer with leading info button.

#### Non-Intrusive Loading & Sync UX
- Reserved `3.dp` animated `SyncProgressBar` directly beneath `ScreenTitle` across core screens with zero layout shift (no skeleton cards or modal overlays).
- `BusyLockContainer` softly dims screen controls (`50%` alpha) and intercepts pointer input during active watch reads/writes.
- `ensureMinBusyDuration` (`core/ui/BusyTiming.kt`) keeps visual feedback visible during fire-and-forget `GShockAPI` BLE writes (`setSettings`, `setAlarms`, `setEvents`, `setTimer`).
- Contextual status subtitles (`"Syncing …"`, `"Sending …"`, `"Applying recommended settings…"`, `"Connecting to watch…"`, `"Pairing watch…"`) and race-safe load sequence counters in core ViewModels.

### Fixed
- Skipped redundant self-triggered BLE re-reads after tapping **Send to Watch** in `SettingsViewModel` and `EventViewModel`.
- Preserved existing Settings values during refreshes (`seedMissingDefaults()` + immutable `.copy(...)` parsing in `fromJson`) instead of wiping controls back to defaults.
- Fixed active paired watch row showing `"No Watch"` when CDM/per-address device names are blank by falling back to `LastDeviceName`.
- Normalized legacy `\n` line breaks inside `AppButton` so button labels no longer truncate with ellipsis.
- Moved **Home Time** to its own full-width telemetry pill in `WatchNameView` to prevent city-name truncation.
- Aligned `InfoButton` horizontally next to wrapped labels in `TimeAdjustment` and `FineAdjustmentRow`, and removed the trailing colon from `EMERGENCY ACTIONS`.
