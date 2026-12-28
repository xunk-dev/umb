package com.zerox00.browser.sites

import kotlin.math.abs
import kotlin.math.hypot

internal class IconFit(val left: Int, val top: Int, val side: Int, val plate: Int?, val scale: Float) {
    companion object {
        private const val SOLID = 200
        private const val NEAR = 28
        private const val EDGE = 0.06f
        private const val CORNER = 0.15f
        private const val SAFE = 0.48f
        private const val ROUND = 0.18f
        private const val TUCKED = 0.8f
        private const val GLYPH = 0.68f

        fun of(pixels: IntArray, width: Int, height: Int): IconFit {
            val box = bounds(pixels, width, height) ?: return IconFit(0, 0, maxOf(width, height), null, 1f)
            val side = maxOf(box[2] - box[0], box[3] - box[1]) + 1
            val left = (box[0] + box[2] + 1 - side) / 2
            val top = (box[1] + box[3] + 1 - side) / 2
            val at = { x: Float, y: Float ->
                val px = left + (x * (side - 1)).toInt()
                val py = top + (y * (side - 1)).toInt()
                if (px in 0 until width && py in 0 until height) pixels[py * width + px] else 0
            }
            val edges = listOf(at(0.5f, EDGE), at(0.5f, 1f - EDGE), at(EDGE, 0.5f), at(1f - EDGE, 0.5f))
            val corners = listOf(at(CORNER, CORNER), at(1f - CORNER, CORNER), at(CORNER, 1f - CORNER), at(1f - CORNER, 1f - CORNER))
            val plate = plateOf(edges + corners)
            if (plate != null) {
                val spills = reach(pixels, width, left, top, side, plate) > SAFE
                return IconFit(left, top, side, plate, if (spills) TUCKED else 1f)
            }
            val filled = (edges + diagonals(at)).all(::solid)
            return IconFit(left, top, side, null, if (filled) 1f else GLYPH)
        }

        private fun diagonals(at: (Float, Float) -> Int): List<Int> =
            listOf(at(ROUND, ROUND), at(1f - ROUND, ROUND), at(ROUND, 1f - ROUND), at(1f - ROUND, 1f - ROUND))

        private fun solid(color: Int): Boolean = (color ushr 24) >= SOLID

        private fun near(a: Int, b: Int): Boolean =
            intArrayOf(16, 8, 0).all { abs((a shr it and 0xFF) - (b shr it and 0xFF)) <= NEAR }

        private fun plateOf(samples: List<Int>): Int? {
            val first = samples.first()
            return first.takeIf { samples.all { color -> solid(color) && near(color, first) } }
        }

        private fun bounds(pixels: IntArray, width: Int, height: Int): IntArray? {
            val box = intArrayOf(width, height, -1, -1)
            for (index in pixels.indices) {
                if (!solid(pixels[index])) continue
                val x = index % width
                val y = index / width
                box[0] = minOf(box[0], x)
                box[1] = minOf(box[1], y)
                box[2] = maxOf(box[2], x)
                box[3] = maxOf(box[3], y)
            }
            return box.takeIf { it[2] >= 0 }
        }

        private fun reach(pixels: IntArray, width: Int, left: Int, top: Int, side: Int, plate: Int): Float {
            var far = 0f
            val half = (side - 1) / 2f
            for (index in pixels.indices) {
                val color = pixels[index]
                if (!solid(color) || near(color, plate)) continue
                val x = index % width - left - half
                val y = index / width - top - half
                far = maxOf(far, hypot(x, y) / side)
            }
            return far
        }
    }
}
