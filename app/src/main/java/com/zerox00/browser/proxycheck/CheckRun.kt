package com.zerox00.browser.proxycheck

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ConcurrentSkipListSet
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

internal class CheckSnapshot(
    val total: Int,
    val done: Int,
    val working: Int,
    val fast: Int,
    val top: List<CheckOutcome>,
    val failures: IntArray,
    val passed: List<CheckOutcome>,
    val rejected: List<CheckOutcome>,
    val finished: Boolean,
)

internal class CheckRun(private val entries: List<ProxyEntry>, private val settings: CheckSettings) {
    private val guard = CheckGuard()
    private val resolver = Resolver()
    private val env = CheckEnv(settings, guard, resolver)
    private val next = AtomicInteger(0)
    private val done = AtomicInteger(0)
    private val okCount = AtomicInteger(0)
    private val active = AtomicInteger(0)
    private val failures = Array(Failure.entries.size) { AtomicInteger(0) }
    private val working = ConcurrentSkipListSet<CheckOutcome>(compareBy<CheckOutcome>({ it.totalMs }, { it.entry.key }))

    private val rejected = ConcurrentLinkedQueue<CheckOutcome>()
    private val kept = AtomicInteger(0)

    @Volatile
    var finished = false
        private set

    fun start() {
        val count = minOf(settings.workers, maxOf(1, entries.size))
        active.set(count)
        val pool = Executors.newFixedThreadPool(count) { runnable ->
            Thread(runnable, "proxy-check").apply { isDaemon = true }
        }
        repeat(count) { pool.execute { work() } }
        pool.shutdown()
    }

    fun stop() {
        guard.stop()
    }

    fun results(): List<CheckOutcome> = working.toList()

    fun snapshot(fastMs: Int): CheckSnapshot {
        val top = ArrayList<CheckOutcome>()
        var fast = 0
        for (item in working) {
            if (top.size < TOP) top.add(item)
            if (item.totalMs <= fastMs) fast++ else if (top.size >= TOP) break
        }
        val counts = IntArray(failures.size) { failures[it].get() }
        return CheckSnapshot(entries.size, done.get(), okCount.get(), fast, top, counts, working.asSequence().take(SHOWN).toList(), rejected.toList(), finished)
    }

    private fun work() {
        try {
            while (!guard.stopped) {
                val index = next.getAndIncrement()
                if (index >= entries.size) break
                record(ProxyChecker.check(entries[index], env))
            }
        } finally {
            if (active.decrementAndGet() == 0) {
                resolver.close()
                finished = true
            }
        }
    }

    private fun record(outcome: CheckOutcome) {
        if (guard.stopped) return
        done.incrementAndGet()
        val failure = outcome.failure
        if (failure == null) {
            working.add(outcome)
            okCount.incrementAndGet()
        } else {
            failures[failure.ordinal].incrementAndGet()
            if (kept.getAndIncrement() < SHOWN) rejected.add(outcome)
        }
    }

    companion object {
        const val SHOWN = 50
        private const val TOP = 8
    }
}
