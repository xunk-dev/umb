package com.zerox00.browser.camera

import kotlin.coroutines.cancellation.CancellationException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.InputStream
import java.io.OutputStream

internal class CameraSaved(val result: CameraImport, val mime: String = "", val kind: CameraKind? = null)

internal class CameraImporter(private val app: Context) {
    fun save(uri: Uri, temp: File, check: () -> Unit): CameraSaved {
        val type = app.contentResolver.getType(uri).orEmpty()
        return when {
            type.startsWith("image/") -> saveImage(uri, temp)
            type.startsWith("video/") -> saveVideo(uri, temp, type, check)
            else -> CameraSaved(CameraImport.UNSUPPORTED)
        }
    }

    fun displayName(uri: Uri): String? = try {
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }

    private fun saveImage(uri: Uri, temp: File): CameraSaved = try {
        val resolver = app.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply { inSampleSize = CameraStore.sampleFor(bounds.outWidth, bounds.outHeight) }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        val turned = decoded?.let { upright(it, orientationOf(uri)) }
        if (turned == null) {
            CameraSaved(CameraImport.FAILED)
        } else {
            temp.outputStream().use { turned.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            CameraSaved(CameraImport.OK, "image/jpeg", CameraKind.IMAGE)
        }
    } catch (e: Exception) {
        CameraSaved(CameraImport.FAILED)
    } catch (e: OutOfMemoryError) {
        CameraSaved(CameraImport.FAILED)
    }

    private fun orientationOf(uri: Uri): Int = try {
        app.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (e: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun upright(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> matrix.postRotate(90f).also { matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> matrix.postRotate(270f).also { matrix.postScale(-1f, 1f) }
        }
        val longest = maxOf(source.width, source.height)
        if (longest > CameraStore.MAX_SIDE) {
            val scale = CameraStore.MAX_SIDE.toFloat() / longest
            matrix.postScale(scale, scale)
        }
        if (matrix.isIdentity) return source
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun saveVideo(uri: Uri, temp: File, type: String, check: () -> Unit): CameraSaved {
        val copied = try {
            app.contentResolver.openInputStream(uri)?.use { source ->
                val room = (temp.parentFile?.usableSpace ?: 0L) - RESERVE
                temp.outputStream().use { copyWithin(source, it, room, check) }
            } ?: CameraImport.FAILED
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CameraImport.FAILED
        }
        if (copied != CameraImport.OK) return CameraSaved(copied)
        if (!playable(temp.path)) return CameraSaved(CameraImport.UNSUPPORTED)
        val mime = if (type == "video/webm") "video/webm" else "video/mp4"
        return CameraSaved(CameraImport.OK, mime, CameraKind.VIDEO)
    }

    private fun playable(path: String): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            (0 until extractor.trackCount).any { index ->
                val format = extractor.getTrackFormat(index)
                format.getString("mime") in VIDEO_CODECS && decodable(format)
            }
        } catch (e: Exception) {
            false
        } finally {
            extractor.release()
        }
    }

    private fun decodable(format: MediaFormat): Boolean = try {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(format) != null
    } catch (e: Exception) {
        true
    }

    private fun copyWithin(input: InputStream, output: OutputStream, room: Long, check: () -> Unit): CameraImport {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            check()
            val read = input.read(buffer)
            if (read < 0) return CameraImport.OK
            total += read
            if (total > room) return CameraImport.NO_SPACE
            output.write(buffer, 0, read)
        }
    }

    private companion object {
        const val JPEG_QUALITY = 85
        const val BUFFER_SIZE = 65536
        const val RESERVE = 256L * 1024 * 1024
        val VIDEO_CODECS = setOf("video/avc", "video/x-vnd.on2.vp8", "video/x-vnd.on2.vp9", "video/av01", "video/hevc")
    }
}
