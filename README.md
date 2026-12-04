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


## Library, playlists and queue
- The device library uses Android MediaStore and the platform audio permission: `READ_MEDIA_AUDIO` on Android 13+, or `READ_EXTERNAL_STORAGE` on Android 12L and earlier.
- Songs, Artists, Albums and Folders views, search, Shuffle all and lazy list rendering are supported. A MediaStore ContentObserver triggers a debounced rescan when audio changes. The query and metadata work run on an IO dispatcher; embedded-art extraction is not performed for every row so large libraries avoid synchronous per-track decoding.
- Room stores playlist definitions, track references, favorites and a capped Recently Played history (latest 100). Playlist tracks store provider/source identifiers and local content URIs plus display metadata only; MusicNova does not copy or store audio bytes.
- Create, rename and delete playlists. The current Audius, Jamendo or local track can be added from Now Playing; tracks can be removed from a playlist.
- Favorites are shown in Library → Collections. The existing SharedPreferences like state is retained for compatibility; newly liked tracks are also indexed in Room for the Favorites list.
- Recently Played is ordered by last play time and pruned to 100 unique source-qualified tracks.
- Up Next shows the active Media3 queue and supports play, remove and move up/down. The queue remains in the existing MediaSessionService player.

## Playback resilience
- MediaSessionService configures media audio focus, handles becoming-noisy events and keeps the Media3 session available for notification and lock-screen controls.
- When an Audius or Jamendo stream fails, the service makes one source-specific URL refresh attempt using the provider API. If refresh fails, it skips to the next queued item; local file failures also skip rather than attempting network resolution.
- If the connection or provider is unavailable, playback may stop after queued tracks fail. The app shows a connection/unavailable message; it does not promise offline playback for online sources.

## Library privacy and limits
- MediaStore metadata and local content URIs remain on device. No audio files are uploaded, copied into the app database, downloaded from Audius/Jamendo, or re-hosted.
- Playlists and favorites are local to this app installation; cloud sync/account backup is not included.
- MediaStore notifications are debounced. Very large libraries still require a metadata scan after a change, but lists use lazy rendering and group aggregates are memoized.
- Audius and Jamendo availability and stream URLs are controlled by their services. An expired or unavailable stream may be skipped. Jamendo API access and each track's licence remain subject to Jamendo's terms; no third-party catalogs, scrapers, yt-dlp, DRM bypass or ad bypass are used.
