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
