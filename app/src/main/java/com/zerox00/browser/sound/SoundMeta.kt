package com.zerox00.browser.sound

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever

internal object SoundMeta {
    fun durationMs(path: String): Long = fromRetriever(path).takeIf { it > 0L } ?: fromExtractor(path)

    private fun fromExtractor(path: String): Long {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            val formats = (0 until extractor.trackCount).map { extractor.getTrackFormat(it) }
            formats.filter { it.containsKey(MediaFormat.KEY_DURATION) }
                .maxOfOrNull { it.getLong(MediaFormat.KEY_DURATION) / 1000L } ?: 0L
        } catch (e: Exception) {
            0L
        } finally {
            extractor.release()
        }
    }

    private fun fromRetriever(path: String): Long {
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
}
