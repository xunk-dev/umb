package com.zerox00.browser.web

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

internal object AdapterUpdater {
    private const val LIMIT = 64 * 1024
    private const val TIMEOUT_MS = 8000

    fun start(context: Context, url: String, key: String) {
        if (!allowed(url) || key.isBlank()) return
        val app = context.applicationContext
        thread(name = "adapters", isDaemon = true) { update(app, url, key) }
    }

    fun allowed(url: String): Boolean = url.startsWith("https://")

    private fun update(context: Context, url: String, key: String) {
        try {
            val data = download(url) ?: return
            val signature = download("$url.sig")?.toString(Charsets.UTF_8) ?: return
            if (!AdapterVerify.valid(key, data, signature)) return
            val text = data.toString(Charsets.UTF_8)
            val remote = AdapterSource.parse(text) ?: return
            val current = AdapterSource.best(context)?.optInt("version") ?: 0
            if (!AdapterSource.newer(remote.optInt("version"), current)) return
            save(AdapterSource.saved(context), text)
            AdapterScript.reset()
        } catch (e: IOException) {
            return
        } catch (e: RuntimeException) {
            return
        }
    }

    private fun download(url: String): ByteArray? {
        if (VpnGuard.blocks() || ProxyRoute.wanted()) return null
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) null
            else connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var count = input.read(buffer)
                while (count >= 0 && out.size() <= LIMIT) {
                    out.write(buffer, 0, count)
                    count = input.read(buffer)
                }
                if (out.size() > LIMIT) null else out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun save(target: File, text: String) {
        val temp = File(target.path + ".tmp")
        temp.writeText(text)
        if (!temp.renameTo(target)) temp.delete()
    }
}
