# Backbeat

[![Latest release](https://img.shields.io/github/v/release/xp2z/backbeat?label=release)](https://github.com/xp2z/backbeat/releases/latest)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/xp2zzz)

A Glyph Toy for the **Nothing Phone (3)** that shows what Spotify is playing on the Glyph Matrix and lets you control it with the Glyph button on the back.

<p align="center">
  <img src="docs/screenshots/app.png" alt="Backbeat app: live Glyph Matrix preview, now playing, progress styles and setup" width="300">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/screenshots/notification-access.png" alt="Android notification access settings: main switch on, all four notification types unchecked" width="300">
</p>

## Features

- **Now playing on the back:** a simplified album cover, a pause icon when paused, and the song title scrolling once when the song changes.
- **Six progress styles:** Comet, Ring, Liquid, Sweep, Ripple and Dissolve. The last four take over the whole matrix.
- **Other players (experimental):** optionally follow any media app, like Apple Music, YouTube Music, Audible or podcast apps.
- **Glyph button controls:** press for play/pause and long press for the next song. Shake is optional. You can choose what each gesture does.
- **Minimal app:** a live preview of the matrix, light and dark mode, and a short built-in guide.
- **Private by design:** no internet permission, no login, no Spotify account linking. Listening data never leaves your phone.

## Install

1. Download the latest `Backbeat-x.y.z.apk` from [Releases](https://github.com/xp2z/backbeat/releases) and open it on your phone.
2. Open Backbeat and tap **Allow** next to Notification access. Leave the four notification types unchecked (see below).
3. Go to **Settings → Glyph Interface → Glyph Toys** (or tap **Open** in the app) and turn on Backbeat.
4. Quick-tap the Glyph button until Backbeat shows up, then play something in Spotify.

Requires a Nothing Phone (3) and the Spotify app.

## Other players (experimental)

Spotify is the default and the only player that has been tested. Under **Player** in the app you can switch to **Any media app**. Backbeat then follows whatever is playing through Android's standard media controls:

- If several apps have a player, the one that is playing wins. Backbeat stays with it while it keeps playing, and a paused player stays on the matrix until another one starts.
- Covers, lengths and which controls work depend on the app. Controls the app doesn't offer are simply not sent.
- Audiobooks show progress through the current chapter or file, whatever the app reports.

## Controls

| Input | Default | Notes |
|---|---|---|
| Quick tap (under 0.5 s) | Switch Glyph Toy | Handled by Nothing OS, can't be changed |
| Press (0.5–1.5 s) | Play / Pause | Acts on release |
| Long press (1.5 s or more) | Next song | |
| Shake (two quick shakes) | Off | The motion sensor only runs while the toy is active and shake is on |

Each gesture can be set to Play/Pause, Next, Previous or Off in the app. Actions are only sent when Spotify allows them, for example not during some ads.

## Permissions

| Access | Why |
|---|---|
| **Notification access** | Android requires it before an app may see another app's media player. Backbeat uses it only to read the player's song, cover and progress and to send play, pause and skip. It never reads, stores or shows your notifications. |
| **Glyph Matrix** | Lets Backbeat draw on the matrix and receive Glyph button presses while it is the active toy. |
| **Motion sensor** | Only for the optional shake gesture. Android doesn't ask for a permission for this. |

**Only the main switch is needed.** As the screenshot above shows, turn on *Allow notification access* and leave **Real-time, Conversations, Notifications and Silent unchecked**. Backbeat starts that way and works fully without them. Android shows the same generic "read, reply, change settings" warning for every app with this access, but Backbeat uses none of it.

Backbeat has no internet, location, storage, contacts or account access.

## Building

```sh
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests
```

- Kotlin, Jetpack Compose, minSdk 35, targetSdk 36.
- Uses Nothing's closed-source [Glyph Matrix SDK](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit). It is not part of this repository: the build downloads it from Nothing's repository (pinned commit, SHA-256 checked) into `app/libs/`.
- Releases are built by GitHub Actions when a `v*.*.*` tag is pushed (or started by hand). The workflow signs the APK and attaches it to the release.

## Support

If you enjoy Backbeat, you can [buy me a coffee on Ko-fi](https://ko-fi.com/xp2zzz).

## License

[MIT](LICENSE). The Glyph Matrix SDK is not included. It belongs to Nothing and is covered by Nothing's own license, which applies to the built app.

---

Not affiliated with Nothing or Spotify.
