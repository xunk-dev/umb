package com.zerox00.browser.web

import org.w3c.dom.Element
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.ceil

private fun Element.kids(tag: String): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }.filter { it.tagName == tag }

private class Rep(val period: Element, val set: Element, val node: Element) {
    val id: String = node.getAttribute("id")
    fun attr(name: String): String = node.getAttribute(name).ifEmpty { set.getAttribute(name) }
}

internal object Dash {
    private val TOKEN = Regex("\\$(RepresentationID|Bandwidth|Number|Time)(?:%0(\\d+)d)?\\$")
    private val CLOCK = Regex("PT(?:([\\d.]+)H)?(?:([\\d.]+)M)?(?:([\\d.]+)S)?")

    private fun root(body: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(body.byteInputStream()).documentElement

    private fun reps(root: Element): List<Rep> {
        val periods = root.kids("Period")
        val period = (if (root.getAttribute("type") == "dynamic") periods.lastOrNull() else periods.singleOrNull()) ?: return emptyList()
        return period.kids("AdaptationSet").flatMap { set -> set.kids("Representation").map { Rep(period, set, it) } }
    }

    private fun locked(body: String) = "<ContentProtection" in body

    fun variants(body: String, url: String): List<Quality> {
        if (locked(body)) return emptyList()
        val all = reps(root(body))
        fun rate(rep: Rep) = rep.attr("bandwidth").toLongOrNull() ?: 0
        fun kind(rep: Rep) = rep.attr("mimeType").ifEmpty { rep.attr("contentType") }
        val sounds = all.filter { kind(it).startsWith("audio") }
        return all.filter { kind(it).startsWith("video") }.sortedByDescending { rate(it) }.map { video ->
            val webm = "webm" in kind(video)
            val audio = sounds.filter { ("webm" in kind(it)) == webm }.maxByOrNull { rate(it) }
            val label = "${video.attr("height")}p  ${rate(video) / 1000} kbps"
            Quality(label, Track(url, video.id), audio?.let { Track(url, it.id) }, webm = webm)
        }
    }

    fun media(body: String, url: String, id: String): Media {
        val root = root(body)
        val rep = reps(root).firstOrNull { it.id == id }
        val none = Media(emptyList(), 4, null, true, true)
        if (rep == null || locked(body)) return none
        var base = URL(url)
        listOf(root, rep.period, rep.set, rep.node).forEach { level ->
            level.kids("BaseURL").firstOrNull()?.let { base = URL(base, it.textContent.trim()) }
        }
        val live = root.getAttribute("type") == "dynamic"
        val templates = listOf(rep.node, rep.set, rep.period).mapNotNull { it.kids("SegmentTemplate").firstOrNull() }
        if (templates.isNotEmpty()) return template(root, rep, templates, base, live)
        val list = rep.node.kids("SegmentList").firstOrNull() ?: rep.set.kids("SegmentList").firstOrNull()
        if (list == null) return Media(listOf(Segment(0, base.toString())), 4, null, true, false, true)
        val parts = list.kids("SegmentURL").mapIndexed { i, item -> Segment(i.toLong(), URL(base, item.getAttribute("media")).toString()) }
        val header = list.kids("Initialization").firstOrNull()?.let { URL(base, it.getAttribute("sourceURL")).toString() }
        return Media(parts, 4, header, !live, live || list.kids("SegmentURL").any { it.hasAttribute("mediaRange") })
    }

    private fun template(root: Element, rep: Rep, templates: List<Element>, base: URL, live: Boolean): Media {
        fun attr(name: String) = templates.firstOrNull { it.hasAttribute(name) }?.getAttribute(name)
        fun fill(pattern: String, number: Long, time: Long) = URL(base, TOKEN.replace(pattern) {
            val value = when (it.groupValues[1]) {
                "RepresentationID" -> rep.id
                "Bandwidth" -> rep.attr("bandwidth")
                "Number" -> number.toString()
                else -> time.toString()
            }
            value.padStart(it.groupValues[2].toIntOrNull() ?: 0, '0')
        }).toString()
        val media = attr("media") ?: return Media(emptyList(), 4, null, true, true)
        val scale = attr("timescale")?.toDoubleOrNull() ?: 1.0
        val start = attr("startNumber")?.toLongOrNull() ?: 1
        val header = attr("initialization")?.let { fill(it, start, 0) }
        val timeline = templates.firstNotNullOfOrNull { it.kids("SegmentTimeline").firstOrNull() }
        val parts = ArrayList<Segment>()
        var seconds = 4
        if (timeline != null) {
            var time = 0L
            timeline.kids("S").forEach { s ->
                time = s.getAttribute("t").toLongOrNull() ?: time
                val length = s.getAttribute("d").toLong()
                seconds = ceil(length / scale).toInt()
                repeat(1 + (s.getAttribute("r").toIntOrNull() ?: 0).coerceIn(0, 100000)) {
                    parts += Segment(time, fill(media, start + parts.size, time))
                    time += length
                }
            }
        } else if (!live) {
            val length = (attr("duration")?.toDoubleOrNull() ?: return Media(emptyList(), 4, null, true, true)) / scale
            val count = ceil(total(root.getAttribute("mediaPresentationDuration")) / length).toInt()
            for (i in 0 until count) parts += Segment(start + i, fill(media, start + i, 0))
        }
        return Media(parts, seconds, header, !live, parts.isEmpty())
    }

    private fun total(text: String): Double {
        val match = CLOCK.find(text) ?: return 0.0
        val (h, m, s) = match.destructured
        return (h.toDoubleOrNull() ?: 0.0) * 3600 + (m.toDoubleOrNull() ?: 0.0) * 60 + (s.toDoubleOrNull() ?: 0.0)
    }
}
