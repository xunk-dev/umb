package com.zerox00.browser.downloads

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object DownloadJson {
    fun encode(list: List<DownloadEntry>): String {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject().put("id", it.id).put("name", it.name).put("site", it.site).put("mime", it.mime)
                    .put("started", it.startedMs).put("status", it.status.name).put("size", it.size).put("uri", it.uri),
            )
        }
        return array.toString()
    }

    fun decode(text: String): List<DownloadEntry> = try {
        val array = JSONArray(text)
        (0 until array.length()).mapNotNull { read(array, it) }
    } catch (e: JSONException) {
        emptyList()
    }

    private fun read(array: JSONArray, index: Int): DownloadEntry? = try {
        val json = array.getJSONObject(index)
        DownloadEntry(
            id = json.getString("id"),
            name = json.optString("name"),
            site = json.optString("site"),
            mime = json.optString("mime"),
            startedMs = json.optLong("started"),
            status = DownloadStatus.entries.firstOrNull { it.name == json.optString("status") } ?: DownloadStatus.FAILED,
            size = json.optLong("size"),
            uri = json.optString("uri"),
        )
    } catch (e: JSONException) {
        null
    }
}
