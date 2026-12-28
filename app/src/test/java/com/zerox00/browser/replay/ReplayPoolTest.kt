package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class ReplayPoolTest {
    @Test
    fun parseDropsBlanksAndDuplicates() {
        assertEquals(listOf("a", "b"), ReplayPool.parse(" a \r\n\nb\na\n"))
    }

    @Test
    fun templatesBecomeRandomCharacters() {
        assert(Regex("Ali[0-9]{4}_[a-z]{2}").matches(ReplayPool.expand("Ali{####}_{??}", Random(1))))
    }

    @Test
    fun everyValueIsUsedBeforeARepeat() {
        val values = listOf("a", "b", "c")
        var used = emptyList<String>()
        val picked = (1..30).map {
            val (value, seen) = ReplayPool.next(values, used, Random(it))
            used = seen
            value
        }
        picked.chunked(3).forEach { assertEquals(values.toSet(), it.toSet()) }
        picked.zipWithNext().forEach { (a, b) -> assert(a != b) }
    }
}
