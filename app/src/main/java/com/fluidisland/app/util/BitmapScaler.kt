package com.fluidisland.app.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

/**
 * Downsamples album art and notification icons strictly to stay well beneath
 * Android 17's enforced RAM-based runtime memory limits.
 */
object BitmapScaler {

    fun downsample(source: Bitmap?, maxDimPx: Int = 128): Bitmap? {
        if (source == null || source.isRecycled) return null
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return null
        if (w <= maxDimPx && h <= maxDimPx) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxDimPx.toFloat() / maxOf(w, h).toFloat()
        val dstW = (w * ratio).toInt().coerceAtLeast(1)
        val dstH = (h * ratio).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(source, dstW, dstH, true)
        } catch (_: Exception) {
            null
        }
    }

    fun drawableToSmallBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap? {
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return downsample(drawable.bitmap, sizePx)
            }
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
