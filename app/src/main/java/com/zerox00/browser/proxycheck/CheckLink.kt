package com.zerox00.browser.proxycheck

import java.io.IOException
import java.net.InetAddress
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal class Deadline private constructor(private val endNanos: Long) {
    fun remainingMs(): Int {
        val left = (endNanos - System.nanoTime()) / 1_000_000L
        return if (left > Int.MAX_VALUE) Int.MAX_VALUE else left.toInt()
    }

    fun check(): Int {
        val left = remainingMs()
        if (left <= 0) throw ProxyFailure(Failure.TIMEOUT)
        return left
    }

    fun arm(socket: Socket) {
        socket.soTimeout = check()
    }

    companion object {
        fun ofMs(ms: Int): Deadline = Deadline(System.nanoTime() + ms * 1_000_000L)
    }
}

internal class CheckGuard {
    @Volatile
    var stopped = false
        private set

    private val sockets = ConcurrentHashMap.newKeySet<Socket>()

    fun track(socket: Socket): Socket {
        sockets.add(socket)
        if (stopped) close(socket)
        return socket
    }

    fun release(socket: Socket) {
        sockets.remove(socket)
        close(socket)
    }

    fun stop() {
        stopped = true
        sockets.forEach { close(it) }
        sockets.clear()
    }

    private fun close(socket: Socket) {
        try {
            socket.close()
        } catch (e: IOException) {
            return
        }
    }
}

internal class Resolver {
    private val cache = ConcurrentHashMap<String, List<InetAddress>>()
    private val dead = ConcurrentHashMap.newKeySet<String>()
    private val pool = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "proxy-dns").apply { isDaemon = true }
    }

    fun lookup(host: String, deadline: Deadline): List<InetAddress> {
        cache[host]?.let { return it }
        if (dead.contains(host)) throw ProxyFailure(Failure.DNS)
        val found = if (isLiteral(host)) listOf(InetAddress.getByName(host)) else viaPool(host, deadline)
        cache[host] = found
        return found
    }

    fun close() {
        pool.shutdownNow()
    }

    private fun isLiteral(host: String): Boolean = host.contains(':') || host.all { it == '.' || it in '0'..'9' }

    private fun viaPool(host: String, deadline: Deadline): List<InetAddress> {
        val task = pool.submit(Callable { InetAddress.getAllByName(host).toList() })
        try {
            return task.get(deadline.check().toLong(), TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            task.cancel(true)
            throw ProxyFailure(Failure.TIMEOUT)
        } catch (e: ExecutionException) {
            dead.add(host)
            throw ProxyFailure(Failure.DNS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw ProxyFailure(Failure.OTHER)
        }
    }
}

internal class Link(val guard: CheckGuard, val resolver: Resolver, val deadline: Deadline)

internal class Tunnel(val socket: Socket, val raw: Socket)

internal class Target(val host: String, val port: Int, val path: String, val tls: Boolean = true, val expect: Int = 204)

internal object Targets {
    val DEFAULT = listOf(
        Target("cp.cloudflare.com", 443, "/generate_204"),
        Target("www.gstatic.com", 443, "/generate_204"),
    )
}
