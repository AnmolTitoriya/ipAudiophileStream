# ipAudiophile Stream

![ipAudiophile Stream](store/feature-graphic-1024x500.png)

A native Android music player with a classic touch-wheel design: a wheel, a 3D Album Flow carousel, a split-screen menu and a Now Playing screen.
It plays the audio files stored on the phone (any format Android can decode), works fully offline, and has no ads, accounts or tracking.

Developed by **Anmol Titoriya**

UX/UI by **Shivangi Rawat**

- Package: `com.ipaudiophile.stream`
- Version: 1.0.0 (versionCode 1)
- Android 8.0 (API 26) or newer, target API 36

## Features

- **Touch wheel** - slide to scroll, center to select, MENU to go back, left / right for previous / next, bottom for play / pause.
  Hold right / left to fast-forward / rewind (it speeds up the longer you hold), hold MENU to jump to the main menu.
  Haptic tick, click sound, three sensitivity levels, four sizes.
- **First-run guide** - a 6-step walkthrough on the device screen (the wheel highlights the part being explained). Reopen it any time in Settings > How to Use.
- **Music library** - Album Flow, Playlists, Artists, Albums, Compilations, Songs, Genres, Composers, Audiobooks, Podcasts,
  Shuffle Songs, and Search with an on-screen A-Z strip. Albums, Artists and Genres show cover thumbnails.
- **Album Flow** - real 3D perspective (each cover is projected through a camera), reflections on a glossy floor,
  tap or swipe to move, the wheel's next / previous buttons step through albums, press the center to open an album's songs.
- **Split-screen menu** - the right pane shows drifting, dissolving album art, or an info panel for settings. Pages and panes dissolve into each other.
- **Now Playing** - cover with reflection, title / artist / album, queue position, progress bar. The wheel changes the volume;
  the center button cycles seek bar -> shuffle (off / songs / albums) -> 5-star rating, and returns to the progress bar after 3 seconds.
- **Background playback** - media notification and lock-screen controls.
- **Customisation** - device, wheel, center-button and button-text colors (any color, HSV sliders, presets), grainy metallic texture and
  shadow strength for the device / wheel / center button, light or dark screen, repeat, volume mode (app / system), touch screen on/off.

## Tech stack

| Area | What is used |
| --- | --- |
| Language | Kotlin 2.0.20 |
| UI | Jetpack Compose (BOM 2024.09.03), Material 3, `material-icons-extended`; everything on screen is custom-drawn (no XML layouts) |
| Playback | AndroidX Media3 1.4.1 - ExoPlayer + `MediaSessionService` / `MediaController` (notification, lock screen, Bluetooth buttons) |
| Library | `MediaStore` queries (songs, albums, composers, playlists, podcast / audiobook flags); artwork from embedded tags or the media-store thumbnail, cached in an `LruCache` |
| State | One `AndroidViewModel` (`PodState`) holding settings, navigation stack, playback mirror and page builders; settings in `SharedPreferences` |
| Graphics | Compose `Canvas` and `android.graphics.Matrix.setPolyToPoly` for the Album Flow 3D projection; procedural grainy metal texture (`Metal.kt`); `SoundPool` for the wheel click |
| Fonts | Arimo Regular / Medium / Bold (static instances, Apache 2.0) |
| Build | Android Gradle Plugin 8.11.1, Gradle 8.13 (wrapper included), JDK 17, compileSdk / targetSdk 36, minSdk 26, R8 shrinking on for release |
| Release | Android App Bundle (`.aab`) signed with an upload key; Play App Signing |

## How it works

- `PodState` is the single source of truth. Screens are `Page` objects (`LIST`, `COVERFLOW`, `NOWPLAYING`, `SEARCH`, `TEXT`, `COLOR`, `SLIDER`) on a stack;
  the wheel's input (`onScroll`, `onSelect`, `onMenu`, `next`, `prev`) is routed by the page on top, or by the guide while it is open.
- `PlaybackService` owns the ExoPlayer and the media session so playback survives the UI; `PodState` mirrors the player state through a `MediaController`.
- `Wheel.kt` turns finger movement around the wheel into scroll ticks (angle accumulator) and detects taps and long presses by zone.
- `CoverFlow3D.kt` places every cover as a square in 3D space, projects its four corners, and draws it (plus a faded reflection) with a perspective matrix; motion uses a spring.

