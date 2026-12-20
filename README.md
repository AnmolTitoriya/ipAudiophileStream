# ipAudiophile Stream

![ipAudiophile Stream](store/feature-graphic-1024x500.png)

A native Android music player with a classic touch-wheel design: a wheel, a 3D Album Flow carousel, a split-screen menu and a Now Playing screen.
It plays the audio files stored on the phone (any format Android can decode), works fully offline, and has no ads, accounts or tracking.
It can also show and control what another music app (Spotify, YouTube Music and others) is playing, from the same wheel. That part needs no key or sign-in.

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
- **Streaming Apps** - open Streaming Apps on the main menu and turn on Streaming Mode. The wheel then shows the song another music app is playing and sends play, pause, next and previous to it. Search and Play lets you type a song or artist and pick which installed app should play it. Android asks you once to allow notification access, which the app uses only to see the current song.
- **Background playback** - media notification and lock-screen controls.
- **Customisation** - stickers, device, wheel, center-button and button-text colors (any color, HSV sliders, presets), grainy metallic texture and
  shadow strength for the device / wheel / center button, light or dark screen, repeat, volume mode (app / system), touch screen on/off.

## Prerequisites

Check this list first. You only need the parts for what you want to do.

**To install and play your music**
- An Android phone with Android 8.0 or newer.
- Music files stored on the phone (MP3, AAC/M4A, FLAC, OGG, Opus, WAV and other formats Android can decode). Streaming-only music is not in the library.
- Permission to install an APK from outside the Play Store (you allow it once).
- You will be asked to allow access to your music and to show notifications. Both are needed.

**To control Spotify, YouTube Music or another music app from the wheel (Streaming Mode)**
- That music app installed and signed in on the same phone, with a song playing or ready to play. A Premium or paid plan is whatever that app itself needs.
- Android notification access switched on for ipAudiophile Stream (the app takes you there). On some phones you first have to allow restricted settings, see the table below.
- No key, no sign-in and no internet permission for this app.

**To build the app yourself**
- JDK 17 (not 8, 11 or 21).
- Android SDK Platform 36, Build-Tools 35.0.0 and Platform-Tools. Android Studio installs these for you.
- Git (optional, you can download a ZIP instead).
- About 6 GB of free disk space, 4 GB or more of RAM, and internet for the first build.
- A phone with USB debugging on if you want to install with `adb`. Otherwise copy the APK to the phone.
- Windows 10 or 11, macOS or Linux.

## Safety: only install the official file

**Never install this app, or any app, from a random APK.** Fake or "modded" copies of apps are a common way to steal passwords, bank details and accounts. A changed copy of ipAudiophile Stream could do the same.

Only install ipAudiophile Stream from one of these:
1. The **Releases** page of this GitHub repository.
2. A copy you built yourself from this code (see the build steps below).

Do **not** install a copy from a link in a comment, a direct message, Telegram or WhatsApp, a file-sharing site, or a page that says "premium unlocked", "pro" or "mod". If someone sends you a file, ask for the GitHub link instead. Report fake copies by opening an issue on this repository.

**Check the file before you install it** (optional but recommended):
- Windows: `certutil -hashfile app-release.apk SHA256` and compare with the checksum on the Release page.
- Check who signed it with `apksigner verify --print-certs app-release.apk` (part of the Android SDK build-tools). The official release is signed with this certificate:

      SHA-256: 26:25:4B:CC:0F:09:43:43:D7:B0:04:BE:0B:0C:9A:F3:AB:34:1A:F0:50:E6:50:93:9D:96:76:C1:C7:56:E2:8C

  If you built the app yourself, your own signing key gives a different value, which is normal.

**What the official app asks for:** access to your music files, notifications for the player controls, and (only if you switch Streaming Mode on) Android notification access to read the song another app is playing. It has no internet permission. If a copy asks for more, such as SMS, contacts, camera, location or "display over other apps", delete it.

**Passwords:** enter your Spotify or Google password only on Spotify's or Google's own sign-in page, which opens in your browser. This app never asks for it. In Settings you paste only the public Client ID. Never paste a Client secret.

---

## Install on your phone (no coding needed)

1. Get `app-release.apk`: download it from this repository's **Releases** page if the owner has published one, or build it with the steps further down.
2. Copy it to the phone (USB cable, Google Drive, email to yourself).
3. Tap the file. If Android blocks it, tap **Settings**, switch on **Allow from this source**, go back and tap **Install**. If Play Protect warns about an unknown app, choose **Install anyway** only when you trust where the file came from.
4. Open **ipAudiophile Stream**. Follow the short guide, then tap **Allow** when it asks for access to your music and for notifications. Without the music permission the library is empty.
5. To control Spotify or another music app: main menu, **Streaming Apps**, **Streaming Mode**, **Continue**. Android opens the notification access screen. Switch **ipAudiophile Stream** on, confirm the warning, and go back. Start a song in the other app and it appears in Now Playing.
6. To start a song from the wheel: **Streaming Apps**, **Search and Play**, type with the wheel, pick the app.

Spotify and YouTube Music must be installed and signed in on the phone. Streaming Mode needs no key and no account with us.

