# ALAWNI EDGE – العوني إيدج

A native Kotlin & Jetpack Compose floating edge sidebar application engineered for low memory overhead, minimal battery impact, smooth gesture control, and full bilingual (Arabic RTL / English LTR) support on Android 8.0+ (API 26+) through Android 15+.

## Key Features

- **Lightweight Edge Handle (`EdgeHandleView`)**: Custom `Canvas`-drawn edge pill, slim capsule, or tab placed on the left or right edge with configurable vertical position, size, color, opacity, temporary hide, and Android 10+ `systemGestureExclusionRects` support. Keeps zero Compose runtime alive while idle.
- **Ephemeral Edge Panel (`EdgeWindowController` + `EdgePanelOverlayContent`)**: Attaches a lifecycle-managed Compose overlay only when opened and destroys it + trims the `LruCache` icon cache on close. Supports 7 independent sections:
  1. **Apps** (PackageManager `<queries>` discovery, search, folders, hide/show, custom order)
  2. **Recent** (local launch timestamps—no intrusive usage access required)
  3. **Favorites** (per-profile favorites + local launch frequency)
  4. **Tools** (Flashlight via `CameraManager`, Calculator + inline mini-calculator, Camera, Voice Recorder, MediaProjection Screenshot, Quick Timer, Quick Notes, Volume/Wi-Fi/Bluetooth/System Settings)
  5. **Contacts** (runtime-gated `READ_CONTACTS` picker + official `ACTION_DIAL` & `ACTION_SENDTO` intents)
  6. **Clipboard** (privacy-first manual capture only—respects `EXTRA_IS_SENSITIVE` on Android 13+, pin/search/clear)
  7. **Shortcuts** (App, Website URL, Deep Link, System Setting with `PackageManager.resolveActivity` validation)
- **5 Smart Profiles**: Personal, Work, Gaming, Social, and Study—each persisting its own enabled sections, tools, favorites, folders, panel width, columns, and accent color in Room.
- **Gesture Engine**: Configurable actions for Swipe In, Swipe Out, Tap, Long Press, Double Tap, Swipe Down, and Swipe Up strictly inside app-owned overlay windows.
- **100% Local & Private**: Zero `INTERNET` permission, no accounts, no analytics, no ads, and no background clipboard polling.

## Performance & Battery Design (Target: MT6765 / 720×1504 / Android 12+)

- **Idle View Separation**: Idle handle uses a single `android.view.View` (`EdgeHandleView`), avoiding a persistent `ComposeView` tree in background memory.
- **Bounded Lazy Icon Cache**: `IconMemoryCache` (`LruCache`, max 4 MB, 96px scaled bitmaps) loads icons on demand as items scroll into view and trims/evicts when the panel closes or `onTrimMemory` triggers.
- **Zero Polling / Zero Idle Loops**: No repeating background timers, no continuous clipboard listeners, and no infinite animation loops. Countdown timer coroutines run only while actively counting down.

## Declared Permissions & Rationale

| Permission | Purpose |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Displays the floating Edge Handle and Edge Panel over other apps. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the user-activated Edge Handle service reliable on Android 12–15+. |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Used briefly only during user-approved screenshot capture (`ScreenshotService`). |
| `POST_NOTIFICATIONS` | Shows the quiet ongoing notification with Hide and Stop controls on Android 13+. |
| `RECEIVE_BOOT_COMPLETED` | Restores the Edge Handle after reboot only when enabled by the user. |
| `READ_CONTACTS` | Optional; requested at runtime only when adding quick contact shortcuts. |
| `VIBRATE` | Optional subtle haptic feedback for edge gestures. |

## Architecture

- `domain/model`: Immutable settings, profile, app, tool, clipboard, contact, and shortcut models.
- `data/local`: Room (`AlawniDatabase`, entities, DAOs), DataStore (`SettingsDataStore`), and `IconMemoryCache`.
- `data/repository`: `AppDiscoveryRepository`, `ProfileRepository`, `ClipboardRepository`, `ContactsRepository`, `ShortcutRepository`, `ToolsExecutor`.
- `service`: `EdgeOverlayService`, `EdgeWindowController`, `EdgeHandleView`, `EdgeGestureDetector`, `OverlayLifecycleOwner`, `ScreenshotCaptureActivity`, `ScreenshotService`, `BootCompletedReceiver`.
- `ui`: Material 3 theme, adaptive `AlawniAppShell`, `MainViewModel`, and all 13 screens.

## Building & Testing

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

GitHub Actions workflow is configured at `.github/workflows/android.yml` to run tests, lint, and produce downloadable Debug (and signed Release when secrets are provided) APK artifacts.
