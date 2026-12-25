# GlyphDeck

Android app for the Nothing Phone (3). It adds a Glyph Toy that shows the
current Spotify song on the Glyph Matrix and controls playback with the
Glyph button on the back.

## Stack
- Kotlin, Jetpack Compose, Gradle Kotlin DSL
- minSdk 35, targetSdk 36, compileSdk 36
- Package: com.example.glyphdeck
- No Spotify Web API, no login, no INTERNET permission

## Sources of truth
Read these before writing any Glyph code. Never guess SDK names, constants,
permissions or manifest entries.
- https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit
- https://github.com/Nothing-Developer-Programme/GlyphMatrix-Example-Project

## Architecture
- `GlyphDeckToyService`: Glyph Toy lifecycle and button events
- `MediaListenerService`: NotificationListenerService, needed for media access
- `SpotifyController`: finds the `com.spotify.music` session through
  MediaSessionManager; exposes state as StateFlow; play, pause, next, previous
- `GestureDetector`: turns button events into actions; pure Kotlin
- `MatrixRenderer`: draws 25x25 frames; no playback logic
- `MainActivity`: setup steps, permission status, matrix preview, settings

## Controls
Measure the time from action_down to action_up. Act only on release.
| Input | Action |
|---|---|
| Under 500 ms | Ignore (the system uses it to switch toys) |
| 500-1499 ms | Play/pause |
| 1500 ms or more | Next song |
| Shake | Previous song (off by default) |

- Don't also act on the "change" event, or one press could trigger twice.
- Log real event order and timing on the phone before finalizing thresholds.

## Display
- Playing: simplified album cover with a progress ring
- Paused: pause icon
- Song change: scroll the title once
- Spotify not running: idle icon
- The matrix is round, so keep content away from the corners
- Redraw only when something changes; about 10 fps max for animation

## Edge cases
- Notification access missing or revoked
- Spotify closed, or its session replaced
- Missing cover, title or duration
- Ads or restrictions that block skipping: check supported actions first
- Toy unbound: stop animations, sensors, callbacks and coroutines
- An open issue in the example project reports the matrix going inactive
  after 3-4 minutes; test this

## Milestones
Do one at a time. Build, then stop so I can test on my phone.
1. Toy appears on the phone and shows a static icon
2. Log all button events
3. Read Spotify's song and playback state
4. Play/pause and next song
5. Progress ring, cover and scrolling title
6. Setup screen, settings and shake
7. Edge cases, unit tests and cleanup

## Rules
- Run `./gradlew assembleDebug` after each change and fix any errors
- Unit test GestureDetector and progress calculations
- Ask before adding dependencies
- Keep code simple and files small
- Say what you couldn't verify without the physical phone
- Never collect or upload listening data