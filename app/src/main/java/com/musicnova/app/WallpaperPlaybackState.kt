package com.musicnova.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WallpaperTrackState(
    val artworkUrl: String? = null,
    val dominantColor: Int = 0xFF171522.toInt(),
    val vibrantColor: Int = 0xFF8065B5.toInt(),
    val mutedColor: Int = 0xFF393044.toInt(),
    val currentLyric: String? = null,
    val title: String? = null,
    val artist: String? = null
)

/** Process-local player -> wallpaper state bridge. Last artwork/theme is intentionally retained. */
object WallpaperPlaybackState {
    private val mutableState = MutableStateFlow(WallpaperTrackState())
    val state: StateFlow<WallpaperTrackState> = mutableState.asStateFlow()

    fun publishTrack(
        artworkUrl: String?,
        dominantColor: Int,
        vibrantColor: Int,
        mutedColor: Int,
        title: String?,
        artist: String?
    ) {
        mutableState.value = mutableState.value.copy(
            artworkUrl = artworkUrl ?: mutableState.value.artworkUrl,
            dominantColor = dominantColor,
            vibrantColor = vibrantColor,
            mutedColor = mutedColor,
            title = title,
            artist = artist,
            currentLyric = null
        )
    }

    fun publishLyric(line: String?) {
        if (mutableState.value.currentLyric != line) {
            mutableState.value = mutableState.value.copy(currentLyric = line)
        }
    }
}
