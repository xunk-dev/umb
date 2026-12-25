package com.zerox00.browser.sound

import kotlin.coroutines.cancellation.CancellationException
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer

internal object AudioExtractor {
    private const val BUFFER_SIZE = 1 shl 20

    private class TooLarge : Exception()

    fun extract(context: Context, uri: Uri, out: File, check: () -> Unit): ImportResult {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            val index = audioTrack(extractor) ?: return ImportResult.NO_AUDIO
            extractor.selectTrack(index)
            mux(extractor, extractor.getTrackFormat(index), out, check)
            ImportResult.OK
        } catch (e: CancellationException) {
            throw e
        } catch (e: TooLarge) {
            ImportResult.TOO_LARGE
        } catch (e: Exception) {
            ImportResult.UNSUPPORTED
        } finally {
            extractor.release()
        }
    }

    fun hasAudio(path: String): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            audioTrack(extractor) != null
        } catch (e: Exception) {
            false
        } finally {
            extractor.release()
        }
    }

    private fun audioTrack(extractor: MediaExtractor): Int? =
        (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
        }

    private fun mux(extractor: MediaExtractor, format: MediaFormat, out: File, check: () -> Unit) {
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        if (mime == MediaFormat.MIMETYPE_AUDIO_MPEG) return copyFrames(extractor, out, check)
        val webm = mime == "audio/opus" || mime == "audio/vorbis"
        val container = if (webm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        val muxer = MediaMuxer(out.path, container)
        try {
            val track = muxer.addTrack(format)
            muxer.start()
            copySamples(extractor, muxer, track, check)
            muxer.stop()
        } finally {
            muxer.release()
        }
    }

    private fun copyFrames(extractor: MediaExtractor, out: File, check: () -> Unit) {
        val buffer = ByteBuffer.allocate(BUFFER_SIZE)
        var total = 0L
        out.outputStream().use { sink ->
            while (true) {
                check()
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                total += size
                if (total > SoundImporter.MAX_BYTES) throw TooLarge()
                sink.write(buffer.array(), 0, size)
                extractor.advance()
            }
        }
    }

    private fun copySamples(extractor: MediaExtractor, muxer: MediaMuxer, track: Int, check: () -> Unit) {
        val buffer = ByteBuffer.allocate(BUFFER_SIZE)
        val info = MediaCodec.BufferInfo()
        var total = 0L
        while (true) {
            check()
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) return
            total += size
            if (total > SoundImporter.MAX_BYTES) throw TooLarge()
            info.set(0, size, extractor.sampleTime, SampleFlags.bufferFlags(extractor))
            muxer.writeSampleData(track, buffer, info)
            extractor.advance()
        }
    }
}
