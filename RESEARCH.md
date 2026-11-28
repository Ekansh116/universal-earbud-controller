# Research & Architecture Notes (Non-Rooted Android)

This document tracks technical constraints, non-root implementation boundaries, audit findings, and observed Android audio/accessibility behaviors for **Universal Earbud Controller (UEC)**.

---

## 1. Operating Boundaries

UEC targets **ordinary, non-rooted Android devices** (`minSdk = 26`, `targetSdk = 36`) using standard Android APIs and user-granted permissions:

- **No root access**, unlocked bootloaders, Magisk, or LSPosed framework hooks.
- **No runtime ADB/Shizuku/shell input injection** required by the application.
- **No `INTERNET` permission**, telemetry, or cloud reporting; all processing, logs (`EventLogRepository`), and preferences (`SharedPreferences`) stay local on-device (`android:allowBackup="false"`).
- **Accessibility integration (`UecAccessibilityService`)**: Explicitly authorized by the user through standard Android Accessibility settings strictly for directional semantic scrolling (`AccessibilityNodeInfo`), touch swipe injection (`dispatchGesture`), global navigation (`GLOBAL_ACTION_BACK`), and foreground window package detection (`TYPE_WINDOW_STATE_CHANGED`). It does not inspect passwords or view text content.

---

## 2. Diagnostic Findings & Solutions Implemented

### 2.1 AVRCP Routing & Passive `MediaSession` Priority (Experimental Compatibility Modes)
- Android routes Bluetooth AVRCP media keys to whichever app's `MediaSession` holds active media playback priority. A passive `STATE_PAUSED` session rarely retains AVRCP priority once a user switches to non-media apps or after another media app plays.
- **Implemented workaround (Experimental):** `DiagnosticMediaService` exposes configurable `AudioCompatibilityMode` options (`OFF`, `AUDIO_FOCUS_ONLY`, `SILENT_AUDIO_TRACK_ONLY`, `COMBINED`), including an 8 kHz zero-sample PCM `AudioTrack` at `1.0f` gain monitored via `AudioPlaybackCallback` so media-button routing compatibility can be tuned per Android version and audio setup.
- *Limitation:* Experimental modes that claim playback priority (`COMBINED` or `AUDIO_FOCUS_ONLY`) can pause or interfere with background music/video playback.

### 2.2 Media Button `PendingIntent` & Receiver Delivery
- Using `PendingIntent.FLAG_IMMUTABLE` prevents the system from attaching `Intent.EXTRA_KEY_EVENT` on legacy `ACTION_MEDIA_BUTTON` deliveries. UEC configures `MediaSession.setMediaButtonBroadcastReceiver(ComponentName)` on Android 12+ (API 31+) and explicit mutable `PendingIntent` fallback on older APIs, backed by `DiagnosticMediaButtonReceiver`.

### 2.3 Mixed-Orientation Semantic Scrolling (`ScrollActionMatcher`)
- Relying on generic `ACTION_SCROLL_FORWARD` / `ACTION_SCROLL_BACKWARD` ranked solely by bounding-box area can cause vertical scroll commands (`Scroll Down` / `Scroll Up`) to trigger sideways scrolls on screens containing large horizontal pagers (`ViewPager2`, `HorizontalPager`).
- `ScrollActionMatcher` rejects generic forward/backward actions across mismatched axes (checking explicit directional actions and `CollectionInfo` single-row/single-column metadata) and prioritizes exact directional actions (`ACTION_SCROLL_DOWN`/`UP`/`LEFT`/`RIGHT`) over generic fallbacks before comparing bounds area.

### 2.4 Phone Volume Buttons vs. Earbud Events
- Physical device volume keys route through `AudioManager` and the foreground `Activity` window (`MainActivity.dispatchKeyEvent`), not `MediaSession.Callback.onMediaButtonEvent`, so background volume remapping is outside UEC's non-root `MediaSession` input channel.

---

## 3. Bluetooth Stack & Hardware Realities

- Consumer Bluetooth earbuds typically interpret capacitive touch taps and holds on the earbud MCU before sending standardized profile commands:
  - **AVRCP / LE Audio MCS**: Delivered to Android as `KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`, `KEYCODE_MEDIA_PLAY_PAUSE`, `KEYCODE_MEDIA_PLAY`, `KEYCODE_MEDIA_PAUSE`, etc.
  - **HFP**: `KEYCODE_HEADSETHOOK` or vendor-specific AT broadcasts (`HfpVendorEventReceiver`).
- **Hardware limitation:** Standard AVRCP commands do not reliably distinguish left vs. right earbud physical origin, and firmware-local gestures (e.g., ANC or voice assistant triggers handled on the buds) never emit AVRCP key events to Android.
- **Read-only BLE GATT (`BleGattDiscoveryManager`):** Connects over `TRANSPORT_LE`, discovers services/characteristics, reads readable characteristics, and allows user-initiated CCCD (`0x2902`) notification subscriptions without blind characteristic writes.

---

## 4. Implementation Status Matrix

| Capability | Status | Notes |
|---|---|---|
| MediaSession + `DiagnosticMediaButtonReceiver` capture | Implemented | Captures AVRCP media keys & transport callbacks |
| `InputNormalizer` & `GestureMappingEngine` | Implemented | Single-press `ACTION_DOWN` filter, `120ms` debounce, `[UEC_TRACE][id=...]` logging |
| Persisted `MappingRepository` (`SharedPreferences`) | Implemented | Synchronized read/write & synchronous commit across restarts |
| Semantic scrolling & `dispatchGesture` swipes | Implemented | `UecAccessibilityService`, `ScrollActionMatcher`, `GestureExecutor` |
| Audio Compatibility Modes (`Silent Track` / `Combined` / `Focus` / `Passive`) | Experimental | Audio routing workarounds for Android AVRCP priority; compatibility varies by OEM/app |
| HFP Vendor AT & Read-Only BLE GATT Inspection | Experimental / Diagnostic | Observational discovery only; no vendor protocol reverse-engineering baked in |
| Per-app control profiles & extended multi-tap firmware patterns | Planned | Tracked on [README.md](README.md) roadmap |

---

## 5. Compatibility Notes

Compatibility and input behavior depend heavily on Android OS version, OEM Bluetooth stack, earbud firmware mappings, and foreground app accessibility support. Refer to [HARDWARE_TESTING.md](HARDWARE_TESTING.md) to validate behavior on specific phone and earbud hardware combinations.
