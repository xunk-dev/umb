package com.zerox00.browser.web

import com.zerox00.browser.sites.BlockRules

internal object RequestFilter {
    const val ASSET_HOST = "appassets.androidplatform.net"

    private val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "avif", "bmp", "heic")
    private val segmentName = Regex("[a-z_-]*\\d+.*\\.ts")
    private val videoExtensions = setOf("mp4", "webm", "m4v", "mov", "mkv", "m3u8", "mpd", "m4s")

    fun blocks(host: String, path: String, accept: String?, rules: BlockRules): Boolean {
        if (host.equals(ASSET_HOST, ignoreCase = true)) return false
        if (rules.ads && AdHosts.matches(host)) return true
        val extension = extensionOf(path)
        if (rules.video && extension in videoExtensions) return true
        if (rules.video && isSegment(extension, path)) return true
        if (rules.video && accept.orEmpty().startsWith("video/")) return true
        return rules.images && isImage(extension, accept)
    }

    private fun isImage(extension: String, accept: String?): Boolean {
        if (extension == "svg" || extension == "svgz") return false
        if (extension in imageExtensions) return true
        return accept.orEmpty().startsWith("image/")
    }

    private fun isSegment(extension: String, path: String): Boolean =
        extension == "ts" && segmentName.matches(path.substringAfterLast('/').lowercase())

    private fun extensionOf(path: String): String {
        val name = path.substringAfterLast('/')
        val dot = name.lastIndexOf('.')
        return if (dot < 0) "" else name.substring(dot + 1).lowercase()
    }
}
