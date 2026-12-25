package com.zerox00.browser.sound

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object SoundJson {
    private val ID = Regex("[A-Za-z0-9_-]{1,64}")

    fun encode(list: List<SoundEntry>): String {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("size", it.size)
                    .put("gain", it.gain)
                    .put("duration", it.durationMs)
                    .put("trimStart", it.trimStartMs)
                    .put("trimEnd", it.trimEndMs),
            )
        }
        return array.toString()
    }

    fun decode(text: String): List<SoundEntry>? = try {
        val array = JSONArray(text)
        val items = (0 until array.length()).mapNotNull { read(array, it) }
        if (array.length() > 0 && items.isEmpty()) null else items
    } catch (e: JSONException) {
        null
    }

    private fun read(array: JSONArray, index: Int): SoundEntry? = try {
        entry(array.getJSONObject(index))
    } catch (e: JSONException) {
        null
    }

    private fun safeId(id: String): String = id.takeIf(ID::matches) ?: throw JSONException("id")

    private fun entry(json: JSONObject) = SoundEntry(
        id = safeId(json.getString("id")),
        name = json.optString("name"),
        size = json.optLong("size"),
        gain = json.optInt("gain", 100).coerceIn(SoundOps.MIN_GAIN, SoundOps.MAX_GAIN),
        durationMs = json.optLong("duration").coerceAtLeast(0),
        trimStartMs = json.optLong("trimStart").coerceAtLeast(0),
        trimEndMs = json.optLong("trimEnd").coerceAtLeast(0),
    )
}
