# MusicNova bulk catalog loading

## Behavior
- The Home feed loads the Audius trending page and Jamendo's official track chart page (Jamendo requires the configured `JAMENDO_CLIENT_ID`).
- Each tap on **Load 150 more tracks** requests the next page from both sources: up to 50 Audius records and 100 Jamendo records. Actual playable counts can be lower because gated/non-streamable or malformed records are skipped.
- Search and genre queries use the same offset paging. The current list is appended to, and source-prefixed IDs prevent cross-provider ID collisions and duplicates.
- If one source is unavailable, results from the other source can still be shown. Pagination continues only while a source reports a full page.
- The user initiates each additional batch; there is no unbounded background crawl.

## Rights and availability
- Audius streamability and gating flags are checked before a track is shown for playback.
- Jamendo stream URLs are used only through the API response. Review the current Jamendo API terms and the individual track licence before commercial use. Jamendo's free API access may be non-commercial.
- This feature does not scrape services, extract protected audio, bypass DRM, download MP3s in bulk, or re-host third-party copyrighted recordings.
- A large searchable independent-music catalogue is not the same as a licensed mainstream label catalogue. Older Bollywood and other commercial recordings require a separate agreement with the relevant rights holders or a licensed provider.

## Manual verification
1. Configure the GitHub Actions secret `JAMENDO_CLIENT_ID` to enable Jamendo; without it, Audius remains available.
2. Open Home and verify Audius trending and (when configured) Jamendo chart results display source labels.
3. Tap **Load 150 more tracks** and verify new records append without duplicate source IDs.
4. Search for a genre or artist and repeat pagination.
5. Confirm Jamendo is skipped cleanly when the secret is blank and Audius results still work.
6. Verify actual playback on a physical Android device. CI compilation does not establish live API availability or playback success.
