# MusicNova Android

Luxury Ivory + Champagne Gold Android music player.

## Starter implementation
- Kotlin + Jetpack Compose UI
- Android document picker for user-selected local MP3/audio files
- Media3 ExoPlayer playback engine
- MediaSessionService for background playback and Android lock-screen/media controls
- Full-screen now-playing view, seek bar, elapsed/total time, and subtle animated gold waveform
- Live Lyrics view placeholder; it explicitly requires timestamped LRC data and does not invent lyrics

## Build
Open the repository in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the `app` module.

## Current limitations
- This is a starter foundation, not a tested/released APK. A local Android Studio build and device test are still required.
- The album cover is a branded gold placeholder; embedded artwork extraction is not implemented yet.
- Real synchronized lyrics require matching timestamped LRC files or a licensed lyrics provider.
- Streaming catalog, search, accounts, playlists, downloads, and production metadata/lyrics integrations are not implemented yet.
- Only audio files selected by the user are played; no copyrighted music is bundled.
