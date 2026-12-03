# Stage 4 — Local music library

## Implementation

- Declares `READ_MEDIA_AUDIO` for Android 13+ and `READ_EXTERNAL_STORAGE` through API 32.
- Shows an in-app permission rationale before launching the runtime permission request. Includes a route to app settings after denial.
- Reads device audio metadata from `MediaStore.Audio.Media`: title, artist, album, duration, media ID, album ID and containing folder.
- Extracts embedded artwork with `MediaMetadataRetriever` into the app cache; falls back to the MediaStore album-art content URI when no embedded picture exists.
- Adds Songs, Albums, Artists and Folders views, shared search, refresh and Shuffle all.
- Plays local content URIs through the existing Media3 `PlaybackService` / `MediaSessionService`. Queue items carry title, artist, album and artwork metadata.
- Uses the existing LRCLIB lookup (title + artist + actual player duration) and album Palette pipeline. Wallpaper and palette loaders now support local `content://` and `file://` artwork URIs.
- Adds repeat Off → All → One cycling; previous/next and seek remain Media3 queue operations.
- No audio is downloaded, scraped, uploaded or re-hosted. Only embedded artwork is extracted from local files to the app cache for display.

## Changed files

- `.github/workflows/android-build.yml`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/musicnova/app/MainActivity.kt`
- `app/src/main/java/com/musicnova/app/LocalMusicRepository.kt` (new)
- `app/src/main/java/com/musicnova/app/LocalMusicLibraryScreen.kt` (new)
- `app/src/main/java/com/musicnova/app/PlaybackService.kt`
- `app/src/main/java/com/musicnova/app/MusicWallpaperService.kt`
- `app/src/main/res/values/strings.xml`

## Test steps

1. Install on Android 13+ and Android 8–12 devices/emulators.
2. Open Library. Verify the rationale appears before the Android permission dialog; grant audio access and verify local tracks populate.
3. Deny permission and verify the rationale remains available and Open app settings navigates to app details.
4. Verify Songs, Albums, Artists and Folders group the local MediaStore catalogue; test search and refresh.
5. Tap a song and verify local playback through the existing MediaSessionService. Verify queue next/previous, seek, repeat Off/All/One and shuffle.
6. Verify embedded cover art appears; test a file without embedded art to confirm MediaStore album-art fallback.
7. Verify LRCLIB lookup uses title, artist and player-reported duration; verify album Palette updates the UI and live wallpaper for local content URIs.
8. Run the Android Build workflow and confirm the debug APK artifact is uploaded.

## CI

The Android Build workflow now runs for `main` and `feature/**` branch pushes and pull requests, so this stacked PR can be checked without retargeting it to `main`.
