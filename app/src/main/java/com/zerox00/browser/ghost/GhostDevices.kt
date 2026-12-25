package com.zerox00.browser.ghost

import android.content.Context
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

data class GhostDevice(
    val brand: String,
    val model: String,
    val tier: String,
    val kind: String,
    val cpu: String,
    val preset: GhostPreset,
) {
    val id: String get() = preset.id
}

object GhostDevices {
    const val DIR = "zerox/devices"
    const val PRO = "pro"
    const val MID = "mid"
    const val GENERIC = "Generic"
    private const val FORMAT = "0x00-devices"
    private const val VERSION = 1
    private const val MAX_FILE_BYTES = 256 * 1024
    private val ID = Regex("[a-z0-9_]{3,64}")
    private val TIERS = setOf(PRO, MID)
    private val KINDS = setOf("laptop", "desktop", "tablet")
    private val RATIO = 1.0..4.0

    @Volatile
    private var loaded: List<GhostDevice> = emptyList()

    val all: List<GhostDevice> get() = loaded

    fun find(id: String): GhostDevice? = if (id.isEmpty()) null else loaded.firstOrNull { it.id == id }

    fun brands(): List<String> = loaded.map { it.brand }.distinct().sortedWith(compareBy({ it == GENERIC }, { it.lowercase() }))

    fun install(devices: List<GhostDevice>) {
        loaded = devices
    }

    fun ensure(context: Context) {
        if (loaded.isNotEmpty()) return
        synchronized(this) {
            if (loaded.isNotEmpty()) return
            loaded = merge(readAssets(context))
        }
    }

    fun merge(texts: List<String>): List<GhostDevice> {
        val seen = HashSet<String>()
        val out = ArrayList<GhostDevice>()
        texts.forEach { text -> parse(text).forEach { if (seen.add(it.id)) out += it } }
        return out
    }

    fun parse(text: String): List<GhostDevice> {
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return emptyList()
        }
        if (root.optString("format") != FORMAT || root.optInt("version") > VERSION) return emptyList()
        val brand = clip(root.optString("brand"), 24).ifEmpty { return emptyList() }
        val list = root.optJSONArray("devices") ?: return emptyList()
        val out = ArrayList<GhostDevice>()
        for (i in 0 until list.length()) {
            val entry = list.optJSONObject(i) ?: continue
            read(brand, entry)?.let { out += it }
        }
        return out
    }

    private fun read(brand: String, o: JSONObject): GhostDevice? {
        val id = o.optString("id").takeIf { ID.matches(it) && it != GhostPresets.RANDOM && GhostPresets.all.none { p -> p.id == it } } ?: return null
        val model = clip(o.optString("model"), 48).ifEmpty { return null }
        val tier = o.optString("tier").takeIf { it in TIERS } ?: return null
        val kind = o.optString("kind").takeIf { it in KINDS } ?: "laptop"
        val platform = o.optString("platform").takeIf { it in GhostProfile.PLATFORMS && GhostPresets.isDesktop(it) } ?: return null
        val agent = GhostPresets.agentFor(platform) ?: return null
        val cores = ints(o, "cores") { it in 1..32 }.ifEmpty { return null }
        val memory = doubles(o, "memory") { it in GhostProfile.MEMORY }.ifEmpty { return null }
        val screens = screens(o).ifEmpty { return null }
        val gpu = o.optString("gpu").trim().takeIf { GhostProfile.GPU.matches(it) } ?: return null
        val preset = GhostPreset(id, platform, agent, cores, memory, screens, gpu = gpu)
        return GhostDevice(brand, model, tier, kind, clip(o.optString("cpu"), 40), preset)
    }

    private fun screens(o: JSONObject): List<GhostScreen> {
        val array = o.optJSONArray("screens") ?: return emptyList()
        val out = ArrayList<GhostScreen>()
        for (i in 0 until array.length()) {
            val s = array.optJSONObject(i) ?: continue
            val width = s.optInt("width")
            val height = s.optInt("height")
            val ratio = s.optDouble("ratio", 0.0)
            if (width in GhostProfile.SCREEN && height in GhostProfile.SCREEN && width >= 800 && ratio in RATIO) out += GhostScreen(width, height, ratio)
        }
        return out
    }

    private fun ints(o: JSONObject, key: String, ok: (Int) -> Boolean): List<Int> {
        val array = o.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.optInt(it) }.filter(ok)
    }

    private fun doubles(o: JSONObject, key: String, ok: (Double) -> Boolean): List<Double> {
        val array = o.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.optDouble(it, 0.0) }.filter(ok)
    }

    private fun clip(text: String, max: Int): String = text.filter { it >= ' ' && it != '\u007f' }.trim().take(max)

    private fun readAssets(context: Context): List<String> {
        val names = try {
            context.assets.list(DIR)?.filter { it.endsWith(".json") }?.sorted().orEmpty()
        } catch (e: IOException) {
            emptyList()
        }
        return names.mapNotNull { name ->
            try {
                context.assets.open("$DIR/$name").use { input ->
                    val bytes = input.readBytes()
                    if (bytes.size > MAX_FILE_BYTES) null else String(bytes, Charsets.UTF_8)
                }
            } catch (e: IOException) {
                null
            }
        }
    }
}
