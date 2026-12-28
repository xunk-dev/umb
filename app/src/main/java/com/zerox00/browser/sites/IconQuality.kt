package com.zerox00.browser.sites

import android.graphics.Bitmap

internal object IconQuality {
    private const val MAX_SIDE = 256

    fun of(bitmap: Bitmap): Int {
        val side = IconRank.SIDE
        val pixels = IntArray(side * side)
        Bitmap.createScaledBitmap(bitmap, side, side, true).getPixels(pixels, 0, side, 0, 0, side, side)
        val blurry = IconRank.blurry(gray(pixels, 0)) && IconRank.blurry(gray(pixels, 255))
        return IconRank.score(bitmap.width, bitmap.height, blurry, MAX_SIDE)
    }

    private fun gray(pixels: IntArray, under: Int) = IntArray(pixels.size) { i ->
        val p = pixels[i]
        val alpha = p ushr 24
        val light = ((p shr 16 and 255) * 3 + (p shr 8 and 255) * 6 + (p and 255)) / 10
        (light * alpha + under * (255 - alpha)) / 255
    }
}
