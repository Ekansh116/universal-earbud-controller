# Universal Earbud Controller (UEC)

**Turn your Bluetooth earbuds into an input device for Android.**

Universal Earbud Controller is an experimental Android application exploring configurable earbud touch controls beyond traditional media playback.

The goal is to let users interact with their Android devices through earbud inputs, including vertical scrolling, horizontal swipe gestures, and navigation actions — without root access.

## Why UEC?

Most Bluetooth earbuds offer touch controls for music playback, volume, and calls. UEC explores another possibility: using those inputs to interact with the Android interface itself.

## Current capabilities

- Configurable input-to-action mappings (`Scroll Up`, `Scroll Down`, `Swipe Left`, `Swipe Right`, `Back`, `Disabled`)
- Earbud input detection and normalization (`MediaSession` / AVRCP key events with single-press qualification and deduplication)
- Semantic scrolling (`AccessibilityNodeInfo` directional container matching)
- Gesture execution (`AccessibilityService.dispatchGesture` directional swipes)
- Android accessibility integration (`UecAccessibilityService`)
- Bluetooth audio route monitoring, read-only BLE GATT inspection, and pipeline diagnostic logging

## Technical overview

UEC is built for Android using Kotlin and Jetpack Compose (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`).

The application explores several components:

- **Input normalization (`InputNormalizer`):** Converts incoming input events into consistent normalized triggers with debouncing.
- **Mapping system (`MappingRepository`, `GestureMappingEngine`):** Associates detected inputs with persisted, user-configured actions.
- **Semantic scroll execution (`SemanticScrollExecutor`, `ScrollActionMatcher`):** Matches scroll directions to compatible scrollable containers before falling back to swipe gestures.
- **Gesture execution (`GestureExecutor`, `AccessibilityActionExecutor`):** Executes cross-app swipe gestures and global navigation actions.
- **Accessibility integration (`UecAccessibilityService`):** Uses standard user-enabled Android accessibility capabilities without root access.
- **Diagnostics (`DiagnosticMediaService`, `EventLogRepository`):** Provides real-time pipeline tracing, audio routing compatibility modes, and exportable diagnostic reports.

For earlier Milestone 1 baseline research and non-accessibility capture notes, see [RESEARCH.md](RESEARCH.md) and [HARDWARE_TESTING.md](HARDWARE_TESTING.md).

## Project status

**Early development — experimental**

UEC is actively being developed. Compatibility and available functionality vary depending on earbud firmware, Android version, audio routing behavior, and target application.

## Requirements

- Android device running Android 8.0 (API 26) or newer (no root required)
- Bluetooth earbuds (supporting AVRCP media button / transport controls)
- Android Accessibility Service permission enabled for scrolling, swipes, and navigation actions
- Standard Bluetooth Connect and Notifications runtime permissions (optional for paired device inspection and foreground service status)

## Getting started

1. Clone this repository.
2. Open the project in Android Studio (JDK 17+).
3. Allow Gradle to synchronize.
4. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
5. Install the debug APK onto your Android device and grant Accessibility permission under **Android Settings → Accessibility → UEC Scroll & Gesture Engine**.
6. Configure your desired input mappings on the **Controls** screen and enable UEC.

## Roadmap

- [ ] Expand supported earbud input patterns
- [ ] Improve input detection reliability across Android vendors and firmware
- [ ] Expand configurable action mappings
- [ ] Improve scrolling and gesture execution
- [ ] Broaden device compatibility
- [ ] Improve onboarding and configuration experience

## Contributions

Contributions, testing, bug reports, and suggestions are welcome.

If you encounter an issue, please include your Android version, device model, earbud model, and steps to reproduce it. Avoid sharing private diagnostic information or personal device identifiers (such as Bluetooth MAC addresses).

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
