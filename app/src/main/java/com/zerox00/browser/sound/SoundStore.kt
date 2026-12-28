package com.zerox00.browser.sound

import kotlin.coroutines.cancellation.CancellationException
import android.content.Context
import android.net.Uri
import com.zerox00.browser.CorruptBackup
import java.io.File

class SoundStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "sounds")
    private val prefs = appContext.getSharedPreferences("zerox_sounds", Context.MODE_PRIVATE)
    private val importer = SoundImporter(appContext)
    private val waves = WaveCache(appContext)

    init {
        dir.mkdirs()
        migrateLegacy()
    }

    fun list(): List<SoundEntry> {
        val text = prefs.getString(KEY_LIST, null) ?: return emptyList()
        SoundJson.decode(text)?.let { return it }
        CorruptBackup.keep(prefs, KEY_BACKUP, text)
        return emptyList()
    }

    fun activeId(): String {
        val items = list()
        val chosen = prefs.getString(KEY_ACTIVE, "").orEmpty()
        return if (items.any { it.id == chosen }) chosen else items.firstOrNull()?.id.orEmpty()
    }

    fun active(): SoundEntry? = activeId().let { id -> list().firstOrNull { it.id == id } }

    fun id(): String = active()?.id ?: "0"

    fun pageId(): String = active()?.pageId ?: "0"

    fun playable(): Playable? {
        val entry = active() ?: return null
        val whole = bytesOf(entry.id) ?: return null
        val full = Playable(entry.id, whole, entry.gain, entry.rangeStartMs, entry.rangeEndMs)
        if (!entry.isCut) return full
        val scratch = File.createTempFile("cut", ".tmp", appContext.cacheDir)
        val cut = SoundTrim.cut(file(entry.id), whole, entry.rangeStartMs, entry.rangeEndMs, scratch)
        scratch.delete()
        return if (cut == null) full else Playable(entry.pageId, cut.bytes, entry.gain, cut.offsetMs, 0L)
    }

    fun gain(): Int = active()?.gain ?: 100

    fun bytes(): ByteArray? = active()?.let { bytesOf(it.id) }

    fun bytesOf(id: String): ByteArray? {
        val file = file(id)
        return try {
            if (file.exists()) file.readBytes() else null
        } catch (e: java.io.IOException) {
            null
        }
    }

    fun import(uri: Uri, check: () -> Unit = {}): ImportResult {
        val id = SoundOps.newId(System.currentTimeMillis(), list().map { it.id }.toSet())
        val outcome = importer.import(uri, file(id), check)
        if (outcome.result != ImportResult.OK) return outcome.result
        try {
            check()
        } catch (e: CancellationException) {
            file(id).delete()
            throw e
        }
        val entry = SoundEntry(id, outcome.name, file(id).length(), durationMs = SoundMeta.durationMs(file(id).path))
        save(list() + entry)
        setActive(id)
        return ImportResult.OK
    }

    fun setActive(id: String) {
        prefs.edit().putString(KEY_ACTIVE, id).apply()
    }

    fun rename(id: String, name: String) = save(SoundOps.rename(list(), id, name))

    fun setGain(id: String, value: Int) = save(SoundOps.setGain(list(), id, value))

    fun setTrim(id: String, startMs: Long, endMs: Long) = save(SoundOps.setTrim(list(), id, startMs, endMs))

    fun path(id: String): String = file(id).path

    fun wave(id: String): FloatArray? =
        waves.load(id, file(id), list().firstOrNull { it.id == id }?.durationMs ?: 0L)

    fun fillDurations() {
        list().filter { it.durationMs == 0L && file(it.id).exists() }.forEach {
            val found = SoundMeta.durationMs(file(it.id).path)
            if (found > 0L) save(SoundOps.withDuration(list(), it.id, found))
        }
    }

    fun delete(id: String) {
        file(id).delete()
        waves.drop(id)
        save(SoundOps.remove(list(), id))
    }

    private fun save(items: List<SoundEntry>) {
        prefs.edit().putString(KEY_LIST, SoundJson.encode(items)).apply()
    }

    private fun file(id: String) = File(dir, "$id.bin")

    private fun migrateLegacy() {
        val legacy = File(appContext.filesDir, "sound.bin")
        if (prefs.contains(KEY_LIST) || !legacy.exists()) return
        val old = appContext.getSharedPreferences("zerox_sound", Context.MODE_PRIVATE)
        if (!legacy.renameTo(file(LEGACY_ID))) return
        save(listOf(SoundEntry(LEGACY_ID, old.getString("name", null) ?: "sound", file(LEGACY_ID).length())))
        setActive(LEGACY_ID)
    }

    private companion object {
        const val KEY_LIST = "list"
        const val KEY_ACTIVE = "active"
        const val KEY_BACKUP = "list_corrupt_"
        const val LEGACY_ID = "legacy"
    }
}
