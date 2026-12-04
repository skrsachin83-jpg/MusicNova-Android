# MusicNova Android

Ivory + Champagne Gold Android music player built with Kotlin, Jetpack Compose and AndroidX Media3.

## Features

- **Home:** discover and stream playable, non-gated tracks from the Audius catalog through Media3.
- **My Library:** scan audio indexed by Android MediaStore, search the device library, sort by title, artist or recently added, and play local audio.
- **Unified playback:** Audius streams and local audio files use the same Media3 ExoPlayer instance and queue.
- **Playback controls:** next, previous, shuffle and repeat controls; MediaSession notification and lock-screen controls; playback can continue when the screen is off.
- **Platforms:** shortcuts to official music provider apps and websites.
- **Album art:** source artwork is shown when available; local artwork is read from Android's media index.
- **Adaptive launcher icon:** Android adaptive icon resources for launcher and round launcher variants.

## Local audio privacy and permissions

MusicNova reads audio metadata exposed by Android MediaStore. It requests:
- `READ_MEDIA_AUDIO` on Android 13 (API 33) and newer.
- `READ_EXTERNAL_STORAGE` on Android 12L (API 32) and older.

The app does not upload, copy, or modify local audio files. Revoking the permission prevents library scanning; online Audius playback remains available.

## Legal sources and limitations

- **Audius:** MusicNova uses the official Audius API for tracks that the service marks streamable and not stream-gated. Catalog availability, artist settings, region and network conditions can change. This catalog does not guarantee mainstream label or Bollywood releases.
- **Device library:** local files are selected from the Android MediaStore index and remain on the user's device. MusicNova does not distribute or provide copyrighted files.
- **Platforms tab:** provider entries open official provider apps or websites. They are handoffs, not integrations that play another provider's subscription catalog inside MusicNova. Provider accounts, subscriptions, ads, availability and terms are controlled by those providers.
- MusicNova does not scrape websites, extract audio from video platforms, bypass DRM, bypass advertisements or unlock paid catalogs.
- Audio quality and uninterrupted playback depend on the source file/stream, network, device and Android background-execution policies. OEM battery restrictions may still affect background playback.
- The app does not guarantee access to every song, a fixed bitrate, or permanent availability of third-party streams.

## Build

Open the repository in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the app module. GitHub Actions runs `gradle --no-daemon assembleDebug` for pushes and pull requests targeting `main`.
