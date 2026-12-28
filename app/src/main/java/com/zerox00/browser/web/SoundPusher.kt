package com.zerox00.browser.web

import android.util.Base64
import java.io.IOException

internal class SoundPusher(
    private val run: (String, (String?) -> Unit) -> Unit,
    private val later: (Long, () -> Unit) -> Unit,
    private val encode: (ByteArray, Int, Int) -> String = { bytes, from, length ->
        Base64.encodeToString(bytes, from, length, Base64.NO_WRAP)
    },
    private val fn: String = "load",
) {
    private class Job(val plan: PushPlan, val waiters: MutableList<(Boolean) -> Unit>)

    private var job: Job? = null
    private var generation = 0
    private var tick = 0

    fun push(id: String, bytes: ByteArray, done: (Boolean) -> Unit) = push(id, PushSource.of(bytes), done)

    fun push(id: String, source: PushSource, done: (Boolean) -> Unit) {
        val current = job
        if (current != null && current.plan.id == id) {
            current.waiters += done
            return
        }
        cancel(true)
        if (source.size == 0L) return done(false)
        val fresh = Job(PushPlan(id, source, fn), mutableListOf(done))
        job = fresh
        generation++
        step(fresh, generation, 0, 0)
    }

    fun cancel(notify: Boolean) {
        generation++
        val dropped = job
        job = null
        if (notify) dropped?.waiters?.forEach { it(false) }
    }

    private fun step(job: Job, gen: Int, attempt: Int, index: Int) {
        if (gen != generation) return
        val script = try {
            job.plan.script(index, encode)
        } catch (e: IOException) {
            return finish(job, false)
        }
        val stamp = ++tick
        later(ACK_TIMEOUT_MS) { if (gen == generation && stamp == tick) retry(job, attempt) }
        run(script) { answer ->
            if (gen != generation || stamp != tick) return@run
            when (answer) {
                OK -> later(PAUSE_MS) { step(job, gen, attempt, index + 1) }
                DONE -> finish(job, true)
                else -> retry(job, attempt)
            }
        }
    }

    private fun retry(job: Job, attempt: Int) {
        generation++
        val gen = generation
        if (attempt + 1 >= ATTEMPTS) return finish(job, false)
        later(RETRY_DELAY_MS) { step(job, gen, attempt + 1, 0) }
    }

    private fun finish(finished: Job, ok: Boolean) {
        generation++
        if (job === finished) job = null
        finished.waiters.forEach { it(ok) }
    }

    private companion object {
        const val OK = "\"ok\""
        const val DONE = "\"done\""
        const val ATTEMPTS = 3
        const val PAUSE_MS = 4L
        const val RETRY_DELAY_MS = 500L
        const val ACK_TIMEOUT_MS = 6000L
    }
}
