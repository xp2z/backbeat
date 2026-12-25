# Backbeat — Development & SDK Notes

## Current Status
- **Milestone 1 (Static Glyph Toy):** Built, unit-tested, and deployed to Nothing Phone (3) (`Nothing A024`) via Wireless Debugging.
- **Milestone 2 (Log button events):** Done and verified on hardware 2026-12-25 (Logcat tag `GlyphDeckEvents`). See results below.
- **Milestone 3 (Read Spotify state):** `MediaListenerService` + `SpotifyController` (StateFlow) implemented; the toy logs state under Logcat tag `GlyphDeckSpotify`, and MainActivity shows access status plus a live Spotify line. Verified on hardware 2026-12-25 (see results below).
- **Milestone 4 (Play/pause + next):** `GestureDetector` (pure, unit-tested) maps release timing to actions; `SpotifyController.playPause()/next()` check live supported actions first. Logcat tag `GlyphDeckEvents` logs `action=... sent=...`. Verified on hardware 2026-12-25 (see results below).
- **Milestone 5 (Display):** `ToyDisplay` picks the frame; `MatrixRenderer` draws the cover (21x21, contrast-stretched to 4 levels) inside a perimeter progress ring, the pause icon (300 ms debounce, BUFFERING counts as playing), the idle icon, and a one-time 5x7 title scroll (`MatrixFont`, 1 px per 100 ms) on song change. Frames are only sent when they differ. Builds; awaiting hardware test.
- **Milestone 5 polish:** progress ring is now a breathing comet (sub-pixel head, 10 fps while playing).
- **Milestone 6 (Setup screen, settings, shake):** Compose UI (`ui/`), `ControlSettings` (press / long press / shake → play-pause, next, previous, off), `ShakeDetector` + `ShakeSensor`, new adaptive icon. Builds; awaiting hardware test.
- **Progress styles:** `ProgressStyle` (Comet, Ring, Liquid, Sweep, Ripple, Dissolve). The last four take the whole matrix; pause and title overlay them with a dark halo. Pure frames come from `ProgressArt`, which the app's style tiles reuse for live demos. Chosen in the app, stored in `BackbeatSettings`, applied live. Inspired by the Glyph Toybox Download Progress styles and WLED's Dissolve/Twinkle effects.
- **Generic players (experimental):** `PlayerSource` (Spotify default / any app). `PlayerController` watches every eligible session, and the pure `PlayerSelector` picks one: keep the current session while it plays, else the first playing one, else keep the current, else the first. Only Spotify has been tested on the phone. The app name comes from PackageManager, with package visibility via a `<queries>` entry for MediaBrowserService.
- **Next Up — Milestone 7:** Edge cases, unit tests and cleanup.

## Environment & Device Notes
- **Physical Device:** Nothing Phone (3), model `A024` (`Glyph.DEVICE_23112`).
- **Deployment Tip:** Avoid USB ADB through the ThinkPad Thunderbolt 3 Dock (`3e:00.0`) with default `libusb`, as Linux `swiotlb` rejects >256 KB USB bulk transfers. Use **Wireless Debugging**, a **built-in laptop USB port**, or Android Studio's **Native** ADB USB backend.
- **Project Config:** Package `com.xp2z.backbeat`, `minSdk = 35`, `targetSdk = 36`, `compileSdk = 37` (only `android-37.0` is installed in `~/Android/Sdk/platforms`).
- **Coroutines:** `kotlinx-coroutines-android` comes in transitively through Compose and is used for `StateFlow` and `MainScope`.
- **Dependencies:** Glyph SDK aar (downloaded by the `downloadGlyphSdk` task from Nothing's repo, commit a65d8e1, SHA-256 checked, git-ignored), core-ktx, and Jetpack Compose (approved 2026-12-25): Compose BOM **2026.09.00** (Compose 1.12.1, Material3 1.4.0), activity-compose 1.13.1, Compose compiler plugin 2.2.10 (matches AGP's Kotlin). appcompat + material were removed. BOM 2026.11+ (Compose 1.13) needs compileSdk 37.1, which is not installed. Ask before adding anything else.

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

