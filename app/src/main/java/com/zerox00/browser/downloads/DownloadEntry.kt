package com.zerox00.browser.downloads

enum class DownloadStatus { RUNNING, DONE, FAILED }

data class DownloadEntry(
    val id: String,
    val name: String,
    val site: String,
    val mime: String,
    val startedMs: Long,
    val status: DownloadStatus,
    val size: Long = 0L,
    val uri: String = "",
)
