package com.zerox00.browser.web

import android.content.Context
import android.webkit.WebView

internal enum class TraceKind { PAGE, NET, HTTP, SSL, JS, BLOCK, BLANK, CRASH }

internal object PageTrace {
    private const val MAX = 200
    private const val WAIT_MS = 10_000L
    private val logs = HashMap<String, ArrayDeque<Pair<TraceKind, String>>>()
    private val safeSites = HashSet<String>()
    private val query = Regex("[?#][^\\s\"']*")
    private const val PROBE = "(function(){var b=document.body;return 'ready='+document.readyState+" +
        "' text='+(b?b.innerText.trim().length:0)+' nodes='+document.getElementsByTagName('*').length+" +
        "' media='+document.querySelectorAll('img,canvas,video,svg').length})()"

    @Volatile
    var enabled = false
        private set

    fun load(context: Context) {
        enabled = prefs(context).getBoolean("on", false)
    }

    fun enable(context: Context, value: Boolean) = synchronized(this) {
        prefs(context).edit().putBoolean("on", value).apply()
        enabled = value
        if (!value) {
            logs.clear()
            safeSites.clear()
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences("zerox_trace", Context.MODE_PRIVATE)

    fun safe(key: String): Boolean = synchronized(this) { key in safeSites }

    fun toggleSafe(key: String) = synchronized(this) {
        if (!safeSites.remove(key)) safeSites.add(key)
        logs.remove(key)
        Unit
    }

    fun add(key: String, kind: TraceKind, text: String) = synchronized(this) {
        if (!enabled) return@synchronized
        val list = logs.getOrPut(key) { ArrayDeque() }
        val line = kind to text.replace(query, "?…").take(300)
        if (list.lastOrNull() != line) list.addLast(line)
        if (list.size > MAX) list.removeFirst()
    }

    fun of(key: String): List<Pair<TraceKind, String>> = synchronized(this) { logs[key]?.toList().orEmpty() }

    fun probe(view: WebView, key: String) {
        if (!enabled) return
        view.postDelayed({
            if (!view.isAttachedToWindow) return@postDelayed
            view.evaluateJavascript(PROBE) { result ->
                val size = "view=${view.width}x${view.height} progress=${view.progress}"
                add(key, if (blank(result)) TraceKind.BLANK else TraceKind.PAGE, "$result $size")
            }
        }, WAIT_MS)
    }

    private fun blank(result: String): Boolean = result == "null" || (" text=0 " in result && "media=0" in result)
}