## Milestone 2 Hardware Results (2026-12-25, Nothing Phone (3))
Observed on 8 presses (0.8 s to 5.8 s) plus one short tap:
- Every message has `what=1`, `arg1=0`, `arg2=0`. The bundle has only `data=<event>`. No `aod` events were seen.
- Order on a held press: `action_down`, then `change` at **498–507 ms** (only while still held), then `action_up` on release.
  So `change` is the system's long-press signal at about 500 ms. It fires once per press, even on a 5.8 s hold.
- **Short tap (< 500 ms):** only `action_down` arrives. About 270 ms later the toy gets `onUnbind`
  because the system switches to the next toy. No `action_up` and no `change`. Acting only on `action_up` is safe.
- Hold durations measured from down to up are accurate (for example 820 ms, 907 ms, 1712 ms, 4472 ms, 5815 ms).
- **Thresholds:** keep 500 ms (it matches the system's `change`) and 1500 ms. Any press that reaches `action_up`
  is already 500 ms or longer, but GestureDetector should still ignore anything under 500 ms to be safe.
- Unbinding while the button is held is normal (a short tap). Clear the pending press state on unbind. This is already done.

## Milestone 3 Hardware Results (2026-12-25)
- Reads title, artist, album, duration, a 300x300 cover, position and speed. Play, pause, next song and seek
  are each picked up within a few ms. Rebinding the toy reads the current state straight away.
- **Bursts:** Spotify sends 5–10 near-identical updates within a few ms for each change. The renderer (M5)
  must coalesce them or redraw only on real visual changes.
- **Song change is not atomic:** the new title first arrives with the *old* position and the cover set to null.
  Then the position resets to 0 (reported as paused, speed 0), and the cover arrives about 90 ms later.
- **Seek shows a short non-playing state** (about 150 ms) while the actions mask still says "playing"
  (it still includes PAUSE). This is probably STATE_BUFFERING, which we map to isPlaying=false.
  Debounce the pause icon (about 300 ms) in M5. Consider logging the raw PlaybackState code.
- **Actions mask:** 0x2e2bb3 while playing and 0x2e2bb4 while paused (STOP|PAUSE swapped for PLAY).
  SKIP_TO_NEXT, SKIP_TO_PREVIOUS, PLAY_PAUSE and SEEK_TO are all present on a normal song.
  Ads were not tested yet.
- Not yet observed: Spotify fully closed while the toy is bound (expect `NotRunning`), and ads.
- A SecurityException ("Missing permission to control media") is thrown when access is not granted.
  It is mapped to `NoAccess` as intended.

## Milestone 4 Hardware Results (2026-12-25)
- Play/pause on presses of 985 ms and 903 ms both worked. Spotify reported the new state
  about 130–330 ms after release.
- Next song worked on presses of 3.9 s and 1.52 s. The 1.52 s press was just over the 1500 ms threshold
  and was classified correctly.
- Next while paused is allowed (`sent=true`), and Spotify **starts playing** the new song.
- Short tap: `action_down`, then `onUnbind` about 110 ms later (the system switches toys). When the user cycled back,
  the **stray `action_up` arrived right after `onBind`**, before `onServiceConnected`. GestureDetector was reset on
  unbind, so it was ignored correctly. Don't remove that reset.
- **Seek and song change transients are `STATE_BUFFERING` (6)**, not paused. In M5, treat 6 as "still playing" for the
  display, or debounce, so the pause icon doesn't flicker on every skip.
- The cover is null for about 150–300 ms after a skip, then arrives at 300x300.

## Releases
- `.github/workflows/release.yml` runs only on `v*.*.*` tags or by hand. It tests, builds a signed release APK and attaches `Backbeat-<version>.apk` to the GitHub release.
- versionName comes from the tag (`v1.2.3` → `1.2.3`), and versionCode is `major*10000 + minor*100 + patch`.
- Signing uses the repository secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_KEY_ALIAS`, `SIGNING_STORE_PASSWORD` and `SIGNING_KEY_PASSWORD`. The keystore stays outside the repo (back it up).

## Open Confirmations for User
- Keep package `com.xp2z.backbeat` (or rename to `com.example.glyphdeck` per `agent.md`)?
