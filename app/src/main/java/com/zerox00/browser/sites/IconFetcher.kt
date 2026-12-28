package com.zerox00.browser.sites

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.zerox00.browser.web.ProxyRoute
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONException
import org.json.JSONObject

object IconFetcher {
    private class Reply(val bytes: ByteArray, val type: String?, val url: String)

    private class Page(val html: String, val url: String)

    private class Pick {
        var bitmap: Bitmap? = null
        var score = 0
        var vector = false
        fun enough(): Boolean = vector || score >= GOOD_SIDE
    }

    private const val PAGE_BYTES = 256 * 1024
    private const val ICON_BYTES = 2 * 1024 * 1024
    private const val TIMEOUT_MS = 6000
    private const val MAX_SIDE = 256
    private const val MAX_DECODE = 2048
    private const val MAX_TRIES = 16
    private const val PARALLEL = 4
    private const val GOOD_SIDE = 180
    private val tried = ConcurrentHashMap.newKeySet<String>()

    suspend fun refresh(context: Context, sites: List<Site>) {
        val gate = Semaphore(PARALLEL)
        val pending = sites.filter { wanted(context, it) }
        coroutineScope {
            pending.map { site ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val key = IconStore.key(site)
                        if (tried.add(key)) {
                            refreshOne(context, site)
                            if (IconStore.pngSide(context, site) == 0 && IconStore.vector(context, site) == null) tried.remove(key)
                        }
                    }
                }
            }.awaitAll()
        }
    }

    private fun refreshOne(context: Context, site: Site) {
        val identity = FetchIdentity.of(context, site)
        val landed = open(site.url, identity)
        fetch(context, site, landed ?: Page("", site.url), identity)
    }

    fun reachable(url: String): Boolean =
        url.startsWith("https://") && !url.contains("appassets.androidplatform.net")

    fun page(url: String, identity: FetchIdentity): String? = open(url, identity)?.html

    private fun open(url: String, identity: FetchIdentity): Page? {
        val reply = download(url, PAGE_BYTES, identity, cut = true) ?: return null
        return Page(PageText.decode(reply.bytes, reply.type), reply.url)
    }

    fun name(url: String, page: String, identity: FetchIdentity): String? {
        PageName.declared(page)?.let { return it }
        manifestName(page, url, identity)?.let { return it }
        val root = root(url)
        val home = if (root == null || root == url) "" else page(root, identity).orEmpty()
        if (root != null && home.isNotEmpty()) {
            PageName.declared(home)?.let { return it }
            manifestName(home, root, identity)?.let { return it }
        }
        return PageName.titled(page, url) ?: PageName.titled(home, url)
    }

    fun icon(context: Context, site: Site, page: String, identity: FetchIdentity) {
        if (!IconStore.sharp(context, site)) fetch(context, site, Page(page, site.url), identity)
    }

    private fun root(url: String): String? = try {
        URI(url).rawAuthority?.let { "https://$it/" }
    } catch (e: URISyntaxException) {
        null
    }

    private fun manifestName(page: String, url: String, identity: FetchIdentity): String? {
        val link = PageName.manifestLink(page, url) ?: return null
        val reply = download(link, PAGE_BYTES, identity) ?: return null
        return try {
            val json = JSONObject(reply.bytes.toString(Charsets.UTF_8))
            listOf("short_name", "name").firstNotNullOfOrNull { PageName.clean(json.optString(it)) }
        } catch (e: JSONException) {
            null
        }
    }

    private fun manifestIcons(page: String, url: String, identity: FetchIdentity): List<String> {
        val link = PageName.manifestLink(page, url) ?: return emptyList()
        val reply = download(link, PAGE_BYTES, identity) ?: return emptyList()
        return try {
            val icons = JSONObject(reply.bytes.toString(Charsets.UTF_8)).optJSONArray("icons") ?: return emptyList()
            (0 until icons.length())
                .mapNotNull { icons.optJSONObject(it) }
                .filter { it.optString("purpose") != "monochrome" }
                .sortedByDescending { IconRank.declared(it.optString("sizes")) }
                .mapNotNull { resolve(reply.url, it.optString("src")) }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    private fun resolve(base: String, href: String): String? {
        if (href.isEmpty()) return null
        return try {
            URI(base).resolve(href).toString().takeIf { it.startsWith("https://") }
        } catch (e: URISyntaxException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun wanted(context: Context, site: Site): Boolean =
        reachable(site.url) && !IconStore.sharp(context, site)

    private fun fetch(context: Context, site: Site, landed: Page, identity: FetchIdentity) {
        val pick = Pick()
        scan(context, site, DirectIcons.of(site), identity, pick)
        val first = if (pick.enough()) emptyList() else links(landed, identity)
        scan(context, site, first, identity, pick)
        val home = root(site.url)
        if (!pick.enough() && home != null && home != landed.url) {
            val front = open(home, identity)
            if (front != null) scan(context, site, links(front, identity) - first.toSet(), identity, pick)
        }
        val parent = IconRank.parent(site.url)
        if (!pick.enough() && parent != null) {
            open(parent, identity)?.let { scan(context, site, links(it, identity), identity, pick) }
        }
        if (!pick.enough()) scan(context, site, IconRank.guesses(site.url), identity, pick)
        if (!pick.enough()) scan(context, site, IconSources.logos(landed.html, landed.url), identity, pick)
        val shop = if (pick.enough()) null else IconSources.storePage(landed.html)
        if (shop != null) {
            val listing = download(shop, ICON_BYTES, identity, cut = true)
            val icon = listing?.let { IconSources.storeIcon(PageText.decode(it.bytes, it.type)) }
            scan(context, site, listOfNotNull(icon), identity, pick)
        }
        if (pick.vector) return
        val current = IconStore.load(context, site)?.let { IconQuality.of(it) } ?: 0
        pick.bitmap?.takeIf { pick.score > current }?.let { store(context, site, it) }
    }

    private fun links(page: Page, identity: FetchIdentity): List<String> =
        (manifestIcons(page.html, page.url, identity) + IconLinks.parse(page.html, page.url)).distinct().take(MAX_TRIES)

    private fun scan(context: Context, site: Site, links: List<String>, identity: FetchIdentity, pick: Pick) {
        for (link in links) {
            if (pick.enough()) return
            val raw = if (link.startsWith("data:")) inline(link) else download(link, ICON_BYTES, identity)?.bytes
            val bytes = raw?.takeIf { it.isNotEmpty() } ?: continue
            if (vector(context, site, bytes)) {
                pick.vector = true
                return
            }
            val bitmap = decode(bytes) ?: continue
            val score = IconQuality.of(bitmap)
            if (score > pick.score) {
                pick.bitmap = bitmap
                pick.score = score
            }
        }
    }

    private fun inline(link: String): ByteArray? {
        if (!link.contains(";base64,") || link.length > ICON_BYTES) return null
        return runCatching { Base64.decode(link.substringAfter(";base64,"), Base64.DEFAULT) }.getOrNull()
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..MAX_DECODE || bounds.outHeight !in 1..MAX_DECODE) return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }


    private fun vector(context: Context, site: Site, bytes: ByteArray): Boolean {
        val text = bytes.toString(Charsets.UTF_8)
        if (!text.trimStart().startsWith("<") || text.length > 65536) return false
        IconStore.save(context, site, text)
        return IconStore.vector(context, site) != null
    }

    private fun store(context: Context, site: Site, bitmap: Bitmap) {
        val reach = maxOf(bitmap.width, bitmap.height)
        val scaled = if (reach <= MAX_SIDE) bitmap else {
            val factor = MAX_SIDE.toFloat() / reach
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt().coerceAtLeast(1), (bitmap.height * factor).toInt().coerceAtLeast(1), true)
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        IconStore.save(context, site, "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
    }

    private fun download(address: String, limit: Int, identity: FetchIdentity, cut: Boolean = false): Reply? {
        val connection = try {
            ProxyRoute.open(URL(address))
        } catch (e: IOException) {
            return null
        }
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", identity.agent)
            identity.language?.let { connection.setRequestProperty("Accept-Language", it) }
            val body = if (connection.responseCode == 200) read(connection.inputStream, limit, cut) else null
            Reply(body ?: ByteArray(0), connection.contentType, connection.url.toString())
        } catch (e: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun read(input: java.io.InputStream, limit: Int, cut: Boolean): ByteArray? = input.use {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = it.read(buffer)
            if (count < 0) break
            out.write(buffer, 0, count)
            if (out.size() > limit) return if (cut) out.toByteArray() else null
        }
        out.toByteArray()
    }
}
