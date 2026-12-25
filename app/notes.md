# Backbeat — Development & SDK Notes

## Current Status
- **Milestone 1 (Static Glyph Toy):** Built, unit-tested, and deployed to Nothing Phone (3) (`Nothing A024`) via Wireless Debugging.
- **Milestone 2 (Log button events):** Implemented in `GlyphDeckToyService.logMessage` (Logcat tag `GlyphDeckEvents`). Builds; awaiting hardware test.
- **Next Up — Milestone 3:** Read Spotify's song and playback state (after M2 timings are confirmed).

## Environment & Device Notes
- **Physical Device:** Nothing Phone (3), model `A024` (`Glyph.DEVICE_23112`).
- **Deployment Tip:** Avoid USB ADB through the ThinkPad Thunderbolt 3 Dock (`3e:00.0`) with default `libusb`, as Linux `swiotlb` rejects >256 KB USB bulk transfers. Use **Wireless Debugging**, a **built-in laptop USB port**, or Android Studio's **Native** ADB USB backend.
- **Project Config:** Package `com.xp2z.backbeat`, `minSdk = 35`, `targetSdk = 36`, `compileSdk = 37` (only `android-37.0` is installed in `~/Android/Sdk/platforms`).
- **Dependencies Rule:** Only `app/libs/glyph-matrix-sdk-2.0.aar` is added so far. Ask the user before adding any dependencies (including Jetpack Compose BOM / Material3 for Milestone 6).

## Verified `glyph-matrix-sdk-2.0.aar` Details
- **Matrix Geometry & Brightness:**
  - `Glyph.DEVICE_23112 = "A024"`, `Glyph.DEVICE_23112_MATRIX_LENGTH = 25` (`625`-element `IntArray`).
  - Active circular LED mask: `(row - 12)^2 + (col - 12)^2 <= 156` (**489** active micro-LEDs).
  - Raw `IntArray` LED brightness in `setMatrixFrame(int[])`: `0..4095` (12-bit PWM; `GlyphMatrixUtils.MAX_BRIGHTNESS = 4095`, `BRIGHTNESS_MULTIPLIER = 16`).
- **Lifecycle Gotchas (from SDK bytecode):**
  - `GlyphMatrixManager.turnOff()` posts an async `Runnable` that calls `mService.setMatrixColors(...)` without checking `mService != null`. Only call `turnOff()` when `onServiceConnected` has fired (`isMatrixConnected == true`).
  - Wrap `turnOff()` and `unInit()` in `runCatching` on `onUnbind` / `onDestroy`.
  - SDK 2.0 includes `GlyphMatrixManager.setGlyphMatrixTimeout(boolean)` — test this in Milestone 7 for the 3–4 minute matrix sleep issue.
- **Button Event IPC (`com.nothing.ketchum.GlyphToy`):**
  - `msg.what == GlyphToy.MSG_GLYPH_TOY` (`1`)
  - Bundle key: `GlyphToy.MSG_GLYPH_TOY_DATA` (`"data"`)
  - Event strings:
    - `GlyphToy.EVENT_ACTION_DOWN` (`"action_down"`)
    - `GlyphToy.EVENT_ACTION_UP` (`"action_up"`)
    - `GlyphToy.EVENT_CHANGE` (`"change"`)
    - `GlyphToy.EVENT_AOD` (`"aod"`)
  - Other constants in `GlyphToy`: `STATUS_PREPARE` (`"prepare"`), `STATUS_START` (`"start"`), `STATUS_END` (`"end"`).
- **Glyph Toys Manager Intent:**
  - `ComponentName("com.nothing.thirdparty", "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity")`

## Milestone 2 Plan (Log All Button Events)
1. Confirm Milestone 1 worked visually on the Nothing Phone (3) (preview icon in Settings → Glyph Interface → Glyph Toys + static `♫` icon on the rear matrix).
2. Update `serviceHandler` in `GlyphDeckToyService.kt` to log:
   - `msg.what`, `msg.arg1`, `msg.arg2`, and all `msg.data` bundle entries.
   - Monotonic timestamps (`SystemClock.elapsedRealtime()`) for `action_down`, `change`, and `action_up`, plus hold duration (`up - down` ms).
   - Do not trigger actions yet; observe real hardware event order and timing across `<500 ms`, `500–1499 ms`, and `>=1500 ms` presses.
3. Run `./gradlew assembleDebug` and stop for hardware testing + Logcat inspection.

## Open Confirmations for User
- Keep package `com.xp2z.backbeat` (or rename to `com.example.glyphdeck` per `agent.md`)?
- Approve adding official Jetpack Compose dependencies later when building `MainActivity` UI in Milestone 6?
