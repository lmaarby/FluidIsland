package com.fluidisland.app.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette

object ColorExtractor {
    fun extractVibrantAccent(bitmap: Bitmap?, fallback: Color = Color(0xFF38BDF8)): Color {
        if (bitmap == null || bitmap.isRecycled) return fallback
        return try {
            val palette = Palette.from(bitmap).maximumColorCount(12).generate()
            val swatch = palette.vibrantSwatch
                ?: palette.lightVibrantSwatch
                ?: palette.dominantSwatch
            if (swatch != null) Color(swatch.rgb) else fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
