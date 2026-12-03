# MusicNova Android

Luxury Ivory + Champagne Gold online music streaming app.

## Current direction
- Online music discovery and streaming through the Audius open music catalog.
- Search tracks and artists; browse trending tracks.
- Direct online playback through Media3 ExoPlayer and background MediaSessionService.
- No requirement to select or download MP3 files stored on the phone.
- Free Audius API access is used for catalog requests; rate limits and provider availability apply.
- Track availability, audio quality, and streaming permissions are determined by each catalog track and Audius/provider rules.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the `app` module. GitHub Actions also builds a debug APK.

## Current limitations
- This is an early online-streaming implementation; it must pass CI and be tested on a physical Android device before being called release-ready.
- The catalog is independent/open music, not a licensed copy of every mainstream Bollywood or international label release.
- No guarantee of a fixed bitrate: source encoding and network conditions determine actual audio quality.
- Artwork, playlists, account sync, favorites persistence, and advanced recommendations remain to be implemented.
- Audius API terms and individual track rights/availability must be respected.
