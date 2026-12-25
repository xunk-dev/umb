package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject

internal fun rawReq(method: String, path: String, host: String = "a.com", status: Int = 200, build: JSONObject.() -> Unit = {}): JSONObject =
    JSONObject().put("m", method).put("u", "https://$host$path").put("s", status).put("ms", 12)
        .put("page", "https://$host/").put("bk", "none").put("h", JSONObject()).put("b", JSONArray())
        .apply(build)

internal fun requestsMacro(vararg raws: JSONObject, host: String = "a.com"): Macro {
    val reqs = ReplayReqJson.stored(JSONArray(raws.toList()))
    return Macro("", host, "reqs", "https://$host/", emptyList(), emptyList(), setOf(host), false, 0L, MacroKind.REQUESTS, reqs, reqs.size)
}

internal fun metaBinding(where: String, name: String): JSONObject =
    JSONObject().put("w", where).put("n", name).put("s", JSONObject().put("k", "meta").put("n", "csrf-token"))
