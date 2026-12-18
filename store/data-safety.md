# Play Console - Data safety answers

| Question | Answer |
| --- | --- |
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not applicable (no data collected, no network use) |
| Do you provide a way for users to request that their data is deleted? | Not applicable (no data collected) |

Why: the app reads audio files and artwork on the device only to play them, keeps settings and star ratings in the app's private storage, has no accounts, no ads, no analytics and no network connection. The About screen links and the "Send feedback" link open the browser or the email app (the user writes and sends the email themselves); the app sends no data.

Optional stickers: a picture the user picks with Android's file picker is copied into the app's private storage on the device; it is never uploaded or shared, so nothing is collected.

Permissions shown to users: Music and audio (READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE up to Android 12), Notifications, Foreground service (media playback), Wake lock.
