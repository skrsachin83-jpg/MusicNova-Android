# Stage 3 — MusicNova live wallpaper

## Implementation

- Registers `MusicWallpaperService` as an Android live wallpaper service with the required bind permission and XML metadata.
- Adds a process-local `StateFlow` bridge from `PlaybackService` to wallpaper engines. The player publishes the active artwork URL, album palette, track metadata and the current LRCLIB lyric line.
- Draws a palette-tinted gradient, blurred album artwork and one floating lyric line. Android 12+ uses `RenderEffect`; API 26–30 use a downscaled, filtered bitmap fallback.
- Wallpaper rendering runs only while visible, is capped at approximately 30 FPS, and removes frame callbacks and state collection when hidden.
- Adds Settings → Set as wallpaper and launches `WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER`.

When playback is idle, the last published palette/artwork remains available to the wallpaper; a fresh install starts with a default gradient.

## Changed files

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/musicnova/app/MainActivity.kt`
- `app/src/main/java/com/musicnova/app/PlaybackService.kt`
- `app/src/main/java/com/musicnova/app/WallpaperPlaybackState.kt`
- `app/src/main/java/com/musicnova/app/MusicWallpaperService.kt`
- `app/src/main/java/com/musicnova/app/MusicNovaSettingsScreen.kt`
- `app/src/main/res/xml/music_wallpaper.xml`
- `app/src/main/res/values/strings.xml`

## Test steps

1. Build and install the debug APK on an API 26–30 device/emulator and an API 31+ device/emulator.
2. Start a playable track in MusicNova, then open Settings → Set as wallpaper and select MusicNova.
3. Verify the wallpaper displays the track artwork with a palette tint and updates to the current synced lyric line as playback advances.
4. Pause playback and verify the last artwork/theme remains. Force-stop/relaunch the app and verify the wallpaper falls back gracefully to its default gradient until a track is published again.
5. Switch away from the wallpaper preview/home screen and verify rendering stops; return and verify it resumes.
6. Run the repository's Android CI build and confirm the PR check succeeds.

## Notes

- LRCLIB may not have synced lyrics for every track; in that case the wallpaper displays the track title instead of inventing a lyric.
- The player-to-wallpaper bridge is process-local and intended for the current app/player service process.

CI is defined in `.github/workflows/android-build.yml`; the PR build workflow is configured for pull requests targeting `main`.
