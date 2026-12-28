package com.zerox00.browser.replay

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

internal class ReplayStore(
    private val prefs: SharedPreferences,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    constructor(context: Context) : this(context.applicationContext.getSharedPreferences("zerox_replay", Context.MODE_PRIVATE))

    fun list(host: String): List<Macro> = prefs.all.keys
        .filter { it.startsWith(MACRO) }
        .mapNotNull { read(it.removePrefix(MACRO), false) }
        .filter { it.host.equals(host, ignoreCase = true) }
        .sortedBy { it.created }

    fun find(id: String): Macro? = read(id, true)

    fun save(macro: Macro): Macro {
        val known = macro.id.isNotEmpty() && prefs.contains(MACRO + macro.id)
        val id = if (known) macro.id else "r_" + UUID.randomUUID().toString().replace("-", "")
        val stored = macro.copy(
            id = id,
            created = if (known && macro.created > 0L) macro.created else clock(),
            steps = macro.steps.take(ReplayOps.MAX_STEPS),
            net = macro.net.take(ReplayOps.MAX_NET),
            reqs = ReplayReqOps.fit(macro.reqs.take(ReplayOps.MAX_REQ)),
        )
        val edit = prefs.edit()
            .putString(MACRO + id, ReplayJson.encodeOne(stored, false).toString())
            .putString(NET + id, ReplayJson.netJson(stored.net).toString())
            .putLong(REV, revision() + 1)
        if (stored.reqs.isNotEmpty() || stored.reqCount == 0) edit.putString(REQS + id, ReplayJson.reqsJson(stored.reqs).toString())
        edit.apply()
        trim(stored.host, id)
        return stored
    }

    fun fill(macro: Macro): Macro = ReplayPool.fill(macro, { used(macro.id, it) }, { key, seen ->
        prefs.edit().putString("$USED${macro.id}_$key", JSONArray(seen).toString()).apply()
    })

    fun countRun(id: String): Int {
        val next = prefs.getInt(RUNS + id, 0) + 1
        prefs.edit().putInt(RUNS + id, next).apply()
        return next
    }

    private fun used(id: String, key: String): List<String> = try {
        val list = JSONArray(prefs.getString("$USED${id}_$key", "[]"))
        (0 until list.length()).map { list.optString(it) }
    } catch (e: JSONException) {
        emptyList()
    }

    fun delete(id: String) {
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith("$USED${id}_") }.forEach { edit.remove(it) }
        edit.remove(RUNS + id)
        edit.remove(MACRO + id)
            .remove(NET + id)
            .remove(REQS + id)
            .remove(SCHEDULE + id)
            .putLong(REV, revision() + 1)
            .apply()
    }

    fun revision(): Long = prefs.getLong(REV, 0L)

    fun export(host: String, bodies: Boolean = false): String = ReplayJson.encode(list(host).mapNotNull { find(it.id) }, bodies)

    fun import(text: String, host: String, bases: Set<String> = setOf(host)): ImportResult {
        val macros = ReplayJson.decode(text, bases) ?: return ImportResult(0, 0)
        val mine = macros.filter { it.host.equals(host, ignoreCase = true) }.take(MAX_PER_HOST)
        mine.forEach { save(it.copy(id = "", created = 0L)) }
        return ImportResult(mine.size, macros.size - mine.size)
    }

    fun schedule(id: String): ReplaySchedule? {
        val parts = prefs.getString(SCHEDULE + id, null)?.split(":") ?: return null
        if (parts.size != 3) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return ReplaySchedule(id, hour, minute, parts[2] == "1")
    }

    fun setSchedule(schedule: ReplaySchedule?, id: String) {
        val edit = prefs.edit()
        if (schedule == null) {
            edit.remove(SCHEDULE + id)
        } else {
            edit.putString(SCHEDULE + id, "${schedule.hour}:${schedule.minute}:${if (schedule.enabled) 1 else 0}")
        }
        edit.apply()
    }

    private fun read(id: String, withNet: Boolean): Macro? {
        val text = prefs.getString(MACRO + id, null) ?: return null
        return try {
            val macro = ReplayJson.decodeOne(JSONObject(text)) ?: return null
            val own = macro.copy(id = id)
            val reqs = readReqs(id) ?: own.reqs
            if (withNet) own.copy(net = readNet(id), reqs = reqs, reqCount = reqs.size) else own
        } catch (e: JSONException) {
            null
        }
    }

    private fun readReqs(id: String): List<ReplayReq>? {
        val text = prefs.getString(REQS + id, null) ?: return null
        return try {
            ReplayReqJson.stored(JSONArray(text))
        } catch (e: JSONException) {
            null
        }
    }

    private fun readNet(id: String): List<NetEntry> = try {
        ReplayJson.readNet(JSONArray(prefs.getString(NET + id, "[]")))
    } catch (e: JSONException) {
        emptyList()
    }

    private fun trim(host: String, keep: String) {
        val others = list(host).filter { it.id != keep }
        others.take((others.size + 1 - MAX_PER_HOST).coerceAtLeast(0)).forEach { delete(it.id) }
    }

    companion object {
        const val MAX_PER_HOST = 30
        private const val MACRO = "m_"
        private const val NET = "n_"
        private const val REQS = "q_"
        private const val SCHEDULE = "s_"
        private const val REV = "rev"
        private const val USED = "u_"
        private const val RUNS = "c_"
    }
}
