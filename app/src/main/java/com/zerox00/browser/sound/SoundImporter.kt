package com.zerox00.browser.sound

import kotlin.coroutines.cancellation.CancellationException
import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.io.OutputStream

internal class ImportOutcome(val result: ImportResult, val name: String)

internal class SoundImporter(private val context: Context) {
    private val resolver = context.contentResolver

    fun import(uri: Uri, target: File, check: () -> Unit): ImportOutcome {
        val name = PickedName.of(context, uri) ?: "sound"
        val temp = File(target.parentFile, target.name + ".tmp")
        try {
            return ImportOutcome(load(uri, temp, target, check), name)
        } finally {
            temp.delete()
        }
    }

    private fun load(uri: Uri, temp: File, target: File, check: () -> Unit): ImportResult {
        val type = resolver.getType(uri).orEmpty()
        var result = if (type.startsWith("audio/")) copyToTemp(uri, temp, check) else pullAudio(uri, temp, type, check)
        if (result == ImportResult.OK && temp.length() > MAX_BYTES) result = ImportResult.TOO_LARGE
        if (result == ImportResult.OK && !AudioExtractor.hasAudio(temp.path)) result = ImportResult.UNSUPPORTED
        if (result == ImportResult.OK) result = checkLength(SoundMeta.durationMs(temp.path))
        check()
        if (result == ImportResult.OK && !temp.renameTo(target)) result = ImportResult.FAILED
        return result
    }

    private fun checkLength(ms: Long): ImportResult = when {
        ms <= 0L -> ImportResult.UNSUPPORTED
        ms > MAX_DURATION_MS -> ImportResult.TOO_LONG
        else -> ImportResult.OK
    }

    private fun pullAudio(uri: Uri, temp: File, type: String, check: () -> Unit): ImportResult {
        val extracted = AudioExtractor.extract(context, uri, temp, check)
        if (extracted == ImportResult.OK || extracted == ImportResult.TOO_LARGE) return extracted
        if (extracted == ImportResult.NO_AUDIO && type.startsWith("video/")) return extracted
        temp.delete()
        val copied = copyToTemp(uri, temp, check)
        val video = type.startsWith("video/")
        return if (video && copied == ImportResult.TOO_LARGE) ImportResult.UNSUPPORTED else copied
    }

    private fun copyToTemp(uri: Uri, temp: File, check: () -> Unit): ImportResult = try {
        val input = resolver.openInputStream(uri)
        if (input == null) {
            ImportResult.FAILED
        } else {
            input.use { source -> temp.outputStream().use { target -> copyBounded(source, target, check) } }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ImportResult.FAILED
    }

    private fun copyBounded(input: InputStream, output: OutputStream, check: () -> Unit): ImportResult {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            check()
            val read = input.read(buffer)
            if (read < 0) return ImportResult.OK
            total += read
            if (total > MAX_BYTES) return ImportResult.TOO_LARGE
            output.write(buffer, 0, read)
        }
    }

    companion object {
        const val MAX_BYTES = 50L * 1024 * 1024
        private const val MAX_DURATION_MS = 15 * 60_000L
        private const val BUFFER_SIZE = 65536
    }
}
