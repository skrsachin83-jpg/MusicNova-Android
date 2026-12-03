package com.musicnova.app

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class AlbumPalette(
    val dominant: Color,
    val vibrant: Color,
    val muted: Color
) {
    companion object {
        val Default = AlbumPalette(
            dominant = Color(0xFF25202B),
            vibrant = Color(0xFFD9B56E),
            muted = Color(0xFF756B5D)
        )

        fun from(bitmap: Bitmap): AlbumPalette {
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            return AlbumPalette(
                dominant = Color(palette.dominantSwatch?.rgb ?: Default.dominant.toArgb()),
                vibrant = Color(palette.vibrantSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: Default.vibrant.toArgb()),
                muted = Color(palette.mutedSwatch?.rgb ?: palette.darkMutedSwatch?.rgb ?: Default.muted.toArgb())
            )
        }
    }
}

object MusicNovaColors {
    val Background = Color(0xFF0B0B10)
    val Surface = Color(0xFF16161D)
    val Text = Color(0xFFF5F1E8)
    val Accent = Color(0xFFD9B56E)
    val SecondaryText = Color(0xFFAAA5A0)
}
