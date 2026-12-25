package com.zerox00.browser.camera

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever

object CameraPreview {
    const val WIDE = 4f / 3f
    const val TALL = 3f / 4f
    private const val MAX_SIDE = 960
    private const val LARGE_BYTES = 150L * 1024 * 1024

    fun aspect(tall: Boolean): Float = if (tall) TALL else WIDE

    fun frame(store: CameraStore, entry: CameraEntry, turn: Int = 0): Bitmap? = try {
        val raw = when (entry.kind) {
            CameraKind.IMAGE -> store.bytes(entry)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            CameraKind.VIDEO -> store.path(entry)?.let(::videoFrame)
        }
        raw?.let(::shrink)?.let { turned(it, turn) }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    fun durationMs(store: CameraStore, entry: CameraEntry): Long {
        if (entry.kind != CameraKind.VIDEO) return 0L
        val path = store.path(entry) ?: return 0L
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        } finally {
            retriever.release()
        }
    }

    fun warnings(store: CameraStore, entry: CameraEntry): List<CameraWarning> {
        if (entry.kind != CameraKind.VIDEO) return emptyList()
        val path = store.path(entry) ?: return emptyList()
        val found = mutableListOf<CameraWarning>()
        if (hevc(path)) found += CameraWarning.HEVC
        if (File(path).length() > LARGE_BYTES) found += CameraWarning.LARGE
        return found
    }

    private fun hevc(path: String): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            (0 until extractor.trackCount).any { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) == "video/hevc" }
        } catch (e: Exception) {
            false
        } finally {
            extractor.release()
        }
    }

    fun side(width: Int, height: Int): Float = if (height <= 0) 1f else minOf(1f, MAX_SIDE.toFloat() / maxOf(width, height))

    private fun videoFrame(path: String): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            retriever.release()
        }
    }

    private fun turned(source: Bitmap, turn: Int): Bitmap {
        if (turn == 0) return source
        val matrix = Matrix().apply { postRotate(turn.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun shrink(source: Bitmap): Bitmap {
        val scale = side(source.width, source.height)
        if (scale >= 1f) return source
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