## Requirements

| What | Version |
| --- | --- |
| JDK | **17** (Microsoft OpenJDK 17, Temurin 17, ...) |
| Android SDK | Platform **36**, Build-Tools **35.0.0**, Platform-Tools (for `adb`) |
| Gradle | **8.13** - downloaded automatically by the included wrapper (`gradlew`) |
| Device | Android 8.0 (API 26) or newer |
| Internet | Needed on the first build only, to download Gradle and the dependencies |

You do **not** need Android Studio - the command-line SDK is enough - but opening the folder in Android Studio also works.

### Installing the SDK without Android Studio

1. Install JDK 17 and set `JAVA_HOME` to it.
2. Download the *command line tools* from <https://developer.android.com/studio#command-tools> and unpack them to `<sdk>/cmdline-tools/latest/`.
3. Accept the licences and install the packages:

   ```
   sdkmanager --sdk_root=<sdk> --licenses
   sdkmanager --sdk_root=<sdk> "platform-tools" "platforms;android-36" "build-tools;35.0.0"
   ```

4. Tell the project where the SDK is, either by creating `local.properties` in the project root:

   ```
   sdk.dir=C\:\\Android\\sdk
   ```

   or by setting the `ANDROID_HOME` environment variable.

## Build

```
# Windows
gradlew.bat assembleRelease      # APK for installing on a phone
gradlew.bat bundleRelease        # AAB for Google Play

# macOS / Linux
./gradlew assembleRelease
./gradlew bundleRelease
```

Outputs: `app/build/outputs/apk/release/app-release.apk` and `app/build/outputs/bundle/release/app-release.aab`.

Install on a connected phone (USB debugging on):

```
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Signing

If `keystore.properties` is found, release builds are signed with your upload key; otherwise they fall back to the debug key (fine for your own phone, not for Play).
Keep the keystore **outside** the repository, in `<home>/ipAudioPlayer-signing/` (or point the `KEYSTORE_PROPERTIES` environment variable at the file):

```
storeFile=C:/Users/you/ipAudioPlayer-signing/upload-keystore.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Back the keystore up. `*.jks`, `*.keystore` and `keystore.properties` are git-ignored.

## Permissions

| Permission | Why |
| --- | --- |
| `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (up to Android 12) | list and play the songs on the phone |
| `POST_NOTIFICATIONS` | media playback notification |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` | keep playing with the screen off |

The app has no internet permission and sends nothing anywhere. See `store/privacy-policy.md`.

## Project layout

```
app/src/main/java/com/ipaudio/player/
  MainActivity.kt      activity, permission request, back handling
  PodState.kt          all app state: library, playback mirror, navigation pages, settings, colors, guide
  Ui.kt                screens: list / split pane, search, now playing, guide, color picker, sliders, title bar
  CoverFlow3D.kt       Album Flow - perspective projection of each cover
  Wheel.kt             wheel drawing, gestures, click sound, logo
  Metal.kt             procedural grainy-metal texture
  Library.kt           MediaStore queries, album art loading and cache
  PlaybackService.kt   Media3 session service (ExoPlayer)
app/src/main/res/
  font/                Arimo Regular / Medium / Bold
  raw/wheel_click.wav  the wheel click (generated sound)
  drawable, mipmap-*   launcher icon (adaptive vector)
store/                 Google Play material: listing text, privacy policy, data-safety answers, release checklist, icon, feature graphic
```

## Notes

- Playback uses ExoPlayer, so MP3, AAC / M4A, FLAC, OGG, Opus, WAV and the other formats Android's decoders support all work.
  Formats Android cannot decode (for example WMA) will not play.
- Artwork comes from the tags embedded in each file, or from the media store thumbnail when there is none.
- Settings, colors and star ratings are stored locally in the app's private preferences.
- The app is locked to portrait. On large screens (tablets, foldables) Android may ignore the lock and stretch the layout.

## Licences

- Arimo font - Apache License 2.0.
- Material icons (`material-icons-extended`) - Apache License 2.0.
- AndroidX, Jetpack Compose, Media3 - Apache License 2.0.
- The app's own source code has no licence file yet; until one is added, all rights are reserved by the author.

## Licence

Apache License 2.0, see `LICENSE`. Not affiliated with or endorsed by any music service; streaming apps named in the app are trademarks of their owners.
