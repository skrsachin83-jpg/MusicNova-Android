# MusicNova Android permissions and release signing

## App identity and framework

- Native Android app written in Kotlin with Jetpack Compose.
- Application ID: `com.musicnova.app` (keep this stable for future updates).
- Compile/target SDK: Android 16 / API 36.
- Minimum SDK: 26.

## Declared app permissions

The app manifest intentionally declares only:

- `INTERNET`
- `READ_MEDIA_AUDIO` (needed for the on-device music library on Android 13+)
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `POST_NOTIFICATIONS`
- `WAKE_LOCK`

`READ_EXTERNAL_STORAGE` is declared with `maxSdkVersion=32` for Android 12 and older. Android 13+ uses `READ_MEDIA_AUDIO`.

Manifest merger removal markers are included for SMS, call log, contacts, overlay, package install, all-files access, and package visibility permissions. The Notification Listener service was removed from the app manifest and Companion Mode access UI was removed. This intentionally disables reading other apps' playback metadata in this safer build.

## Inspect the merged release manifest

Run:

```bash
./gradlew :app:processReleaseManifest
```

Android Gradle Plugin 8.10.1 writes the merged manifest under:

```
app/build/intermediates/merged_manifest/release/processReleaseManifest/AndroidManifest.xml
```

Inspect the manifest and verify that no unwanted permissions or NotificationListenerService component remain. CI also runs this task and uploads the merged manifest as an artifact.

## Create a private release keystore

Run this on a trusted computer or secure terminal. Do not commit the keystore or passwords to Git:

```bash
keytool -genkeypair -v \
  -keystore musicnova-release.jks \
  -alias musicnova \
  -keyalg RSA -keysize 4096 -validity 10000
```

Keep `musicnova-release.jks`, its store password, key alias, and key password in a secure backup. Losing this key can prevent future updates from being signed with the same identity.

## Local signed release APK

Place the keystore at `app/musicnova-release.jks` (never commit it), then set environment variables:

```bash
export MUSICNOVA_STORE_FILE=musicnova-release.jks
export MUSICNOVA_STORE_PASSWORD='YOUR_STORE_PASSWORD'
export MUSICNOVA_KEY_ALIAS='musicnova'
export MUSICNOVA_KEY_PASSWORD='YOUR_KEY_PASSWORD'
./gradlew :app:assembleRelease
```

Output:

```
app/build/outputs/apk/release/app-release.apk
```

Verify signing:

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

## GitHub Actions release signing

For CI signing, add repository Actions secrets (Settings -> Secrets and variables -> Actions):

- `MUSICNOVA_KEYSTORE_BASE64`: base64-encoded contents of the JKS file
- `MUSICNOVA_STORE_PASSWORD`
- `MUSICNOVA_KEY_ALIAS`
- `MUSICNOVA_KEY_PASSWORD`

The workflow can then decode the keystore to a temporary runner file and pass the values as environment variables to Gradle. Never put the JKS or passwords in source control, workflow literals, or APK assets.

## Google Play Protect

Removing unnecessary permissions and the Notification Listener service reduces sensitive access, but does not guarantee that Play Protect will allow an internet-sideloaded APK. Test through a Play Console internal testing track, provide an accurate privacy policy and Data safety form, use a stable release signing key, and submit a Play Protect appeal if Google continues to block a clean build. Do not ask users to disable Play Protect.


## Online music sources and licensing

MusicNova combines the official Audius API with the Jamendo API v3.0 for in-app search and playback. Jamendo is queried only when the GitHub Actions secret `JAMENDO_CLIENT_ID` is configured; if it is blank, Jamendo is skipped and Audius continues to work.

Jamendo's free API access is non-commercial. Before monetizing MusicNova, distributing music commercially, or using streams in a revenue-generating service, review Jamendo's current API terms and obtain the appropriate licences/permissions for each track. A public API stream URL is not a blanket commercial music licence.

No scraping, stream-ripping, DRM circumvention, or audio extraction from YouTube, Spotify, JioSaavn, or other third-party services is implemented.
