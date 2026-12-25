package com.xp2z.backbeat

import android.graphics.Bitmap
import android.graphics.Color

/** Scales a cover bitmap down to MatrixRenderer.COVER_SIZE^2 luminance values (0..255). */
object CoverSampler {

    fun luminance(cover: Bitmap): IntArray? = runCatching {
        val size = MatrixRenderer.COVER_SIZE
        val source = if (cover.config == Bitmap.Config.HARDWARE) {
            cover.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            cover
        }
        val scaled = Bitmap.createScaledBitmap(source, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        if (scaled !== source) scaled.recycle()
        if (source !== cover) source.recycle()
        IntArray(pixels.size) { i ->
            val p = pixels[i]
            (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
        }
    }.getOrNull()
}
