package com.umbra.browser.sound

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.io.OutputStream

internal class ImportOutcome(val result: ImportResult, val name: String)

internal class SoundImporter(private val context: Context) {
    private val resolver = context.contentResolver

    fun import(uri: Uri, target: File): ImportOutcome {
        val name = PickedName.of(context, uri) ?: "sound"
        val temp = File(target.parentFile, target.name + ".tmp")
        val type = resolver.getType(uri).orEmpty()
        var result = if (type.startsWith("audio/")) copyToTemp(uri, temp) else pullAudio(uri, temp, type)
        if (result == ImportResult.OK && temp.length() > MAX_BYTES) result = ImportResult.TOO_LARGE
        if (result == ImportResult.OK && !AudioExtractor.hasAudio(temp.path)) result = ImportResult.UNSUPPORTED
        if (result == ImportResult.OK && !temp.renameTo(target)) result = ImportResult.FAILED
        temp.delete()
        return ImportOutcome(result, name)
    }

    private fun pullAudio(uri: Uri, temp: File, type: String): ImportResult {
        val extracted = AudioExtractor.extract(context, uri, temp)
        if (extracted == ImportResult.OK || extracted == ImportResult.TOO_LARGE) return extracted
        if (extracted == ImportResult.NO_AUDIO && type.startsWith("video/")) return extracted
        temp.delete()
        return copyToTemp(uri, temp)
    }

    private fun copyToTemp(uri: Uri, temp: File): ImportResult = try {
        val input = resolver.openInputStream(uri)
        if (input == null) {
            ImportResult.FAILED
        } else {
            input.use { source -> temp.outputStream().use { target -> copyBounded(source, target) } }
        }
    } catch (e: Exception) {
        ImportResult.FAILED
    }

    private fun copyBounded(input: InputStream, output: OutputStream): ImportResult {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return ImportResult.OK
            total += read
            if (total > MAX_BYTES) return ImportResult.TOO_LARGE
            output.write(buffer, 0, read)
        }
    }

    companion object {
        const val MAX_BYTES = 8L * 1024 * 1024
        private const val BUFFER_SIZE = 65536
    }
}
