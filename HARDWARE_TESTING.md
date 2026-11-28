# Hardware Testing Procedure (Non-Rooted Android)

This procedure verifies Universal Earbud Controller (UEC) end-to-end on a physical Android phone and physical Bluetooth earbuds using public Android APIs, standard runtime permissions, and user-enabled `AccessibilityService` — without root access, Shizuku, or shell input injection.

---

## Before You Begin

1. Install the debug APK onto a physical Android device (Android 8.0 / API 26 or newer).
2. Close or pause background media apps (Spotify, YouTube, podcasts, video players) before baseline AVRCP tests.
3. Open **Universal Earbud Controller**.

---

## Step 1 — Verify Permissions & Accessibility Setup (**Controls**)

1. Grant optional **Bluetooth Connect** and **Notifications** permissions if prompted (`Optional permissions missing` banner on **Controls**).
2. If the **Accessibility service required** banner appears:
   - Tap **Open Settings**.
   - Select **UEC Scroll & Gesture Engine** under Accessibility settings and turn it on.
   - *(Android 13+ sideloaded APKs)*: If **Restricted setting** blocks the toggle, open **App Info → ⋮ menu → Allow restricted settings**, then return and enable the service.
3. Return to **Controls** and verify the **Accessibility Service** row shows **Connected**.

---

## Step 2 — Verify Gesture Injection & Semantic Scrolling (**Diagnostics**)

1. Open the **Diagnostics** tab and expand **Gesture Execution**.
2. Leave strategy on **Auto** (`SEMANTIC_THEN_GESTURE`) and tap:
   - **Scroll Down** / **Scroll Up** (verify the embedded **Local Scroll Target** list scrolls smoothly).
   - **Swipe Left** / **Swipe Right** (verify **Last execution** reports `SUCCESS [dispatchGesture]`).
3. Toggle **3s Cross-App Delay** ON, tap **Scroll Down**, switch immediately to another scrollable app (such as Android Settings or a browser) during the 3-second countdown, and confirm the target app scrolls cleanly.

---

## Step 3 — Verify Input Normalization & Logging (**Diagnostics**)

1. Expand **Diagnostic Logs** and tap **Synthetic Test**.
2. Confirm a `Synthetic.Test • SYNTHETIC` entry appears immediately while `Captured Inputs Count` remains unchanged.
3. Press the phone's physical **Volume Up** / **Volume Down** buttons while UEC is in the foreground (with **Foreground Key Capture** enabled under **Hardware & Input Events**) to confirm live `Activity.KeyEvent` capture.

---

## Step 4 — Test Bluetooth Earbuds & Audio Compatibility Modes (**Controls** & **Devices**)

1. Pair and connect Bluetooth earbuds in Android Bluetooth settings.
2. Open the **Devices** tab and confirm your earbuds appear under **Connected Audio** (e.g., `A2DP`) and **Paired Devices**.
3. On **Controls**, toggle the primary **Active** switch ON and verify status updates to **Operational**.
4. Test **Audio Routing Compatibility** modes under **Controller Preferences**:
   - **Silent Track** (`SILENT_AUDIO_TRACK_ONLY`, experimental): Plays a silent PCM track without taking audio focus to keep AVRCP routing pointed at UEC across non-media apps.
   - **Combined** (`COMBINED`, experimental): Requests audio focus and runs a silent PCM track (will pause competing media players).
   - **Focus** (`AUDIO_FOCUS_ONLY`): Requests standard audio focus without silent PCM playback.
   - **Passive** (`OFF`): Holds neither audio focus nor silent playback; Android only routes media buttons to UEC when no other media player holds priority.
5. Switch to another app (e.g., a long list or webpage) and trigger your earbud media buttons (`Next`, `Previous`, `Play / Pause`).
6. Return to **Diagnostics → Diagnostic Logs** (or capture `adb logcat -s UEC_TRACE UEC_PIPE`) to inspect raw `KeyEvent` fields, `[id=...]` normalization, mapping resolution, and gesture results.

---

## Step 5 — Test Read-Only BLE GATT Inspection (**Devices**, Optional)

1. With **Bluetooth Connect** granted, open **Devices → Paired Devices**.
2. Tap **Inspect GATT** on your earbuds to run read-only service/characteristic discovery (`TRANSPORT_LE`).
3. Read `READ` characteristics or subscribe to `NOTIFY`/`INDICATE` telemetry if exposed by your earbuds.

---

## Step 6 — Bluetooth HCI Snoop Log (If Physical Taps Produce No Events)

1. Open **Android Settings → Developer Options → Enable Bluetooth HCI snoop log**.
2. Toggle Bluetooth off and back on, reconnect earbuds, and perform the uncaptured tap/gesture while noting the timestamp.
3. Use **Developer Options → Take bug report (Full report)** and inspect `btsnoop_hci.log` in Wireshark to confirm whether packets left the earbuds over AVRCP, HFP AT, or BLE ATT.

---

## Step 7 — Sharing Diagnostic Reports Safely

- Tap **Copy Report** in **Diagnostics** when filing an issue.
- **Privacy note:** Diagnostic reports include connected device names, foreground package names observed by `AccessibilityService`, and Bluetooth MAC addresses when GATT or device inspection ran. **Redact MAC addresses or personal identifiers before posting reports publicly.**
