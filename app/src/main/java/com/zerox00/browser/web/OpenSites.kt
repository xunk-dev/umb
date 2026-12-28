package com.zerox00.browser.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

internal fun accountKey(id: String, slot: Int): String = "$id#$slot"

internal object OpenSites {
    private val counts = LinkedHashMap<String, Int>()
    private val accounts = LinkedHashMap<Pair<String, Int>, Int>()
    private val saved = LinkedHashSet<Pair<String, Int>>()
    private var persist: (String) -> Unit = {}
    private var tick by mutableIntStateOf(0)
    private var shown: Pair<String, Int>? = null
    private var owner: Any? = null
    private var closer: ((String, Int) -> Unit)? = null

    @Synchronized
    fun restore(text: String, save: (String) -> Unit) {
        persist = save
        text.split("\n").forEach { line ->
            val slot = line.substringAfterLast('#', "").toIntOrNull() ?: return@forEach
            saved.add(line.substringBeforeLast('#') to slot)
        }
        tick++
    }

    @Synchronized
    fun forget(id: String, slot: Int) {
        if (!saved.remove(id to slot)) return
        write()
        tick++
    }

    private fun write() = persist(saved.joinToString("\n") { accountKey(it.first, it.second) })

    @Synchronized
    fun add(id: String, slot: Int = 0) {
        counts.acquire(id)
        accounts.acquire(id to slot)
        if (saved.add(id to slot)) write()
        tick++
    }

    @Synchronized
    fun remove(id: String, slot: Int = 0) {
        if (!counts.release(id)) return
        accounts.release(id to slot)
        if (shown == id to slot && !accounts.containsKey(id to slot)) shown = null
        tick++
    }

    @Synchronized
    fun show(id: String, slot: Int) {
        shown = id to slot
        tick++
    }

    @Synchronized
    fun current(): Pair<String, Int>? {
        observe()
        return shown
    }

    @Synchronized
    fun accounts(): List<Pair<String, Int>> {
        observe()
        return (saved + accounts.keys).toList()
    }

    @Synchronized
    fun bind(who: Any, action: (String, Int) -> Unit) {
        owner = who
        closer = action
    }

    @Synchronized
    fun unbind(who: Any) {
        if (owner !== who) return
        owner = null
        closer = null
    }

    fun close(id: String, slot: Int): Boolean {
        forget(id, slot)
        val action = synchronized(this) { closer } ?: return false
        action(id, slot)
        return true
    }

    @Synchronized
    fun ids(): List<String> = counts.keys.toList()

    @Synchronized
    fun slotsOf(id: String): List<Int> {
        observe()
        return (saved + accounts.keys).filter { it.first == id }.map { it.second }.sorted()
    }

    @Synchronized
    fun accountCount(): Int {
        observe()
        return (saved + accounts.keys).size
    }

    private fun observe(): Int = tick

    private fun <K> MutableMap<K, Int>.acquire(key: K) {
        this[key] = (this[key] ?: 0) + 1
    }

    private fun <K> MutableMap<K, Int>.release(key: K): Boolean {
        val left = (this[key] ?: return false) - 1
        if (left > 0) this[key] = left else this.remove(key)
        return true
    }
}
