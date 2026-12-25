package com.zerox00.browser.sites

import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

data class VectorShape(val path: String, val color: Int, val evenOdd: Boolean)

data class VectorIcon(val x: Float, val y: Float, val width: Float, val height: Float, val shapes: List<VectorShape>)

object SvgIcon {
    private const val LIMIT = 64 * 1024
    private val ignored = setOf("title", "desc", "metadata")
    private val blocked = listOf("transform", "style", "class", "stroke", "opacity", "fill-opacity", "clip-path", "mask")

    fun parse(text: String): VectorIcon? {
        if (text.length > LIMIT || "<!DOCTYPE" in text || "<!ENTITY" in text) return null
        return try {
            val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            read(builder.parse(text.byteInputStream()).documentElement)
        } catch (e: Exception) {
            null
        } catch (e: StackOverflowError) {
            null
        }
    }

    private fun read(root: Element): VectorIcon? {
        if (root.tagName != "svg") return null
        val box = root.getAttribute("viewBox").trim().split(Regex("[\\s,]+")).mapNotNull { it.toFloatOrNull() }
        if (box.size != 4 || box[2] <= 0f || box[3] <= 0f) return null
        val shapes = mutableListOf<VectorShape>()
        if (!walk(root, "#000000", false, shapes) || shapes.isEmpty()) return null
        return VectorIcon(box[0], box[1], box[2], box[3], shapes)
    }

    private fun walk(node: Element, fill: String, evenOdd: Boolean, out: MutableList<VectorShape>): Boolean {
        if (node.tagName in ignored) return true
        if (blocked.any { node.hasAttribute(it) }) return false
        val paint = node.getAttribute("fill").ifEmpty { fill }
        val odd = node.getAttribute("fill-rule").let { if (it.isEmpty()) evenOdd else it == "evenodd" }
        if (node.tagName == "svg" || node.tagName == "g") {
            val children = node.childNodes
            return (0 until children.length).mapNotNull { children.item(it) as? Element }
                .all { walk(it, paint, odd, out) }
        }
        val path = SvgShapes.path(node) ?: return false
        if (paint == "none") return true
        val color = color(paint) ?: return false
        out += VectorShape(path, color, odd)
        return true
    }

    fun color(value: String): Int? {
        if (value == "white" || value == "currentColor") return -1
        if (value == "black") return 0xFF000000.toInt()
        if (!value.startsWith("#")) return null
        val hex = value.drop(1)
        val full = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
        if (full.length != 6) return null
        return full.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }
    }
}
