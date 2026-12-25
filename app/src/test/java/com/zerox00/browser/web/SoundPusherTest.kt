package com.zerox00.browser.web

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundPusherTest {
    private val timers = ArrayList<Pair<Long, () -> Unit>>()
    private val scripts = ArrayList<String>()
    private var answers: (Int, String) -> String? = { _, _ -> null }
    private var held = false
    private var pending: ((String?) -> Unit)? = null

    private val pusher = SoundPusher(
        run = { script, reply ->
            scripts += script
            if (held) pending = reply else reply(answers(scripts.size, script))
        },
        later = { delay, task -> timers += delay to task },
        encode = { bytes, from, length -> Base64.getEncoder().encodeToString(bytes.copyOfRange(from, from + length)) },
    )

    private fun spin(limit: Int = 500) {
        var guard = 0
        while (timers.isNotEmpty() && guard++ < limit) {
            val next = timers.minByOrNull { it.first }!!
            timers.remove(next)
            if (next.first < 5000L) next.second()
        }
    }

    private fun bytes(size: Int) = ByteArray(size) { (it % 251).toByte() }

    @Test
    fun sendsEveryChunkInOrderThenReportsSuccess() {
        val size = PushPlan.CHUNK * 2 + 10
        answers = { n, _ -> if (n == 3) "\"done\"" else "\"ok\"" }
        var result: Boolean? = null
        pusher.push("s1", bytes(size)) { result = it }
        spin()
        assertEquals(true, result)
        assertEquals(3, scripts.size)
        assertTrue(scripts[0].contains(",0,3,"))
        assertTrue(scripts[2].contains(",2,3,"))
        assertTrue(scripts[0].contains(",$size,"))
    }

    @Test
    fun aRejectedUploadRestartsFromTheFirstChunkThenGivesUp() {
        answers = { _, _ -> "\"bad:sum\"" }
        var result: Boolean? = null
        pusher.push("s1", bytes(10)) { result = it }
        spin()
        assertEquals(false, result)
        assertEquals(3, scripts.size)
        assertTrue(scripts.all { it.contains(",0,1,") })
    }

    @Test
    fun aSecondRequestForTheSameSoundJoinsTheRunningOne() {
        held = true
        val results = ArrayList<Boolean>()
        pusher.push("s1", bytes(10)) { results += it }
        pusher.push("s1", bytes(10)) { results += it }
        assertEquals(1, scripts.size)
        pending?.invoke("\"done\"")
        assertEquals(listOf(true, true), results)
    }

    @Test
    fun aDifferentSoundCancelsTheOldUploadAndIgnoresItsLateAnswer() {
        held = true
        val first = ArrayList<Boolean>()
        pusher.push("s1", bytes(10)) { first += it }
        val late = pending
        pusher.push("s2", bytes(10)) { }
        assertEquals(listOf(false), first)
        late?.invoke("\"done\"")
        assertEquals(listOf(false), first)
    }

    @Test
    fun silentCancelDoesNotNotify() {
        held = true
        var called = false
        pusher.push("s1", bytes(10)) { called = true }
        pusher.cancel(false)
        pending?.invoke("\"done\"")
        assertFalse(called)
    }

    @Test
    fun emptyDataFailsAtOnce() {
        var result: Boolean? = null
        pusher.push("s1", ByteArray(0)) { result = it }
        assertEquals(false, result)
        assertEquals(0, scripts.size)
    }

    @Test
    fun checksumMatchesAdler32() {
        val plan = PushPlan("s1", "Wikipedia".toByteArray())
        plan.script(0) { _, _, _ -> "" }
        assertEquals(0x11E60398L, plan.sum)
    }

    @Test
    fun aFileIsSentInPiecesWithTheChecksumOfTheWholeFile() {
        val whole = bytes(PushPlan.CHUNK * 2 + 7)
        val file = java.io.File.createTempFile("push", ".bin")
        file.writeBytes(whole)
        val plan = PushPlan("c1", PushSource.of(file), "camLoad")
        val sent = java.io.ByteArrayOutputStream()
        repeat(plan.total) { index ->
            plan.script(index) { data, from, length ->
                sent.write(data, from, length)
                ""
            }
        }
        file.delete()
        assertTrue(whole.contentEquals(sent.toByteArray()))
        assertEquals(java.util.zip.Adler32().also { it.update(whole) }.value, plan.sum)
    }

    @Test
    fun cameraPlanCallsTheCameraLoader() {
        val plan = PushPlan("c1", "abc".toByteArray(), "camLoad")
        val script = plan.script(0) { bytes, from, length -> Base64.getEncoder().encodeToString(bytes.copyOfRange(from, from + length)) }
        assertTrue(script.contains("window.__mx.camLoad("))
    }
}