### If something does not work

| Problem | Fix |
| --- | --- |
| Library is empty | Allow the music permission: Android Settings, Apps, ipAudiophile Stream, Permissions, Music and audio. |
| No songs for an album or no cover | The file has no embedded artwork. Android shows a thumbnail only if it has one. |
| Streaming Mode says "Allow access" | Turn on notification access for ipAudiophile Stream in Android Settings, Notifications, Device and app notifications. On some phones the switch is greyed out: open the app's info page, tap the three dots and choose **Allow restricted settings**, then try again. |
| Another app's song does not show | Start playing in that app first. Some apps hide the current song when the phone is locked. |
| Music stops when the screen is off | Allow notifications, and set battery use for the app to **Unrestricted**. |
| Controls do nothing in another app | That app must be running and playing. Open it once, press play there, then use the wheel. |

## Build it on your PC and install it on your phone (step by step)

This guide takes you from nothing installed to the app running on your phone. It is written for Windows 10 or 11, with notes for macOS and Linux. Allow about 30 minutes, most of it downloads. You do not need to know how to code.

### Part A. Get your phone ready

1. **Unlock Developer options.** On the phone open Settings, then About phone, and tap **Build number** 7 times. Enter your PIN if asked. You will see "You are now a developer".
2. **Turn on USB debugging.** Settings, System, **Developer options**, switch on **USB debugging**. On some phones the menu is under Settings, Additional settings.
3. **Plug the phone into the PC** with a data cable. A charge-only cable will not work. If the phone asks how to use USB, choose **File transfer**.
4. **Allow the computer.** The phone shows "Allow USB debugging?". Tick "Always allow from this computer" (only on your own PC) and tap **Allow**.

### Part B. Install the tools on your PC

Open **Windows Terminal** or **PowerShell** and run these one at a time. Accept any prompts. Close and reopen the terminal when they finish so Windows finds the new tools.

    winget install Microsoft.OpenJDK.17
    winget install Git.Git
    winget install Google.PlatformTools
    winget install Google.AndroidStudio

What each one is: Java 17 builds the app, Git downloads the code, Platform-Tools gives you `adb` (the link to your phone), and Android Studio installs the Android SDK.

Check Java: run `java -version`. It must say **17**. Versions 8, 11 and 21 will not work.

On macOS use Homebrew: `brew install openjdk@17 git android-platform-tools` and `brew install --cask android-studio`. On Ubuntu or Debian: `sudo apt install openjdk-17-jdk git adb`, then install Android Studio from developer.android.com/studio.

### Part C. Install the Android SDK parts

1. Open **Android Studio**. On the welcome screen choose **More Actions, SDK Manager** (or Tools, SDK Manager if a project is open).
2. On **SDK Platforms**, tick **Android 16 (API 36)**.
3. On **SDK Tools**, tick **Android SDK Build-Tools 35.0.0** and **Android SDK Platform-Tools**.
4. Click **Apply** and wait for the download.
5. Copy the **Android SDK Location** shown at the top. On Windows it is usually `C:\Users\YOU\AppData\Local\Android\Sdk`. You need it in Part E.

### Part D. Check the phone is connected

Run:

    adb devices

You should see a line with a serial number and the word `device`. Then you are connected.

| What you see | What to do |
| --- | --- |
| `unauthorized` | Unlock the phone and tap **Allow** on the USB debugging popup. Run `adb devices` again. |
| An empty list | Try another cable or USB port. Set the phone's USB mode to File transfer. Run `adb kill-server`, then `adb devices`. |
| `adb` is not recognised | Close and reopen the terminal. If it still fails, use the full path, for example `C:\Users\YOU\AppData\Local\Android\Sdk\platform-tools\adb.exe`. |
| Two devices listed | Unplug the other phone, or add `-s SERIALNUMBER` after `adb`. |

**No cable? Use Wi-Fi (Android 11 or newer).** The phone and PC must be on the same Wi-Fi.

1. On the phone, Developer options, switch on **Wireless debugging**, then tap **Pair device with pairing code**.
2. On the PC run `adb pair IP:PORT` using the address on that pairing screen, and type the 6 digit code.
3. Go back to the main Wireless debugging screen and run `adb connect IP:PORT` using the address shown there (it is a different port).

### Part E. Download and build the app

1. **Get the code.**

       git clone https://github.com/AnmolTitoriya/ipAudiophileStream.git
       cd ipAudiophileStream

   No Git? On the GitHub page choose **Code, Download ZIP**, unzip it, and open a terminal in that folder.
2. **Tell Gradle where the SDK is.** Create a file named `local.properties` in the project folder with one line, using the path from Part C. On Windows type each backslash twice and put a backslash before the colon:

       sdk.dir=C\:\\Users\\YOU\\AppData\\Local\\Android\\Sdk

   On macOS or Linux: `sdk.dir=/home/YOU/Android/Sdk`. If you open the folder in Android Studio, it creates this file for you.
3. **Build the app.**

       Windows:       gradlew.bat assembleRelease
       macOS / Linux: ./gradlew assembleRelease

   The first build downloads Gradle and the libraries and takes 3 to 10 minutes. It ends with `BUILD SUCCESSFUL`.
