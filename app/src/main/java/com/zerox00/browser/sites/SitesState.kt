package com.zerox00.browser.sites

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SitesState(private val store: SiteStore) {
    var list by mutableStateOf(store.load())
        private set

    fun find(id: String): Site? = list.firstOrNull { it.id == id }

    fun newId(): String = SiteList.newId(System.currentTimeMillis(), list.map { it.id }.toSet())

    fun save(site: Site) = commit(SiteList.upsert(list, site))

    fun delete(id: String) = commit(SiteList.remove(list, id))

    fun move(id: String, delta: Int) = commit(SiteList.move(list, id, delta))

    fun reorder(ids: List<String>) {
        val next = SiteList.reorder(list, ids)
        if (next.map { it.id } != list.map { it.id }) commit(next)
    }

    fun restoreDefaults() = commit(SiteList.withMissing(list, SiteDefaults.all()))

    private fun commit(next: List<Site>) {
        list = next
        store.save(next)
    }
}
