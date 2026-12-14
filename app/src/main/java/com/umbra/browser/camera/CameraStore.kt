package com.umbra.browser.camera

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.UUID

class CameraStore(context: Context) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "camera").also { it.mkdirs() }
    private val prefs = app.getSharedPreferences("umbra_camera", Context.MODE_PRIVATE)
    private val importer = CameraImporter(app)

    init {
        migrate()
    }

    fun entries(): List<CameraEntry> =
        CameraIndex.decode(prefs.getString(KEY_INDEX, null)).filter { fileOf(it).exists() }

    fun entry(): CameraEntry? {
        val id = prefs.getString(KEY_ACTIVE, null) ?: return null
        return entries().firstOrNull { it.id == id }
    }

    fun enabled(): Boolean = prefs.getBoolean(KEY_ON, false) && entry() != null

    fun look(): CameraLook = CameraLook(
        mirror = prefs.getBoolean(KEY_MIRROR, false),
        zoom = prefs.getFloat(KEY_ZOOM, 1f),
        turn = prefs.getInt(KEY_TURN, 0),
        loop = prefs.getBoolean(KEY_LOOP, true),
        speed = prefs.getFloat(KEY_SPEED, 1f),
    ).tidy()

    fun setLook(value: CameraLook) {
        val clean = value.tidy()
        prefs.edit()
            .putBoolean(KEY_MIRROR, clean.mirror)
            .putFloat(KEY_ZOOM, clean.zoom)
            .putInt(KEY_TURN, clean.turn)
            .putBoolean(KEY_LOOP, clean.loop)
            .putFloat(KEY_SPEED, clean.speed)
            .apply()
    }

    fun setEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY_ON, value).apply()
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

    fun remove(id: String) {
        val all = entries()
        val gone = all.firstOrNull { it.id == id } ?: return
        fileOf(gone).delete()
        val rest = all.filter { it.id != id }
        val editor = prefs.edit().putString(KEY_INDEX, CameraIndex.encode(rest))
        if (prefs.getString(KEY_ACTIVE, null) == id) {
            editor.putString(KEY_ACTIVE, rest.firstOrNull()?.id)
            if (rest.isEmpty()) editor.putBoolean(KEY_ON, false)
        }
        editor.apply()
    }

    fun import(uri: Uri): CameraImport {
        val current = entries()
        if (current.size >= MAX_ITEMS) return CameraImport.LIBRARY_FULL
        val temp = File(dir, TEMP_FILE)
        temp.delete()
        val saved = importer.save(uri, temp)
        val kind = saved.kind
        if (saved.result != CameraImport.OK || kind == null) {
            temp.delete()
            return if (saved.result == CameraImport.OK) CameraImport.FAILED else saved.result
        }
        val entry = CameraEntry(kind, importer.displayName(uri).orEmpty(), freshId(current), saved.mime)
        if (!temp.renameTo(fileOf(entry))) {
            temp.delete()
            return CameraImport.FAILED
        }
        prefs.edit()
            .putString(KEY_INDEX, CameraIndex.encode(current + entry))
            .putString(KEY_ACTIVE, entry.id)
            .putBoolean(KEY_ON, true)
            .apply()
        return CameraImport.OK
    }

    private fun fileOf(entry: CameraEntry): File = File(dir, "${entry.id}.bin")

    private fun freshId(taken: List<CameraEntry>): String {
        while (true) {
            val id = UUID.randomUUID().toString().take(ID_LENGTH)
            if (taken.none { it.id == id }) return id
        }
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
        const val MAX_BYTES = 24L * 1024 * 1024
        const val MAX_SIDE = 1280
        const val MAX_ITEMS = 8
        private const val ID_LENGTH = 8
        private const val TEMP_FILE = "media.tmp"
        private const val LEGACY_FILE = "media.bin"
        private const val KEY_ON = "on"
        private const val KEY_MIRROR = "mirror"
        private const val KEY_ZOOM = "zoom"
        private const val KEY_TURN = "turn"
        private const val KEY_LOOP = "loop"
        private const val KEY_SPEED = "speed"
        private const val KEY_INDEX = "index"
        private const val KEY_ACTIVE = "active"
        private const val KEY_KIND = "kind"
        private const val KEY_ID = "id"
        private const val KEY_NAME = "name"
        private const val KEY_MIME = "mime"

        fun sampleFor(width: Int, height: Int): Int {
            var sample = 1
            val longest = maxOf(width, height)
            while (longest / (sample * 2) >= MAX_SIDE) sample *= 2
            return sample
        }
    }
}