4. **Find the file.** It is at `app/build/outputs/apk/release/app-release.apk`. Without your own signing key it is signed with a debug key, which is fine for your own phone.

If the build fails, the usual causes are:

| Message | Fix |
| --- | --- |
| `SDK location not found` | Part E step 2: create `local.properties`, or set the `ANDROID_HOME` environment variable. |
| `Unsupported class file major version` or a Java error | You are not on Java 17. Run `java -version`. |
| Download or timeout errors | Check your internet, then run the same command again. |
| Strange errors after an earlier failed build | Run `gradlew.bat --stop` and build again. |

### Part F. Install it on the phone

With the phone connected (Part D) run:

    adb install -r app/build/outputs/apk/release/app-release.apk

It prints `Success`. The `-r` replaces an older copy and keeps its settings. Open the app from the launcher. If the install fails with a signature error, uninstall the old copy from the phone first (this deletes its settings).

No cable at all? Copy `app-release.apk` to the phone by Google Drive or email, tap it, and allow installs from that source.

### Part G. Optional: see and record the phone on your PC

    winget install Genymobile.scrcpy
    scrcpy

The phone screen appears on the PC and you can use the mouse to tap it. To record a clip on the phone itself:

    adb shell screenrecord /sdcard/demo.mp4
    adb pull /sdcard/demo.mp4

Press Ctrl+C to stop recording. Each clip is limited to 3 minutes.

### Part H. When you are done

1. Turn **USB debugging** (and Wireless debugging) off again in Developer options.
2. Run `adb kill-server` to stop the helper program.
3. Never share your `local.properties`, keystore or passwords.

---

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
Keep the keystore **outside** the repository, in `<home>/ipAudiophile-signing/` (or point the `KEYSTORE_PROPERTIES` environment variable at the file):

```
storeFile=C:/Users/you/ipAudiophile-signing/upload-keystore.jks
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

Streaming Mode uses Android's notification access (switched on by you in system settings) only to read the title, artist and artwork of the song another app is playing. It never reads messages. The app has no internet permission and sends nothing anywhere. See `store/privacy-policy.md`.

## Project layout

```
app/src/main/java/com/ipaudiophile/stream/
  MainActivity.kt      activity, permission request, back handling
  PodState.kt          all app state: library, playback mirror, navigation pages, settings, colors, guide
  Ui.kt                screens: list / split pane, search, now playing, guide, color picker, sliders, title bar
  CoverFlow3D.kt       Album Flow, perspective projection of each cover
  Wheel.kt             wheel drawing, gestures, click sound, logo
  Metal.kt, Textures.kt   procedural grainy-metal texture and surface textures
  Stickers.kt          sticker decorations (Settings > Stickers)
  Library.kt           MediaStore queries, album art loading and cache
  PlaybackService.kt   Media3 session service (ExoPlayer)
  StreamApps.kt        finds installed music apps for Streaming Apps
  StreamMonitor.kt     notification listener that reads another app's now-playing and sends transport commands
  AppIcons.kt          logos for the streaming apps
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

## Use an AI assistant (Claude, ChatGPT, Gemini and others)

Paste a prompt into any AI chat and replace the text in `[brackets]`. Never paste passwords, keystores or recovery codes.

**Help me install it**

    I have an Android phone ([model], Android [version]) and an APK file called app-release.apk for ipAudiophile Stream. Walk me through installing it step by step, including allowing installs from unknown sources, and wait for me after each step.

**Turn on Streaming Mode**

    In the Android app ipAudiophile Stream I chose Streaming Apps > Streaming Mode and it says "Allow access". Guide me through enabling notification access for it on my [phone brand and model], including the "Allow restricted settings" step if the switch is greyed out. Then help me check that it shows the song playing in Spotify.

**Build it for me**

    Help me build the Android app in this repository on [Windows / macOS / Linux]. I have never built an Android app. Check that I have JDK 17 and the Android SDK (platform 36, build tools 35.0.0), tell me what to install, help me create local.properties, and run gradlew assembleRelease one step at a time. When something fails I will paste the error: [paste].

**Let an AI coding tool do it** (Claude Code, Cursor, Copilot and similar, run in the project folder)

    Read README.md. Build the release APK with the Gradle wrapper, fix any build problem, and tell me where the APK is. Do not commit anything, do not touch or create signing files, and do not add any internet permission or tracking.

**Change the app**

    This is a Kotlin and Jetpack Compose Android app. State and menus are in app/src/main/java/com/ipaudiophile/stream/PodState.kt, screens in Ui.kt, the wheel in Wheel.kt, playback in PlaybackService.kt and Streaming Mode in StreamMonitor.kt. I want to [describe the change]. Make the smallest change that works, keep the existing layout, and build it to confirm it compiles.

## Licences

- Arimo font - Apache License 2.0.
- Material icons (`material-icons-extended`) - Apache License 2.0.
- AndroidX, Jetpack Compose, Media3 - Apache License 2.0.

## Licence

Apache License 2.0, see `LICENSE`. Not affiliated with or endorsed by any music service; streaming apps named in the app are trademarks of their owners.
