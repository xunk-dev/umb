package com.zerox00.browser.proxycheck

import java.io.IOException

internal class CheckEnv(
    val settings: CheckSettings,
    val guard: CheckGuard,
    val resolver: Resolver,
    val targets: List<Target> = Targets.DEFAULT,
)

internal object ProxyChecker {
    private const val SNIFF_MS = 3500
    private val SOCKS_PORTS = setOf(1080, 1081, 1085, 4145, 4153, 9050, 9150, 10801, 10808)

    fun check(entry: ProxyEntry, env: CheckEnv): CheckOutcome {
        val first = attempt(entry, env)
        if (!first.ok || env.settings.rounds <= 1) return first
        return confirm(first, env)
    }

    private fun order(entry: ProxyEntry): List<ProxyKind> {
        entry.kind?.let { return it.candidates() }
        return when {
            entry.port in SOCKS_PORTS -> listOf(ProxyKind.SOCKS5, ProxyKind.SOCKS4, ProxyKind.HTTP, ProxyKind.HTTPS)
            entry.port == 443 || entry.port == 8443 -> listOf(ProxyKind.HTTPS, ProxyKind.HTTP, ProxyKind.SOCKS5, ProxyKind.SOCKS4)
            else -> listOf(ProxyKind.HTTP, ProxyKind.SOCKS5, ProxyKind.SOCKS4, ProxyKind.HTTPS)
        }
    }

    private fun attempt(entry: ProxyEntry, env: CheckEnv): CheckOutcome {
        val kinds = order(entry)
        var best: CheckOutcome? = null
        for ((index, kind) in kinds.withIndex()) {
            val budget = if (index == kinds.lastIndex) env.settings.timeoutMs else minOf(env.settings.timeoutMs, SNIFF_MS)
            val outcome = single(entry.withKind(kind), env, budget)
            if (outcome.ok) return outcome
            if (best == null || rank(outcome) > rank(best)) best = outcome
            if (outcome.connectMs < 0 || outcome.failure == Failure.AUTH || env.guard.stopped) break
        }
        return checkNotNull(best)
    }

    private fun rank(outcome: CheckOutcome): Int = when (outcome.failure) {
        Failure.AUTH -> 6
        Failure.DENIED, Failure.BAD_REPLY -> 5
        Failure.TLS -> 4
        Failure.TIMEOUT -> 3
        Failure.PROTOCOL -> 2
        else -> 1
    }

    private fun single(entry: ProxyEntry, env: CheckEnv, budgetMs: Int): CheckOutcome {
        val kind = checkNotNull(entry.kind)
        var failure = Failure.OTHER
        var timing = Timing()
        for (target in env.targets) {
            timing = Timing()
            val link = Link(env.guard, env.resolver, Deadline.ofMs(budgetMs))
            val failed = probe(kind, entry, target, link, timing)
                ?: return CheckOutcome(entry, null, timing.connectMs, timing.tunnelMs, timing.totalMs, 1, 1)
            failure = failed
            if (!retry(failed, timing) || env.guard.stopped) break
        }
        return CheckOutcome(entry, failure, timing.connectMs, timing.tunnelMs, -1, 0, 1)
    }

    private fun retry(failure: Failure, timing: Timing): Boolean =
        failure == Failure.DENIED || (timing.tunnelMs >= 0 && (failure == Failure.TLS || failure == Failure.BAD_REPLY))

    private fun probe(kind: ProxyKind, entry: ProxyEntry, target: Target, link: Link, timing: Timing): Failure? {
        var tunnel: Tunnel? = null
        try {
            val opened = Tunnels.open(kind, entry, target, link, timing)
            tunnel = opened
            timing.tunneled()
            TargetProbe.fetch(opened.socket, target, link)
            timing.finished()
            return null
        } catch (e: IOException) {
            return Failures.of(e)
        } catch (e: RuntimeException) {
            return Failure.OTHER
        } finally {
            tunnel?.let { link.guard.release(it.raw) }
        }
    }

    private fun confirm(first: CheckOutcome, env: CheckEnv): CheckOutcome {
        val good = ArrayList<CheckOutcome>()
        good.add(first)
        for (round in 2..env.settings.rounds) {
            if (env.guard.stopped) break
            val next = single(first.entry, env, env.settings.timeoutMs)
            if (next.ok) good.add(next)
        }
        val totals = good.map { it.totalMs }.sorted()
        val connects = good.map { it.connectMs }.sorted()
        val middle = (good.size - 1) / 2
        return first.copy(totalMs = totals[middle], connectMs = connects[middle], okRounds = good.size, rounds = env.settings.rounds)
    }
}
