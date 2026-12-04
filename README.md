# MusicNova Android

Online music discovery and streaming app for Android. Package: `com.musicnova.app`.

## Stage 1: Now Playing and synced lyrics
- Dark midnight + gold palette: background `#0B0B10`, surface `#16161D`, text `#F5F1E8`, accent `#D9B56E`.
- Compose Now Playing screen with large album artwork, artwork-derived glow, title/artist, persistent like toggle, seek bar and timestamps, shuffle, previous, play/pause, next and repeat.
- AndroidX Palette extracts dominant, vibrant and muted colors from album artwork. Compose animates palette transitions when the track artwork changes.
- Three-line lyrics preview opens a full synced lyrics screen.
- LRCLIB lookup uses the documented `/api/get` endpoint with track title, artist and duration. LRC timestamps are parsed and highlighted against Media3 playback position at approximately 100 ms intervals; the lyrics list follows the active line.
- Lyrics responses are cached in the app cache directory for up to seven days. The full lyrics view includes A-/A+ text controls, `Lyrics not available` fallback and `Lyrics: LRCLIB` credit.

## Music catalog and external platforms
- Audius is the in-app independent-music source. Track streamability and gating metadata are checked before playback.
- Regional-language and genre search chips remain available.
- Other music services are opened through their official search pages/apps. Their subscriptions, playback, ads, regional availability and terms remain under each provider's control.

## Build and test
- JDK 17, Android Gradle Plugin 8.7.3, Gradle 8.9, compile SDK 35.
- GitHub Actions builds and uploads a debug APK on pull requests targeting `main`.
- Test on a device: search and play a track with artwork; verify palette transition, like persistence, seek/transport controls, lyrics preview, synced highlight/auto-scroll, font-size controls, no-lyrics fallback and cached second load.

## Limitations
- LRCLIB coverage varies by track; not every song has synced lyrics.
- Plain lyrics, when supplied without synced timestamps, are displayed as a readable fallback and cannot be time-accurate.
- The Palette API uses artwork colors when the artwork can be loaded; fallback colors are used otherwise.
- Device playback and network behavior must be verified on a physical Android device before release.


## Multi-platform music discovery
- The Platforms tab includes official search destinations for YouTube, YouTube Music, SoundCloud, Audiomack and Spotify, plus other catalog destinations.
- The current integration opens the provider's official app/site search with the user's encoded query. It does not claim to merge private provider catalogs into one in-app feed.
- MusicNova does not scrape provider websites, extract stream URLs, bypass DRM, or download/re-host copyrighted tracks. Playback, ads, subscriptions, offline access and regional restrictions remain controlled by each provider.
- Audius remains the current in-app independent-music source. Other providers require their approved developer APIs, app registration/credentials and any required commercial permissions before their catalog metadata can be aggregated in-app. API access is not assumed.
- Offline downloads must be implemented only for tracks whose provider/API explicitly grants downloadable media and whose license permits it.

- Home catalog headings explicitly identify the in-app trending/search results as Audius, so users can distinguish playable in-app tracks from external provider searches.


## Bulk music catalog loading
- Home starts with Audius trending tracks plus Jamendo's official trending chart when the Jamendo client ID is configured.
- Each catalog batch requests up to 50 Audius tracks and 100 Jamendo tracks. Use **Load 150 more tracks** in Home or Search to fetch the next pages; the sources may return fewer playable tracks.
- Both integrations use documented offset pagination. The app deduplicates by source-qualified track ID and keeps the existing list while appending the next page.
- Audius results are filtered for streamability and gated tracks are excluded. Jamendo playback remains subject to its API terms and each track's licence.
- This is metadata discovery plus provider-authorized streaming, not a bulk MP3 downloader or a permanent mirror of either provider's catalogue. The visible in-memory list is not a promise that every track remains available indefinitely.

## Online-only library and playback
- Library is online-only: Favorites, Room-backed Playlists, and the latest 100 play events.
- Playlist entries persist only a provider source and provider track identifier; no audio files are copied or stored.
- Supported in-app catalogs: Audius, Jamendo and Internet Archive public audio metadata/download streams. Internet Archive uses its documented Advanced Search and Metadata endpoints; only publicly accessible audio files are considered.
- Up Next exposes the active Media3 queue with remove and move controls.
- Local device music browsing and audio-library permissions are not included.
- Offline playback is not supported. When a stream cannot be reached, the player reports that the connection/stream is unavailable and offers retry; a refreshed stream URL may be resolved for supported sources.
- Manual test: with network access, search and play one track from each provider; toggle Favorite and restart the app; create, rename and delete a playlist; add/remove each provider track; confirm Recently Played retains no more than 100 play events; open Up Next, reorder and remove items; disable network and confirm the offline error/retry state; confirm Android app permissions contain no READ_MEDIA_AUDIO or READ_EXTERNAL_STORAGE.
