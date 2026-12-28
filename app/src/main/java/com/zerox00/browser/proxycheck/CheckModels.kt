package com.zerox00.browser.proxycheck

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

internal enum class Failure { TIMEOUT, REFUSED, UNREACHABLE, DNS, PROTOCOL, AUTH, DENIED, TLS, BAD_REPLY, OTHER }

internal class ProxyFailure(val failure: Failure) : IOException(failure.name)

internal class CheckSettings(val timeoutMs: Int, val rounds: Int, val workers: Int)

internal data class CheckOutcome(
    val entry: ProxyEntry,
    val failure: Failure?,
    val connectMs: Int,
    val tunnelMs: Int,
    val totalMs: Int,
    val okRounds: Int,
    val rounds: Int,
) {
    val ok: Boolean get() = failure == null
}

internal class Timing {
    private val start = System.nanoTime()

    var connectMs = -1
        private set
    var tunnelMs = -1
        private set
    var totalMs = -1
        private set

    fun connected() {
        connectMs = elapsed()
    }

    fun tunneled() {
        tunnelMs = elapsed()
    }

    fun finished() {
        totalMs = elapsed()
    }

    private fun elapsed(): Int = ((System.nanoTime() - start) / 1_000_000L).toInt()
}

internal object Failures {
    fun of(error: Exception): Failure = when (error) {
        is ProxyFailure -> error.failure
        is SocketTimeoutException -> Failure.TIMEOUT
        is UnknownHostException -> Failure.DNS
        is SSLException -> Failure.TLS
        is NoRouteToHostException -> Failure.UNREACHABLE
        is ConnectException -> byMessage(error, Failure.REFUSED)
        is SocketException -> byMessage(error, Failure.OTHER)
        else -> Failure.OTHER
    }

    private fun byMessage(error: Exception, fallback: Failure): Failure {
        val text = error.message.orEmpty().lowercase()
        return when {
            text.contains("unreachable") || text.contains("no route") -> Failure.UNREACHABLE
            text.contains("timed out") -> Failure.TIMEOUT
            text.contains("refused") -> Failure.REFUSED
            else -> fallback
        }
    }
}
