# MusicNova multi-platform integration plan

## Goal

Provide one MusicNova search experience that can show provider-attributed results from approved services, while keeping playback and offline access within each provider's documented API permissions and licenses.

## Current implementation

- The Platforms tab launches official search URLs for YouTube, YouTube Music, SoundCloud, Audiomack and Spotify.
- Audius is the current in-app catalog and playback provider.
- The Home catalog labels its results as Audius.
- This is not yet a unified in-app metadata feed from all five services.

## Provider capability and prerequisites

| Provider | Official integration path | What MusicNova can safely plan for | Prerequisite / limitation |
|---|---|---|---|
| YouTube | YouTube Data API v3 | Search video metadata, channel/title/artwork and open the original YouTube video using its official URL | Google Cloud project + YouTube Data API key/OAuth as required. Search quota is limited. The Data API is not a general music-audio streaming/download API. |
| YouTube Music | Official YouTube Music app/site search | Open the official YouTube Music search and playback experience | Do not assume a separate public YouTube Music catalog/streaming API. Do not scrape the site or extract stream URLs. |
| SoundCloud | Official SoundCloud API | Search tracks and show metadata; play only when the API returns access explicitly marked playable and the API terms permit the playback path | Registered app and OAuth 2.1/PKCE token flow. Handle 401/403/429 and non-playable tracks. |
| Audiomack | Official Audiomack Data API v1 | Search/catalog metadata and provider-authorized playback/deep links where the API and rights allow | Developer/app credentials and OAuth 1.0a. Download/offline availability must be checked per track and API terms. |
| Spotify | Spotify Web API | Search catalog metadata, artwork, artist/album details and open the Spotify track | Spotify developer app and OAuth. Use Authorization Code with PKCE for a native app; do not embed a client secret in the APK. Web API metadata access is not permission to download or re-host Spotify audio. |

## Architecture for the next implementation stage

1. Add a common `MusicSearchResult` model containing provider ID, provider name, title, artist, artwork, duration (optional), canonical provider URL, and capabilities.
2. Add one adapter per provider. Each adapter must return only metadata and playback capabilities allowed by that provider.
3. Run adapters concurrently with per-provider timeout, cancellation, pagination and rate-limit handling. A provider failure must not erase successful results from other providers.
4. Deduplicate conservatively using normalized title + artist while preserving each provider's source link.
5. Keep playback routing provider-specific. Never feed a Spotify/YouTube/SoundCloud page URL to Media3 as if it were a direct audio stream.
6. Show clear source attribution and an explicit Open in provider action for sources whose APIs do not grant in-app playback.
7. Store API secrets only on a controlled backend. Native app builds must not contain client secrets. Public API keys must be restricted and quota-monitored.
8. Offline downloads are out of scope unless the provider explicitly exposes a download capability and the relevant rights/terms permit it. No generic downloader.

## Security and compliance requirements

- No HTML scraping, unofficial endpoints, hidden stream extraction, DRM bypass, paywall bypass or re-hosting of copyrighted streams.
- Do not treat a search result as playable until the provider's API explicitly grants that capability.
- Respect attribution, regional restrictions, rate limits, token expiry, provider branding and API terms.
- If a provider API is unavailable or credentials are not configured, keep its official search link available and show an honest unavailable state.

## Official developer documentation

- YouTube Data API: https://developers.google.com/youtube/data
- YouTube search.list: https://developers.google.com/youtube/v3/docs/search/list
- Spotify Web API: https://developer.spotify.com/documentation/web-api
- Spotify authorization: https://developer.spotify.com/documentation/web-api/concepts/authorization
- SoundCloud API guide: https://developers.soundcloud.com/docs/api/guide
- SoundCloud API explorer: https://developers.soundcloud.com/docs/api/explorer/
- Audiomack API docs: https://audiomack.com/data-api/docs

## Build status

The GitHub Actions Android Build run for the earlier multi-platform commit completed successfully, including the debug APK build and artifact upload. The later source-label clarification and this planning document have not yet been covered by a new successful run. Device playback still requires physical-device testing.
