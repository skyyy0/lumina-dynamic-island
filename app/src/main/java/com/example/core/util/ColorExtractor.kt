package com.example.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

object ColorExtractor {

    fun extractVibrantColor(bitmap: Bitmap?, fallbackArgb: Long = 0xFF38BDF8L): Long {
        if (bitmap == null || bitmap.isRecycled) return fallbackArgb
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
            var bestColor = fallbackArgb.toInt()
            var bestScore = -1f
            val hsv = FloatArray(3)
            for (y in 2 until 22) {
                for (x in 2 until 22) {
                    val pixel = scaled.getPixel(x, y)
                    if (Color.alpha(pixel) < 128) continue
                    Color.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val valBright = hsv[2]
                    // Prefer lively saturated mid-bright hues for Liquid Glass rim glow
                    if (valBright < 0.18f) continue
                    val score = sat * 1.6f + (1f - kotlin.math.abs(valBright - 0.68f))
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = pixel
                    }
                }
            }
            if (scaled != bitmap) scaled.recycle()
            // Lift dark colors slightly so rim glow looks optical on obsidian
            Color.colorToHSV(bestColor, hsv)
            hsv[2] = hsv[2].coerceAtLeast(0.62f)
            hsv[1] = hsv[1].coerceIn(0.28f, 0.92f)
            Color.HSVToColor(255, hsv).toLong() and 0xFFFFFFFFL
        }.getOrDefault(fallbackArgb)
    }

    fun drawableToBitmap(drawable: Drawable?, maxSizePx: Int = 96): Bitmap? {
        if (drawable == null) return null
        return runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                val ratio = minOf(maxSizePx.toFloat() / src.width, maxSizePx.toFloat() / src.height, 1f)
                val w = (src.width * ratio).toInt().coerceAtLeast(1)
                val h = (src.height * ratio).toInt().coerceAtLeast(1)
                return Bitmap.createScaledBitmap(src, w, h, true)
            }
            val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
            val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }
}
