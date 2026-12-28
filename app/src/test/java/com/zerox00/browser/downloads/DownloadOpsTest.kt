package com.zerox00.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadOpsTest {
    private fun entry(id: String, status: DownloadStatus = DownloadStatus.RUNNING) =
        DownloadEntry(id, "$id.pdf", "Site", "application/pdf", 1L, status)

    @Test
    fun newestFirstAndCapped() {
        var list = emptyList<DownloadEntry>()
        repeat(DownloadOps.LIMIT + 5) { list = DownloadOps.start(list, entry("d$it")) }
        assertEquals(DownloadOps.LIMIT, list.size)
        assertEquals("d${DownloadOps.LIMIT + 4}", list.first().id)
    }

    @Test
    fun finishKeepsAddressOnlyWhenDone() {
        val list = listOf(entry("a"), entry("b"))
        val done = DownloadOps.finish(list, "a", true, 10L, "content://x")
        val failed = DownloadOps.finish(done, "b", false, 0L, "content://y")
        assertEquals(DownloadStatus.DONE, failed[0].status)
        assertEquals("content://x", failed[0].uri)
        assertEquals(DownloadStatus.FAILED, failed[1].status)
        assertEquals("", failed[1].uri)
    }

    @Test
    fun clearKeepsRunningAndSettleFailsStale() {
        val list = listOf(entry("a"), entry("b", DownloadStatus.DONE))
        assertEquals(listOf("a"), DownloadOps.clearFinished(list).map { it.id })
        assertEquals(DownloadStatus.FAILED, DownloadOps.settle(list)[0].status)
    }

    @Test
    fun sizeText() {
        assertEquals("512 B", DownloadOps.sizeText(512))
        assertEquals("1.5 KB", DownloadOps.sizeText(1536))
        assertEquals("2.0 MB", DownloadOps.sizeText(2L * 1048576))
    }

    @Test
    fun idsNeverClash() {
        assertEquals("d6", DownloadOps.newId(5, setOf("d5")))
    }
}
