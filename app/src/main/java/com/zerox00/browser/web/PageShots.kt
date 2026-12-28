package com.zerox00.browser.web

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.concurrent.Executors

internal object PageShots {
    private const val WIDTH = 360
    private const val QUALITY = 80
    private val disk = Executors.newSingleThreadExecutor()

    var version by mutableIntStateOf(0)
        private set

    private fun folder(context: Context) = File(context.filesDir, "previews")

    private fun fileName(key: String) = key.replace(Regex("[^A-Za-z0-9#_-]"), "_") + ".jpg"

    fun capture(context: Context, view: WebView, key: String) {
        if (view.width <= 0 || view.height <= 0) return
        val scale = WIDTH.toFloat() / view.width
        val height = minOf((view.height * scale).toInt(), WIDTH * 3 / 2).coerceAtLeast(1)
        val shot = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.RGB_565)
        Canvas(shot).apply {
            scale(scale, scale)
            translate(-view.scrollX.toFloat(), -view.scrollY.toFloat())
            view.draw(this)
        }
        val target = File(folder(context), fileName(key))
        disk.execute {
            runCatching {
                target.parentFile?.mkdirs()
                target.outputStream().use { shot.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
                version++
            }
        }
    }

    fun load(context: Context, key: String): Bitmap? =
        BitmapFactory.decodeFile(File(folder(context), fileName(key)).path)

    fun prune(context: Context, keys: List<String>) {
        val keep = keys.map { fileName(it) }.toSet()
        val dir = folder(context)
        disk.execute { dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() } }
    }
}
