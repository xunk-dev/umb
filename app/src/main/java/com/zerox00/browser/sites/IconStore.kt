package com.zerox00.browser.sites

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.util.Collections

object IconStore {
    private const val PREFIX = "data:image/png;base64,"
    private const val LIMIT = 512 * 1024
    private const val MAX_SIDE = 512
    private const val FRESH_MS = 7L * 24 * 60 * 60 * 1000
    private const val RACE_MS = 60_000L
    private const val CACHE_SIZE = 24
    const val SHARP_SIDE = 128
    private val bitmaps = lru<Bitmap>()
    private val vectors = lru<VectorIcon>()

    var version by mutableIntStateOf(0)
        private set

    fun has(context: Context, site: Site): Boolean = listOf(file(context, site), vectorFile(context, site))
        .any { it.exists() && System.currentTimeMillis() - it.lastModified() < FRESH_MS }

    fun sharp(context: Context, site: Site): Boolean {
        val vector = vectorFile(context, site)
        if (vector.exists() && System.currentTimeMillis() - vector.lastModified() < FRESH_MS) return true
        val png = file(context, site)
        val fresh = png.exists() && System.currentTimeMillis() - png.lastModified() < FRESH_MS
        return fresh && pngSide(context, site) >= SHARP_SIDE
    }

    fun pngSide(context: Context, site: Site): Int {
        val png = file(context, site).takeIf { it.exists() } ?: return 0
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(png.path, bounds)
        return minOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(0)
    }

    fun prune(directory: File, sites: List<Site>) {
        val keep = sites.map { name(it) }.toSet()
        directory.listFiles()
            ?.filter { it.name.startsWith("icon") && it.nameWithoutExtension !in keep }
            ?.forEach { it.delete() }
    }

    fun key(site: Site): String {
        val host = try {
            URI(site.url).host
        } catch (e: URISyntaxException) {
            null
        }
        return host?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotEmpty() } ?: (site.id + "|" + site.url)
    }

    private fun name(site: Site): String = "icon7_" + key(site).hashCode()

    private fun <T> lru(): MutableMap<String, T> = Collections.synchronizedMap(
        object : LinkedHashMap<String, T>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>): Boolean = size > CACHE_SIZE
        },
    )

    private fun stamp(file: File): String = file.name + ":" + file.lastModified() + ":" + file.length()

    fun vector(context: Context, site: Site): VectorIcon? {
        val file = vectorFile(context, site).takeIf { it.exists() } ?: return null
        val key = stamp(file)
        vectors[key]?.let { return it }
        return SvgIcon.parse(file.readText())?.also { vectors[key] = it }
    }

    fun load(context: Context, site: Site): Bitmap? {
        val png = file(context, site).takeIf { it.exists() } ?: return null
        val key = stamp(png)
        bitmaps[key]?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(png.path, bounds)
        if (!inRange(bounds)) return null
        return BitmapFactory.decodeFile(png.path)?.let(IconDisc::fitted)?.also { bitmaps[key] = it }
    }

    private fun inRange(bounds: BitmapFactory.Options): Boolean =
        bounds.outWidth in 1..MAX_SIDE && bounds.outHeight in 1..MAX_SIDE

    private fun smallEnough(bytes: ByteArray): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return inRange(bounds)
    }

    fun save(context: Context, site: Site, dataUrl: String) {
        if (dataUrl.trimStart().startsWith("<")) return saveVector(context, site, dataUrl)
        if (!dataUrl.startsWith(PREFIX) || dataUrl.length > LIMIT) return
        try {
            val bytes = Base64.decode(dataUrl.substring(PREFIX.length), Base64.DEFAULT)
            if (!smallEnough(bytes) || downgrade(context, site, bytes)) return
            file(context, site).writeBytes(bytes)
            val old = vectorFile(context, site)
            if (System.currentTimeMillis() - old.lastModified() > RACE_MS) old.delete()
            version++
        } catch (e: IllegalArgumentException) {
            return
        } catch (e: IOException) {
            return
        }
    }

    private fun downgrade(context: Context, site: Site, bytes: ByteArray): Boolean {
        val png = file(context, site)
        if (!png.exists() || System.currentTimeMillis() - png.lastModified() >= FRESH_MS) return false
        val next = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return true
        val old = BitmapFactory.decodeFile(png.path) ?: return false
        return IconQuality.of(next) < IconQuality.of(old)
    }

    private fun saveVector(context: Context, site: Site, text: String) {
        if (SvgIcon.parse(text) == null) return
        try {
            vectorFile(context, site).writeText(text)
            version++
        } catch (e: IOException) {
            return
        }
    }

    private fun vectorFile(context: Context, site: Site): File =
        File(context.filesDir, file(context, site).nameWithoutExtension + ".xml")

    private fun file(context: Context, site: Site): File =
        File(context.filesDir, name(site) + ".png")
}
