package com.musicnova.app

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.Bold)
)
val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)
val NotoSansDevanagari = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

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
