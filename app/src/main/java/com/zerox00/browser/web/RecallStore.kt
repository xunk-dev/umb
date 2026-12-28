package com.zerox00.browser.web

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class Gone(val chat: String, val text: String, val at: Long, val media: List<String> = emptyList(), val title: String = "", val before: String = "", val after: String = "", val kept: Boolean = false)

internal class RecallStore(context: Context, private val site: String) {
    val files = RecallFiles(File(context.filesDir, "recall/${site.hashCode()}"))
    private val prefs = context.getSharedPreferences("recall", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("on:$site", false)
        set(value) = prefs.edit().putBoolean("on:$site", value).apply()

    var shape: String
        get() = prefs.getString("shape:$site", "").orEmpty()
        set(value) = prefs.edit().putString("shape:$site", value).apply()

    fun all(): List<Gone> = try {
        val plain = prefs.getString("gone:$site", null)?.let { ProxySecret.open(it) }
        val rows = JSONArray(plain ?: "[]")
        List(rows.length()) { rows.getJSONObject(it) }.map { row ->
            val files = row.optJSONArray("f") ?: JSONArray()
            Gone(row.getString("c"), row.getString("m"), row.getLong("a"), List(files.length()) { files.getString(it) }, row.optString("h"), row.optString("p"), row.optString("n"), row.optBoolean("k"))
        }
    } catch (e: JSONException) {
        emptyList()
    }

    fun update(change: (List<Gone>) -> List<Gone>): List<Gone> = synchronized(LOCK) {
        val old = all()
        val changed = change(old)
        val spare = (changed.size - LIMIT).coerceAtLeast(0)
        val dropped = changed.filterNot { it.kept }.take(spare).toSet()
        val next = changed.filterNot { it in dropped }
        val rows = JSONArray()
        next.forEach {
            rows.put(
                JSONObject().put("c", it.chat).put("m", it.text).put("a", it.at).put("f", JSONArray(it.media))
                    .put("h", it.title).put("p", it.before).put("n", it.after).put("k", it.kept),
            )
        }
        val sealed = ProxySecret.seal(rows.toString()) ?: return old
        prefs.edit().putString("gone:$site", sealed).apply()
        files.delete(old.flatMap { it.media } - next.flatMap { it.media }.toSet())
        next
    }

    private companion object {
        const val LIMIT = 1000
        val LOCK = Any()
    }
}

