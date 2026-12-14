package com.umbra.browser.backup

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupZip {
    private const val JSON_ENTRY = "backup.json"
    private const val MAX_JSON = 4L * 1024 * 1024
    private const val MAX_SOUND = 8L * 1024 * 1024
    private const val MAX_TOTAL = 96L * 1024 * 1024
    private const val MAX_ENTRIES = 300
    private val soundName = Regex("^sounds/([A-Za-z0-9_-]{1,64})\\.bin$")

    fun soundId(entry: String): String? = soundName.matchEntire(entry)?.groupValues?.get(1)

    fun write(context: Context, out: OutputStream): Boolean = try {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_ENTRY))
            zip.write(BackupCodec.encode(BackupPrefs.dump(context)).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            soundFiles(context).forEach { file ->
                zip.putNextEntry(ZipEntry("sounds/" + file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        true
    } catch (e: IOException) {
        false
    } catch (e: RuntimeException) {
        false
    }

    fun read(context: Context, input: InputStream): Boolean {
        val stage = File(context.cacheDir, "restore")
        stage.deleteRecursively()
        stage.mkdirs()
        return try {
            val json = unpack(input, stage) ?: return false
            val data = BackupCodec.decode(json) ?: return false
            copySounds(context, stage)
            if (!BackupPrefs.apply(context, data)) return false
            dropOtherSounds(context, stage)
            true
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun soundFiles(context: Context): List<File> =
        File(context.filesDir, "sounds").listFiles { f -> f.isFile && soundId("sounds/" + f.name) != null }?.toList().orEmpty()

    private fun unpack(input: InputStream, stage: File): String? {
        var json: String? = null
        var total = 0L
        var entries = 0
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (++entries > MAX_ENTRIES) return null
                val id = soundId(entry.name)
                if (entry.name == JSON_ENTRY) {
                    val buffer = ByteArrayOutputStream()
                    val size = copyLimited(zip, buffer, MAX_JSON)
                    if (size < 0) return null
                    total += size
                    json = buffer.toString("UTF-8")
                } else if (id != null) {
                    val target = File(stage, "$id.bin")
                    val size = target.outputStream().use { copyLimited(zip, it, MAX_SOUND) }
                    if (size < 0) return null
                    total += size
                }
                if (total > MAX_TOTAL) return null
                entry = zip.nextEntry
            }
        }
        return json
    }

    private fun copyLimited(input: InputStream, out: OutputStream, limit: Long): Long {
        val buffer = ByteArray(16384)
        var total = 0L
        var count = input.read(buffer)
        while (count >= 0) {
            total += count
            if (total > limit) return -1
            out.write(buffer, 0, count)
            count = input.read(buffer)
        }
        return total
    }

    private fun stagedSounds(stage: File): List<File> =
        stage.listFiles { f -> f.name.endsWith(".bin") }.orEmpty().toList()

    private fun copySounds(context: Context, stage: File) {
        val dir = File(context.filesDir, "sounds")
        dir.mkdirs()
        stagedSounds(stage).forEach { it.copyTo(File(dir, it.name), overwrite = true) }
    }

    private fun dropOtherSounds(context: Context, stage: File) {
        val keep = stagedSounds(stage).map { it.name }.toSet()
        File(context.filesDir, "sounds").listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }
}
