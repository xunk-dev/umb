package com.zerox00.browser.ghost

import com.zerox00.browser.web.ProxyRoute
import java.io.IOException
import java.io.InputStream
import java.net.URL
import org.json.JSONException
import org.json.JSONObject

data class GhostGuess(val zone: String, val lang: String)

object GhostGeo {
    private const val ENDPOINT = "https://ipapi.co/json/"
    private const val TIMEOUT_MS = 8000
    private const val MAX_BYTES = 16 * 1024
    private val LANG = Regex("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?")

    fun parse(text: String, zones: Set<String>): GhostGuess? {
        val json = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return null
        }
        val zone = json.optString("timezone").trim().takeIf { it in zones } ?: return null
        val lang = json.optString("languages").split(',').map { it.trim() }.firstOrNull { LANG.matches(it) }.orEmpty()
        return GhostGuess(zone, lang)
    }

    fun lookup(): GhostGuess? {
        val connection = try {
            ProxyRoute.open(URL(ENDPOINT))
        } catch (e: IOException) {
            return null
        }
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", "zerox")
            if (connection.responseCode != 200) null else parse(read(connection.inputStream), java.util.TimeZone.getAvailableIDs().toSet())
        } catch (e: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun read(input: InputStream): String = input.use {
        val buffer = ByteArray(MAX_BYTES)
        var total = 0
        while (total < MAX_BYTES) {
            val count = it.read(buffer, total, MAX_BYTES - total)
            if (count < 0) break
            total += count
        }
        String(buffer, 0, total, Charsets.UTF_8)
    }
}
