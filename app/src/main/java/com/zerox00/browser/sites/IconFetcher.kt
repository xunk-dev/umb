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

    private const val PAGE_BYTES = 256 * 1024
    private const val ICON_BYTES = 512 * 1024
    private const val TIMEOUT_MS = 6000
    private const val MAX_SIDE = 256
    private const val MAX_DECODE = 2048
    private const val MAX_TRIES = 8
    private const val PARALLEL = 4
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
        fetch(context, site, page(site.url, identity).orEmpty(), identity)
    }

    fun reachable(url: String): Boolean =
        url.startsWith("https://") && !url.contains("appassets.androidplatform.net")

    fun page(url: String, identity: FetchIdentity): String? {
        val reply = download(url, PAGE_BYTES, identity, cut = true) ?: return null
        return PageText.decode(reply.bytes, reply.type)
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
        if (!IconStore.sharp(context, site)) fetch(context, site, page, identity)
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
                .sortedByDescending { it.optString("sizes").substringBefore('x').toIntOrNull() ?: 0 }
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

    private fun fetch(context: Context, site: Site, page: String, identity: FetchIdentity) {
        var best: Bitmap? = null
        val declared = IconLinks.parse(page, site.url)
        val links = (manifestIcons(page, site.url, identity) + declared).distinct()
        for (link in links.take(MAX_TRIES)) {
            val bytes = download(link, ICON_BYTES, identity)?.bytes?.takeIf { it.isNotEmpty() } ?: continue
            if (vector(context, site, bytes)) return
            val bitmap = decode(bytes) ?: continue
            if (side(bitmap) > side(best)) best = bitmap
            if (side(bitmap) >= IconStore.SHARP_SIDE) break
        }
        best?.takeIf { side(it) > IconStore.pngSide(context, site) }?.let { store(context, site, it) }
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..MAX_DECODE || bounds.outHeight !in 1..MAX_DECODE) return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun side(bitmap: Bitmap?): Int = if (bitmap == null) 0 else minOf(bitmap.width, bitmap.height)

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
