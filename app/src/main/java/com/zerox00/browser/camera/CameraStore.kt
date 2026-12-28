package com.zerox00.browser.camera

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.UUID

class CameraStore(context: Context) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "camera").also { it.mkdirs() }
    private val prefs = app.getSharedPreferences("zerox_camera", Context.MODE_PRIVATE)
    private val importer = CameraImporter(app)

    init {
        migrate()
        spreadShape()
        dropStale()
    }

    fun entries(): List<CameraEntry> =
        CameraIndex.decode(prefs.getString(KEY_INDEX, null)).filter { fileOf(it).exists() }

    fun entry(): CameraEntry? {
        val id = prefs.getString(KEY_ACTIVE, null) ?: return null
        return entries().firstOrNull { it.id == id }
    }

    fun enabled(): Boolean = entry() != null

    fun look(id: String = entry()?.id.orEmpty()): CameraLook = CameraLook(
        mirror = prefs.getBoolean(own(KEY_MIRROR, id), false),
        zoom = prefs.getFloat(own(KEY_ZOOM, id), 1f),
        turn = prefs.getInt(own(KEY_TURN, id), 0),
        loop = prefs.getBoolean(own(KEY_LOOP, id), true),
        speed = prefs.getFloat(own(KEY_SPEED, id), 1f),
        tall = prefs.getBoolean(own(KEY_TALL, id), true),
        panX = prefs.getFloat(own(KEY_PAN_X, id), 0f),
        panY = prefs.getFloat(own(KEY_PAN_Y, id), 0f),
        mute = prefs.getBoolean(own(KEY_MUTE, id), false),
    ).tidy()

    fun setLook(value: CameraLook) {
        val id = entry()?.id ?: return
        val editor = prefs.edit()
        putShape(editor, id, value.tidy())
        editor.apply()
    }

    fun path(target: CameraEntry? = entry()): String? = target?.let { fileOf(it) }?.takeIf { it.exists() }?.path

    fun bytes(target: CameraEntry? = entry()): ByteArray? = try {
        target?.let { fileOf(it) }?.takeIf { it.exists() }?.readBytes()
    } catch (e: IOException) {
        null
    }

    fun select(id: String) {
        if (entries().none { it.id == id }) return
        prefs.edit().putString(KEY_ACTIVE, id).apply()
    }

    fun remove(id: String): CameraRemoved? {
        val all = entries()
        val index = all.indexOfFirst { it.id == id }
        val gone = all.getOrNull(index) ?: return null
        forget()
        val removed = CameraRemoved(gone, index, look(id), prefs.getString(KEY_ACTIVE, null) == id)
        val trash = trashOf(gone)
        if (fileOf(gone).renameTo(trash)) trash.setLastModified(System.currentTimeMillis()) else fileOf(gone).delete()
        val rest = all.filter { it.id != id }
        val editor = prefs.edit().putString(KEY_INDEX, CameraIndex.encode(rest))
        SHAPE_KEYS.forEach { editor.remove(own(it, id)) }
        if (removed.active) {
            editor.putString(KEY_ACTIVE, rest.firstOrNull()?.id)
        }
        editor.apply()
        return removed
    }

    fun restore(removed: CameraRemoved): Boolean {
        val all = entries()
        val entry = removed.entry
        if (all.size >= MAX_ITEMS || !trashOf(entry).renameTo(fileOf(entry))) return false
        val next = all.toMutableList().apply { add(removed.index.coerceIn(0, size), entry) }
        val editor = prefs.edit().putString(KEY_INDEX, CameraIndex.encode(next))
        putShape(editor, entry.id, removed.look)
        if (removed.active) editor.putString(KEY_ACTIVE, entry.id)
        editor.apply()
        return true
    }

    fun forget() {
        dir.listFiles { f -> f.name.endsWith(TRASH) }?.forEach { it.delete() }
    }

    fun rename(id: String, name: String) = save(CameraIndex.renamed(entries(), id, name))

    fun move(id: String, delta: Int) = save(CameraIndex.moved(entries(), id, delta))

    private fun save(items: List<CameraEntry>) {
        prefs.edit().putString(KEY_INDEX, CameraIndex.encode(items)).apply()
    }

    private fun trashOf(entry: CameraEntry): File = File(dir, entry.id + TRASH)

    fun import(uri: Uri, check: () -> Unit = {}): CameraImport {
        if (entries().size >= MAX_ITEMS) return CameraImport.LIBRARY_FULL
        val temp = File(dir, "${UUID.randomUUID()}.tmp")
        try {
            val saved = importer.save(uri, temp, check)
            val kind = saved.kind
            if (saved.result != CameraImport.OK || kind == null) {
                return if (saved.result == CameraImport.OK) CameraImport.FAILED else saved.result
            }
            check()
            return keep(uri, temp, kind, saved.mime)
        } finally {
            temp.delete()
        }
    }

    private fun keep(uri: Uri, temp: File, kind: CameraKind, mime: String): CameraImport {
        val current = entries()
        if (current.size >= MAX_ITEMS) return CameraImport.LIBRARY_FULL
        val entry = CameraEntry(kind, importer.displayName(uri).orEmpty(), freshId(current), mime)
        if (!temp.renameTo(fileOf(entry))) return CameraImport.FAILED
        val editor = prefs.edit()
            .putString(KEY_INDEX, CameraIndex.encode(current + entry))
            .putString(KEY_ACTIVE, entry.id)
        editor.apply()
        return CameraImport.OK
    }

    private fun own(key: String, id: String): String = "$key:$id"

    private fun putShape(editor: SharedPreferences.Editor, id: String, look: CameraLook) {
        editor
            .putBoolean(own(KEY_MIRROR, id), look.mirror)
            .putFloat(own(KEY_ZOOM, id), look.zoom)
            .putInt(own(KEY_TURN, id), look.turn)
            .putBoolean(own(KEY_LOOP, id), look.loop)
            .putFloat(own(KEY_SPEED, id), look.speed)
            .putBoolean(own(KEY_TALL, id), look.tall)
            .putFloat(own(KEY_PAN_X, id), look.panX)
            .putFloat(own(KEY_PAN_Y, id), look.panY)
            .putBoolean(own(KEY_MUTE, id), look.mute)
    }

    private fun spreadShape() {
        if (SHAPE_KEYS.none { prefs.contains(it) }) return
        val editor = prefs.edit()
        entries().forEach { spreadTo(editor, it.id) }
        SHAPE_KEYS.forEach { editor.remove(it) }
        editor.apply()
    }

    private fun spreadTo(editor: SharedPreferences.Editor, id: String) {
        if (prefs.contains(KEY_MIRROR)) editor.putBoolean(own(KEY_MIRROR, id), prefs.getBoolean(KEY_MIRROR, false))
        if (prefs.contains(KEY_ZOOM)) editor.putFloat(own(KEY_ZOOM, id), prefs.getFloat(KEY_ZOOM, 1f))
        if (prefs.contains(KEY_TURN)) editor.putInt(own(KEY_TURN, id), prefs.getInt(KEY_TURN, 0))
        if (prefs.contains(KEY_LOOP)) editor.putBoolean(own(KEY_LOOP, id), prefs.getBoolean(KEY_LOOP, true))
        if (prefs.contains(KEY_SPEED)) editor.putFloat(own(KEY_SPEED, id), prefs.getFloat(KEY_SPEED, 1f))
    }

    private fun fileOf(entry: CameraEntry): File = File(dir, "${entry.id}.bin")

    private fun freshId(taken: List<CameraEntry>): String {
        while (true) {
            val id = UUID.randomUUID().toString().take(ID_LENGTH)
            if (taken.none { it.id == id }) return id
        }
    }

    private fun dropStale() {
        val limit = System.currentTimeMillis() - STALE_MS
        dir.listFiles { f -> (f.name.endsWith(".tmp") || f.name.endsWith(TRASH)) && f.lastModified() < limit }?.forEach { it.delete() }
    }

    private fun migrate() {
        val old = File(dir, LEGACY_FILE)
        if (!old.exists() || prefs.contains(KEY_INDEX)) return
        val kind = CameraKind.of(prefs.getString(KEY_KIND, null))
        val id = prefs.getString(KEY_ID, null)
        if (kind == null || id == null || !CameraIndex.validId(id)) {
            old.delete()
            return
        }
        val entry = CameraEntry(kind, prefs.getString(KEY_NAME, "").orEmpty(), id, prefs.getString(KEY_MIME, "").orEmpty())
        if (!old.renameTo(fileOf(entry))) return
        prefs.edit()
            .putString(KEY_INDEX, CameraIndex.encode(listOf(entry)))
            .putString(KEY_ACTIVE, id)
            .remove(KEY_KIND)
            .remove(KEY_ID)
            .remove(KEY_NAME)
            .remove(KEY_MIME)
            .apply()
    }

    companion object {
        const val MAX_SIDE = 1280
        const val MAX_ITEMS = 8
        private const val ID_LENGTH = 8
        private const val STALE_MS = 60 * 60_000L
        private const val LEGACY_FILE = "media.bin"
        private const val KEY_MIRROR = "mirror"
        private const val KEY_ZOOM = "zoom"
        private const val KEY_TURN = "turn"
        private const val KEY_LOOP = "loop"
        private const val KEY_SPEED = "speed"
        private const val KEY_TALL = "tall"
        private const val KEY_PAN_X = "panX"
        private const val KEY_PAN_Y = "panY"
        private const val KEY_MUTE = "mute"
        private const val TRASH = ".trash"
        private const val KEY_INDEX = "index"
        private const val KEY_ACTIVE = "active"
        private const val KEY_KIND = "kind"
        private const val KEY_ID = "id"
        private const val KEY_NAME = "name"
        private const val KEY_MIME = "mime"
        private val SHAPE_KEYS = listOf(KEY_MIRROR, KEY_ZOOM, KEY_TURN, KEY_LOOP, KEY_SPEED, KEY_TALL, KEY_PAN_X, KEY_PAN_Y, KEY_MUTE)

        fun sampleFor(width: Int, height: Int): Int {
            var sample = 1
            val longest = maxOf(width, height)
            while (longest / (sample * 2) >= MAX_SIDE) sample *= 2
            return sample
        }
    }
}
