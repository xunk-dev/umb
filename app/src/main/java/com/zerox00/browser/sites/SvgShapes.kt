package com.zerox00.browser.sites

import org.w3c.dom.Element

internal object SvgShapes {
    fun path(node: Element): String? = when (node.tagName) {
        "path" -> node.getAttribute("d").ifEmpty { null }
        "circle" -> ellipse(node, "r", "r")
        "ellipse" -> ellipse(node, "rx", "ry")
        "rect" -> rect(node)
        "polygon" -> node.getAttribute("points").trim().ifEmpty { null }?.let { "M${it}Z" }
        else -> null
    }

    private fun number(node: Element, name: String): Float = node.getAttribute(name).toFloatOrNull() ?: 0f

    private fun ellipse(node: Element, horizontal: String, vertical: String): String? {
        val cx = number(node, "cx")
        val cy = number(node, "cy")
        val rx = number(node, horizontal)
        val ry = number(node, vertical)
        if (rx <= 0f || ry <= 0f) return null
        return "M${cx - rx},${cy}a$rx,$ry 0 1,0 ${rx * 2},0a$rx,$ry 0 1,0 ${-rx * 2},0Z"
    }

    private fun rect(node: Element): String? {
        val x = number(node, "x")
        val y = number(node, "y")
        val w = number(node, "width")
        val h = number(node, "height")
        val r = minOf(number(node, if (node.hasAttribute("rx")) "rx" else "ry"), w / 2, h / 2)
        if (w <= 0f || h <= 0f) return null
        if (r <= 0f) return "M$x,${y}h${w}v${h}h${-w}Z"
        return "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0,1 $r,${r}v${h - 2 * r}a$r,$r 0 0,1 ${-r},$r" +
            "h${2 * r - w}a$r,$r 0 0,1 ${-r},${-r}v${2 * r - h}a$r,$r 0 0,1 $r,${-r}Z"
    }
}
