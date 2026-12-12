# Sleep Therapy Studio 1.3 – Android upgrade reconstruction

This project reconstructs an Android WebView shell around the HTML/CSS/Three.js assets extracted from the supplied `Sleep_Therapy_Studio_1.2_threejs.apk`.

## Included changes

- Preserves the supplied app web interface, CSS, fonts, and Three.js library.
- Adds an Android foreground playback service and persistent playback notification while the app reports active audio playback.
- Adds native Android Picture-in-Picture entry from the existing PiP button and automatic PiP when the user leaves the app during active audio playback (Android 8.0+).
- Adds a lyrics line below the YouTube video panel and mirrors the app's current automatically retrieved lyric line there.
- Adds a PiP layout mode for the video panel and for audio playback.
- Exposes play/pause callbacks from Android to the existing web player.

## Build

The repository includes `.github/workflows/android-apk.yml`. Run **Actions → Build Sleep Therapy Studio APKs → Run workflow** to build both APK variants. The workflow artifact contains:

- `app-debug.apk`, signed with the standard debug key and installable for testing.
- `app-release-unsigned.apk`, an unsigned release build that must be signed before installation or distribution.

Local build requirements: JDK 17, Android SDK platform 35, Build Tools 35.0.0, Gradle 8.7.

```bash
gradle --no-daemon assembleDebug assembleRelease
```

## Important limitations / validation required

- This is a source reconstruction from an APK, not the original developer's source project. It preserves the packaged web assets but recreates the Android shell.
- YouTube's embedded player can restrict background playback and system PiP depending on the playback path, account, app/device policy, and Android WebView version. PiP is not guaranteed for content that YouTube itself does not permit to play embedded or in the background.
- Android's foreground service keeps the app process eligible for ongoing playback; it cannot guarantee that every WebView/YouTube stream will continue if the WebView or provider pauses it.
- Automatic lyrics are available only when the existing lyrics service finds a matching track and synchronized/plain lyrics. Instrumental sounds and unmatched songs cannot display lyrics that do not exist.
- Test on a real Android device. The project has not been compiled or device-tested in this environment.
- The rebuilt APK uses the same application ID (`com.sleeptherapy84.studio`) but will be signed with a new debug key in GitHub Actions. Android will not install it as an in-place update over an APK signed by a different key. Export app data from the existing app first, then uninstall the old APK and install the new one, or provide the original signing key through a secure CI secret to sign a release build. Never put keystore passwords or private keys in source control or chat.
