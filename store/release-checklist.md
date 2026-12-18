# Release checklist (Google Play)

## Build
- JDK 17, Android SDK platform 36 + build-tools 35 (Gradle downloads the rest). AGP 8.11.1, Gradle 8.13, targetSdk 36 (Play requires API 36 for new apps from 31 Aug 2026).
- Signing: keep `keystore.properties` and `upload-keystore.jks` OUTSIDE the repo, in `<home>/ipAudioPlayer-signing/` (or set env `KEYSTORE_PROPERTIES`).
  BACK THIS FOLDER UP (cloud drive + USB). If you lose the upload key you must ask Play support to reset it.
- Build: `gradlew bundleRelease` -> `app/build/outputs/bundle/release/app-release.aab` (upload this to Play)
  and `gradlew assembleRelease` -> `app-release.apk` (for installing on a phone).
- v1.1.0 (versionCode 2) adds Streaming Mode. Before uploading, redo: privacy policy (done 23 Nov 2026), Data safety (no change: still "No data collected"), listing text, and re-publish the policy pages (docs/). The notification listener service needs this note ready for review: "Streaming Mode mirrors the title, artwork and playback state of the user's other music apps and sends play, pause, skip and seek commands back. It is optional, off by default, and nothing leaves the device."
- Bump `versionCode` (integer, +1 every upload) and `versionName` in `app/build.gradle.kts`. Also update "Version" in the About page (`PodState.kt`).

## Play Console - one-time setup
1. Create the developer account (one-time US$25 fee) and verify identity.
2. Create app: name, default language, App (not game), **Free** (a free app can never be made paid later). Set up the payments profile (bank + tax details) and add testers as license testers.
3. App access: no login needed. Ads: none.
4. Content rating questionnaire (see listing.md).
5. Target audience: 13+ / general, not designed for children.
6. Data safety: see data-safety.md.
7. Privacy policy: hosted as static pages (Cloudflare Workers, files from `docs/`). Paste https://ipaudiophile.in/stream/privacy. To update the pages, edit `store/*.md`, regenerate `docs/`, and redeploy the worker with the new files. Keep this URL online as long as the app is listed.
8. Foreground service declaration: type "Media playback" - the app plays music in the background with a notification.
9. Store listing: text from listing.md, icon `store/icon-512.png`, feature graphic `store/feature-graphic-1024x500.png`, phone screenshots from `store/screenshots/`.
10. Play App Signing: accept (Play holds the app signing key; you keep the upload key).

## Testing track (new personal accounts)
- Closed testing with at least 12 testers opted in for 14 continuous days before you can apply for production. Check the current rule in Play Console.

## Before every release
- Test the release build on a real phone: first-run guide, permission prompt, playback (screen on and off), notification controls, Album Flow, Settings, reset.
- Do NOT use the words iPod / Apple / Cover Flow / Click Wheel in any text or image.
