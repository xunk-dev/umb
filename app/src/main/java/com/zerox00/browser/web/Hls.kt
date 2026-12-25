package com.zerox00.browser.web

import java.net.URL

internal data class Track(val url: String, val rep: String? = null)

internal class Segment(val id: Long, val url: String)

internal class Media(val parts: List<Segment>, val seconds: Int, val header: String?, val ended: Boolean, val locked: Boolean, val whole: Boolean = false)

internal object Hls {
    private val URI = Regex("URI=\"([^\"]+)\"")
    private val SIZE = Regex("RESOLUTION=\\d+x(\\d+)")
    private val GROUP = Regex("[:,]AUDIO=\"([^\"]+)\"")
    private val RATE = Regex("[:,]BANDWIDTH=(\\d+)")

    fun variants(body: String, base: String): List<Quality> {
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val sounds = lines.filter { it.startsWith("#EXT-X-MEDIA:") && "TYPE=AUDIO" in it && URI.containsMatchIn(it) }
        return lines.indices.filter { lines[it].startsWith("#EXT-X-STREAM-INF") }.mapNotNull { i ->
            val path = lines.drop(i + 1).firstOrNull { !it.startsWith("#") } ?: return@mapNotNull null
            val height = SIZE.find(lines[i])?.groupValues?.get(1)?.let { "${it}p" }.orEmpty()
            val rate = RATE.find(lines[i])?.groupValues?.get(1)?.toLongOrNull() ?: 0
            val group = GROUP.find(lines[i])?.groupValues?.get(1)
            val mine = sounds.filter { group != null && "GROUP-ID=\"$group\"" in it }
            val sound = (mine.firstOrNull { "DEFAULT=YES" in it } ?: mine.firstOrNull())?.let { URI.find(it)?.groupValues?.get(1) }
            val audio = sound?.let { Track(URL(URL(base), it).toString()) }
            rate to Quality("$height  ${rate / 1000} kbps".trim(), Track(URL(URL(base), path).toString()), audio)
        }.sortedByDescending { it.first }.map { it.second }
    }

    fun media(body: String, base: String): Media {
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        fun value(tag: String) = lines.firstOrNull { it.startsWith(tag) }?.substringAfter(':')
        fun full(path: String) = URL(URL(base), path).toString()
        val first = value("#EXT-X-MEDIA-SEQUENCE:")?.toLongOrNull() ?: 0
        return Media(
            parts = lines.filterNot { it.startsWith("#") }.mapIndexed { i, path -> Segment(first + i, full(path)) },
            seconds = value("#EXT-X-TARGETDURATION:")?.toIntOrNull() ?: 4,
            header = value("#EXT-X-MAP:")?.let { URI.find(it)?.groupValues?.get(1) }?.let { full(it) },
            ended = "#EXT-X-ENDLIST" in lines,
            locked = lines.any { (it.startsWith("#EXT-X-KEY") && "METHOD=NONE" !in it) || it.startsWith("#EXT-X-BYTERANGE") },
        )
    }
}
