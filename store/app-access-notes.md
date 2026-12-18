# Play Console notes for reviewers (paste into the fields below)

## 1. App content > App access

Choose: **All or some functionality in my app is restricted**, then add one instruction set.

- **Instruction name:** Audio files needed on the device
- **Username:** not applicable
- **Password:** not applicable
- **Any other information required to access your app:**

> ipAudiophile Stream needs no account, login, sign-in or special access. It is a music player for audio files stored on the phone, so a test device with no music will show an empty library.
>
> To test:
> 1. Copy a few MP3 or M4A files onto the device (for example into the Music folder). Original demo tracks can be downloaded here: <PASTE YOUR LINK>.
> 2. Open the app. A short guide explains the touch wheel. Tap Next through it.
> 3. Allow "Music and audio" access when asked (and Notifications on Android 13 or later).
> 4. Slide a finger around the wheel to scroll, press the centre button to select, and tap MENU to go back.
> 5. Choose Music > Songs, pick a song, then press the centre button on Now Playing to switch between the seek bar and star rating, and turn the wheel to change the volume. Tap the bottom of the wheel to play or pause. Playback continues in the background with a notification and lock-screen controls.
>
> The app works fully offline: it has no internet permission, no ads and no in-app purchases. It is a paid app (one-time price); there is nothing else to unlock.

## 2. App content > Foreground service permissions (Media playback)

- **Foreground service type:** Media playback (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`)
- **Description of how the app uses it:**

> The app plays the user's own audio files. When playback starts, a foreground service (PlaybackService, an AndroidX Media3 MediaSessionService) keeps the music playing while the screen is off or another app is in front, and shows the standard media notification with play, pause, next and previous. Without it Android would stop playback as soon as the user leaves the app. The service runs only while music is playing and stops when the user pauses and dismisses the notification.

- **Video (required):** an unlisted video of about 30 seconds showing:
  1. Open the app and start a song.
  2. Press Home and open another app while the music keeps playing.
  3. Pull down the notification shade and show the media controls; tap pause, then play.
  4. Lock the screen and show the lock-screen controls.
  Set the video to Unlisted and paste its link.

## 3. Short answers if Play asks

- **Why does the app request READ_MEDIA_AUDIO (READ_EXTERNAL_STORAGE up to Android 12)?** To list and play the audio files the user stores on the phone and to show their album art and track details. It is the app's core function. Nothing is uploaded.
- **Why POST_NOTIFICATIONS?** To show the playback controls while music plays.
- **Does the app collect or share user data?** No. It has no internet permission, no accounts, no ads and no analytics.
- **Does the app access call recordings or messaging-app audio?** No. It deliberately hides audio from call-recording folders and WhatsApp folders from the library.
