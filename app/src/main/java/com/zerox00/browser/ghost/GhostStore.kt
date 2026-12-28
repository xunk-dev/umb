package com.zerox00.browser.ghost

import android.content.Context

class GhostStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zerox_ghost", Context.MODE_PRIVATE)

    private val templates = GhostTemplates(context)

    init {
        GhostDevices.ensure(context.applicationContext)
    }

    fun load(): GhostProfile = GhostProfile(
        on = prefs.getBoolean("on", false),
        name = prefs.getString("name", "").orEmpty(),
        platform = prefs.getString("platform", "").orEmpty(),
        agent = prefs.getString("agent", "").orEmpty(),
        cores = prefs.getInt("cores", 0),
        memory = prefs.getFloat("memory", 0f).toDouble(),
        width = prefs.getInt("width", 0),
        height = prefs.getInt("height", 0),
        lang = prefs.getString("lang", "").orEmpty(),
        rtc = prefs.getBoolean("rtc", false),
        rtcBlock = prefs.getBoolean("rtcBlock", false),
        noise = prefs.getBoolean("noise", false),
        seed = seed(),
        spot = prefs.getString("spot", "").orEmpty(),
        zone = prefs.getString("zone", "").orEmpty(),
        geo = prefs.getBoolean("geo", false),
        hideTouch = prefs.getBoolean("hideTouch", false),
        preset = prefs.getString("preset", "").orEmpty(),
        ratio = prefs.getFloat("ratio", 0f).toDouble(),
        depth = prefs.getInt("depth", 0),
        gpu = prefs.getString("gpu", "").orEmpty(),
    )

    fun loadFor(siteKey: String): GhostProfile =
        GhostSiteProfile.load(load(), siteChoice(siteKey), siteKey, templates.all().toMap())

    var isolate: Boolean
        get() = prefs.getBoolean("isolate", false)
        set(value) {
            prefs.edit().putBoolean("isolate", value).apply()
        }

    fun rotateDays(): Int = prefs.getInt("rotateDays", 0)

    fun setRotateDays(days: Int) {
        prefs.edit().putInt("rotateDays", days).putLong("rotatedAt", System.currentTimeMillis()).apply()
    }

    fun rotateClears(): Boolean = prefs.getBoolean("rotateClears", true)

    fun setRotateClears(value: Boolean) {
        prefs.edit().putBoolean("rotateClears", value).apply()
    }

    fun rotateIfDue(now: Long): Boolean {
        val profile = load()
        if (!profile.on || !GhostRotation.due(prefs.getLong("rotatedAt", 0L), now, rotateDays())) return false
        newIdentity(profile)
        prefs.edit().putLong("rotatedAt", now).apply()
        return true
    }

    fun matchTo(guess: GhostGuess) {
        val profile = load()
        save(profile.copy(zone = guess.zone, lang = guess.lang.ifEmpty { profile.lang }))
    }

    fun revision(): Long = prefs.getLong(REV, 0L)

    fun siteChoice(siteKey: String): String = prefs.getString(SITE + siteKey, "").orEmpty()

    fun siteChoices(): Map<String, String> = prefs.all
        .filterKeys { it.startsWith(SITE) }
        .mapNotNull { (key, value) -> (value as? String)?.takeIf { it.isNotEmpty() }?.let { key.removePrefix(SITE) to it } }
        .toMap()

    fun chooseForSite(siteKey: String, id: String) {
        prefs.edit().apply {
            if (id.isEmpty()) remove(SITE + siteKey) else putString(SITE + siteKey, id)
            putLong(REV, revision() + 1)
        }.apply()
    }

    fun clearSiteChoices() {
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith(SITE) }.forEach { edit.remove(it) }
        edit.putLong(REV, revision() + 1).apply()
    }

    fun newIdentity(current: GhostProfile): GhostProfile {
        val fresh = randomSeed(current.seed)
        val reseeded = current.copy(seed = fresh)
        val next = if (current.preset.isEmpty()) reseeded else GhostPresets.apply(reseeded, current.preset)
        save(next)
        return next
    }

    fun export(): String = GhostJson.encode(GhostBackup(load(), siteChoices()))

    fun import(text: String): GhostProfile? {
        val backup = GhostJson.decode(text) ?: return null
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith(SITE) }.forEach { edit.remove(it) }
        backup.sites.forEach { (key, id) -> edit.putString(SITE + key, id) }
        edit.apply()
        val profile = if (backup.profile.seed == 0) backup.profile.copy(seed = seed()) else backup.profile
        save(profile)
        return load()
    }

    private fun seed(): Int {
        val saved = prefs.getInt("seed", 0)
        if (saved != 0) return saved
        val fresh = randomSeed(0)
        prefs.edit().putInt("seed", fresh).apply()
        return fresh
    }

    private fun randomSeed(old: Int): Int {
        val random = java.security.SecureRandom()
        var next = random.nextInt()
        while (next == 0 || next == old) next = random.nextInt()
        return next
    }

    fun save(profile: GhostProfile) {
        prefs.edit()
            .putBoolean("on", profile.on)
            .putString("name", profile.name)
            .putString("platform", profile.platform)
            .putString("agent", profile.agent)
            .putInt("cores", profile.cores)
            .putFloat("memory", profile.memory.toFloat())
            .putInt("width", profile.width)
            .putInt("height", profile.height)
            .putString("lang", profile.lang)
            .putBoolean("rtc", profile.rtc)
            .putBoolean("rtcBlock", profile.rtcBlock)
            .putBoolean("noise", profile.noise)
            .putString("zone", profile.zone)
            .putString("spot", profile.spot)
            .putBoolean("geo", profile.geo)
            .putBoolean("hideTouch", profile.hideTouch)
            .putString("preset", profile.preset)
            .putFloat("ratio", profile.ratio.toFloat())
            .putInt("depth", profile.depth)
            .putString("gpu", profile.gpu)
            .apply { if (profile.seed != 0) putInt("seed", profile.seed) }
            .putLong(REV, revision() + 1)
            .apply()
    }

    internal companion object {
        const val SITE = "site_"
        const val REV = "rev"
    }
}
