package com.zerox00.browser.sound

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

internal object MediaCut {
    private const val BUFFER_SIZE = 1 shl 20

    fun cut(source: File, startMs: Long, endMs: Long, scratch: File): Trimmed? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(source.path)
            val index = audioTrack(extractor) ?: return null
            extractor.selectTrack(index)
            val offset = write(extractor, extractor.getTrackFormat(index), startMs * 1000L, endMs * 1000L, scratch)
            if (offset == null) null else Trimmed(scratch.readBytes(), offset)
        } catch (e: Exception) {
            null
        } finally {
            extractor.release()
            scratch.delete()
        }
    }

    private fun audioTrack(extractor: MediaExtractor): Int? =
        (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
        }

    private fun write(extractor: MediaExtractor, format: MediaFormat, startUs: Long, endUs: Long, out: File): Long? {
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        val webm = mime == "audio/opus" || mime == "audio/vorbis"
        val container = if (webm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val first = extractor.sampleTime
        if (first < 0L) return null
        val muxer = MediaMuxer(out.path, container)
        try {
            val track = muxer.addTrack(format)
            muxer.start()
            val copied = copy(extractor, muxer, track, first, endUs)
            muxer.stop()
            return if (copied) maxOf(0L, (startUs - first) / 1000L) else null
        } finally {
            muxer.release()
        }
    }

    private fun copy(extractor: MediaExtractor, muxer: MediaMuxer, track: Int, first: Long, endUs: Long): Boolean {
        val buffer = ByteBuffer.allocate(BUFFER_SIZE)
        val info = MediaCodec.BufferInfo()
        var count = 0
        while (true) {
            val time = extractor.sampleTime
            if (time < 0L || (endUs > 0L && time > endUs)) return count > 0
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) return count > 0
            info.set(0, size, time - first, SampleFlags.bufferFlags(extractor))
            muxer.writeSampleData(track, buffer, info)
            count++
            extractor.advance()
        }
    }
}
