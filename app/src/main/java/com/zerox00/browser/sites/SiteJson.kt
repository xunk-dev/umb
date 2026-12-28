package com.zerox00.browser.sites

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object SiteJson {
    fun encode(list: List<Site>): String {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        return array.toString()
    }

    fun decode(text: String): List<Site>? = try {
        val array = JSONArray(text)
        val sites = (0 until array.length()).mapNotNull { entry(array, it) }
        if (array.length() > 0 && sites.isEmpty()) null else sites
    } catch (e: JSONException) {
        null
    }

    private fun entry(array: JSONArray, index: Int): Site? = try {
        fromJson(array.getJSONObject(index))
    } catch (e: JSONException) {
        null
    }

    private fun toJson(site: Site): JSONObject = JSONObject()
        .put("id", site.id)
        .put("key", site.key)
        .put("name", site.name)
        .put("url", site.url)
        .put("color", site.color)
        .put("agent", site.agent.name)
        .put("customAgent", site.customAgent)
        .put("block", blockToJson(site.block))
        .put("pull", site.pull)

    private fun blockToJson(block: BlockRules): JSONObject = JSONObject()
        .put("images", block.images)
        .put("video", block.video)
        .put("feed", block.feed)
        .put("ads", block.ads)
        .put("hideCss", block.hideCss)

    private fun fromJson(json: JSONObject): Site = Site(
        id = json.getString("id"),
        key = json.optString("key"),
        name = json.optString("name"),
        url = webUrl(json.getString("url")),
        color = SiteColors.normalize(json.optInt("color", SiteColors.Ash)),
        agent = AgentKind.entries.firstOrNull { it.name == json.optString("agent") } ?: AgentKind.MOBILE,
        customAgent = json.optString("customAgent"),
        block = blockFromJson(json.optJSONObject("block")),
        pull = json.optBoolean("pull", true),
    )

    private fun webUrl(url: String): String {
        if (url.startsWith("https://", true) || url.startsWith("http://", true)) return url
        throw JSONException("url")
    }

    private fun blockFromJson(json: JSONObject?): BlockRules {
        if (json == null) return BlockRules()
        return BlockRules(
            images = json.optBoolean("images"),
            video = json.optBoolean("video"),
            feed = json.optBoolean("feed"),
            ads = json.optBoolean("ads"),
            hideCss = json.optString("hideCss"),
        )
    }
}
