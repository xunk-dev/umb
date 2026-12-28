package com.zerox00.browser.downloads

import java.util.Locale

object DownloadOps {
    const val LIMIT = 50

    fun start(list: List<DownloadEntry>, entry: DownloadEntry): List<DownloadEntry> =
        (listOf(entry) + list.filter { it.id != entry.id }).take(LIMIT)

    fun finish(list: List<DownloadEntry>, id: String, done: Boolean, size: Long, uri: String): List<DownloadEntry> =
        list.map {
            if (it.id != id) it else it.copy(status = if (done) DownloadStatus.DONE else DownloadStatus.FAILED, size = size, uri = if (done) uri else "")
        }

    fun remove(list: List<DownloadEntry>, id: String): List<DownloadEntry> = list.filter { it.id != id }

    fun clearFinished(list: List<DownloadEntry>): List<DownloadEntry> = list.filter { it.status == DownloadStatus.RUNNING }

    fun settle(list: List<DownloadEntry>): List<DownloadEntry> =
        list.map { if (it.status == DownloadStatus.RUNNING) it.copy(status = DownloadStatus.FAILED) else it }

    fun newId(now: Long, taken: Set<String>): String {
        var candidate = now
        while ("d$candidate" in taken) candidate++
        return "d$candidate"
    }

    fun sizeText(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0)
    }
}
