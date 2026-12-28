package com.zerox00.browser.ghost

import org.json.JSONException
import org.json.JSONObject

data class GhostBackup(val profile: GhostProfile, val sites: Map<String, String>)

object GhostJson {
    private const val FORMAT = "0x00-ghost"
    private const val VERSION = 1

    fun encode(backup: GhostBackup): String {
        val p = backup.profile
        val profile = JSONObject()
            .put("on", p.on).put("name", p.name).put("platform", p.platform).put("agent", p.agent)
            .put("cores", p.cores).put("memory", p.memory).put("width", p.width).put("height", p.height)
            .put("lang", p.lang).put("rtc", p.rtc).put("rtcBlock", p.rtcBlock).put("noise", p.noise).put("seed", p.seed)
            .put("zone", p.zone).put("spot", p.spot).put("geo", p.geo).put("hideTouch", p.hideTouch).put("preset", p.preset)
            .put("ratio", p.ratio).put("depth", p.depth).put("gpu", p.gpu)
        val sites = JSONObject()
        backup.sites.forEach { (key, id) -> sites.put(key, id) }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("profile", profile)
            .put("sites", sites)
            .toString(2)
    }

    fun decode(text: String): GhostBackup? = try {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT || root.optInt("version") > VERSION) null else read(root)
    } catch (e: JSONException) {
        null
    }

    private fun read(root: JSONObject): GhostBackup {
        val o = root.getJSONObject("profile")
        val profile = GhostProfile(
            on = o.optBoolean("on"), name = o.optString("name"), platform = o.optString("platform"),
            agent = o.optString("agent"), cores = o.optInt("cores"), memory = o.optDouble("memory", 0.0),
            width = o.optInt("width"), height = o.optInt("height"), lang = o.optString("lang"),
            rtc = o.optBoolean("rtc"), rtcBlock = o.optBoolean("rtcBlock"), noise = o.optBoolean("noise"), seed = o.optInt("seed"),
            zone = o.optString("zone"), spot = o.optString("spot"), geo = o.optBoolean("geo"), hideTouch = o.optBoolean("hideTouch"),
            preset = o.optString("preset").takeIf { it.isEmpty() || it == GhostPresets.RANDOM || GhostPresets.find(it) != null }.orEmpty(),
            ratio = o.optDouble("ratio", 0.0), depth = o.optInt("depth"), gpu = o.optString("gpu"),
        ).clean()
        val sites = root.optJSONObject("sites")
        val choices = sites?.keys()?.asSequence()
            ?.map { it to sites.optString(it) }
            ?.filter { (key, id) -> key.length <= 64 && (id == GhostPresets.RANDOM || id.startsWith(GhostSiteProfile.TEMPLATE) || GhostPresets.find(id) != null) }
            ?.toMap().orEmpty()
        return GhostBackup(profile, choices)
    }
}
