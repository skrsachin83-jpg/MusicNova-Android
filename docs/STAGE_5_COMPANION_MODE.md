# Stage 5 — Companion mode

## Included
- NotificationListenerService provides Android's authorized entry point for MediaSessionManager active-session access; it never reads notification-posted content.
- MediaSessionManager.getActiveSessions(ComponentName) and MediaController metadata/playback callbacks observe external music sessions.
- Reads title, artist, album, artwork URI/bitmap, duration, PlaybackState.position, playback speed and last-position-update time. Position advances using elapsed realtime while playing.
- Feeds external sessions into the shared Now Playing presentation, LRCLIB lyrics, lock-screen lyrics Activity and WallpaperPlaybackState/live wallpaper.
- Companion UI is read-only: transport, seek, shuffle, repeat and like controls are hidden. No external audio commands are sent.
- Notification text/content is not read or stored.

## Changed files
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/musicnova/app/CompanionPlaybackState.kt` (new)
- `app/src/main/java/com/musicnova/app/CompanionNotificationListenerService.kt` (new)
- `app/src/main/java/com/musicnova/app/LockScreenLyricsActivity.kt` (new)
- `app/src/main/java/com/musicnova/app/MainActivity.kt`
- `app/src/main/java/com/musicnova/app/MusicNovaSettingsScreen.kt`
- `app/src/main/java/com/musicnova/app/NowPlayingScreen.kt`
- `app/src/main/res/values/strings.xml`
- `docs/STAGE_5_COMPANION_MODE.md` (new)

## Test steps
1. Install on Android 8+; open Settings → Companion Mode → Enable Companion mode.
2. Enable MusicNova in Android Notification access; return and verify access shows enabled.
3. Play music in another app that publishes a MediaSession; verify title, artist, album art and duration.
4. Verify position estimation and LRCLIB synced-line highlighting.
5. Open lock-screen lyrics and lock the device; confirm visibility where the device/OEM allows activities over the lock screen.
6. Set MusicNova live wallpaper and verify external album-art palette and lyric line.
7. Confirm no transport/seek/like controls appear and the external app keeps playing uninterrupted.
8. Pause/stop external playback and verify MusicNova returns to its own playback UI.
9. Confirm Android Build CI succeeds and uploads the debug APK artifact.

## Privacy
Notification access is required by Android to enumerate active media sessions. MusicNova reads MediaSession metadata and PlaybackState only; it does not inspect notification callbacks/content or control the external player.
