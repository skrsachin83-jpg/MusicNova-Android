# MusicNova Android

Luxury Ivory + Champagne Gold online music discovery and streaming app.

## MusicNova Free
- The Home screen discovers and streams playable, non-gated tracks from the Audius catalog through Media3.
- Genre/language discovery includes Hindi, Bollywood, Punjabi, Haryanvi, Bhojpuri, Marathi, Bengali, Tamil, Telugu, Kannada, Malayalam, Gujarati, Odia, Assamese, Urdu, Kashmiri, Konkani, Manipuri, Sanskrit, Sindhi, Dogri, Santali, Maithili, Rap/Hip-Hop, English, Pop, Rock, EDM and Devotional.
- No requirement to select or download MP3 files stored on the phone.
- Track artwork is loaded from source metadata when available.
- Free catalog coverage is dependent on catalog availability, artist permissions and each track's streamability. This is not a guarantee of all mainstream label releases.

## Other streaming services
The Platforms tab provides search handoffs to official provider apps/sites for Spotify, YouTube Music, JioSaavn, Amazon Music, Apple Music, SoundCloud, Audiomack, Deezer, Bandcamp, Audius and Jamendo.
- These are external handoffs, not integrations that play third-party subscription catalogs inside MusicNova.
- Each provider controls its own playback, subscription, ads, account login, regional availability and terms.
- MusicNova does not bypass paid access, advertisements, DRM or provider restrictions.
- Audius is also used as the in-app free streaming catalog on Home.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the app module. GitHub Actions also builds a debug APK.

## Current limitations
- The current implementation is an early streaming/discovery build and must pass CI and be tested on a physical Android device before release.
- No fixed bitrate is promised: the source encoding and network conditions determine actual audio quality.
- Playlists, account sync, favorites persistence, and advanced recommendations remain to be implemented.
