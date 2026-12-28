package com.zerox00.browser.sites

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

internal object IconDisc {
    fun fitted(source: Bitmap): Bitmap {
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val fit = IconFit.of(pixels, source.width, source.height)
        val out = Bitmap.createBitmap(fit.side, fit.side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        fit.plate?.let(canvas::drawColor)
        val inset = fit.side * (1f - fit.scale) / 2f
        canvas.translate(inset, inset)
        canvas.scale(fit.scale, fit.scale)
        val place = RectF(
            -fit.left.toFloat(), -fit.top.toFloat(),
            (source.width - fit.left).toFloat(), (source.height - fit.top).toFloat(),
        )
        canvas.drawBitmap(source, null, place, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }
}
