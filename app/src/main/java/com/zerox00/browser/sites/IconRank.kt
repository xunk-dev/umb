package com.zerox00.browser.sites

import java.net.URI
import kotlin.math.abs

internal object IconRank {
    const val SIDE = 128
    private const val EDGE = 12
    private const val BLURRY_BELOW = 15f
    private val APP_HOSTS = setOf("www", "web", "app", "m", "mobile")
    private val GUESSES = listOf(
        "/apple-touch-icon.png", "/android-chrome-512x512.png", "/android-chrome-192x192.png",
        "/apple-touch-icon-precomposed.png", "/apple-touch-icon-180x180.png",
    )

    fun declared(sizes: String): Int =
        sizes.lowercase().split(' ').mapNotNull { it.substringBefore('x').toIntOrNull() }.maxOrNull() ?: 0

    fun parent(url: String): String? {
        val host = runCatching { URI(url).host }.getOrNull() ?: return null
        val labels = host.split('.')
        if (labels.size < 3 || labels.first() !in APP_HOSTS) return null
        return "https://" + labels.drop(1).joinToString(".") + "/"
    }

    fun guesses(url: String): List<String> =
        GUESSES.mapNotNull { path -> runCatching { URI(url).resolve(path).toString() }.getOrNull() }
            .filter { it.startsWith("https://") }

    fun blurry(input: IntArray): Boolean {
        val low = input.min()
        val range = input.max() - low
        val gray = if (range < 4) input else IntArray(input.size) { (input[it] - low) * 255 / range }
        val half = SIDE / 2
        val small = FloatArray(half * half) { i ->
            val x = i % half * 2
            val y = i / half * 2
            (gray[y * SIDE + x] + gray[y * SIDE + x + 1] + gray[(y + 1) * SIDE + x] + gray[(y + 1) * SIDE + x + 1]) / 4f
        }
        fun at(x: Int, y: Int) = small[y.coerceIn(0, half - 1) * half + x.coerceIn(0, half - 1)]
        var lost = 0f
        var edges = 0
        for (y in 0 until SIDE - 1) for (x in 0 until SIDE - 1) {
            val here = gray[y * SIDE + x]
            if (abs(here - gray[y * SIDE + x + 1]) <= EDGE && abs(here - gray[(y + 1) * SIDE + x]) <= EDGE) continue
            val sx = (x - 0.5f) / 2f
            val sy = (y - 0.5f) / 2f
            val x0 = kotlin.math.floor(sx).toInt()
            val y0 = kotlin.math.floor(sy).toInt()
            val fx = sx - x0
            val fy = sy - y0
            val back = (at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx) * (1 - fy) +
                (at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx) * fy
            lost += abs(here - back)
            edges++
        }
        return edges == 0 || lost / edges < BLURRY_BELOW
    }

    fun score(width: Int, height: Int, blurry: Boolean, maxSide: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val short = minOf(width, height)
        val long = maxOf(width, height)
        val real = if (blurry) minOf(short, 64) else minOf(short, maxSide)
        return real * short / long * short / long
    }
}
