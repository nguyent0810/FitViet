package com.fitviet.app.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import android.util.LruCache
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads, writes and deletes progress-photo files in `filesDir/progress_photos/` (see
 * [ProgressPhotoPaths] for the rules). Every imported image is decoded and re-encoded as JPEG, which
 * also drops its EXIF block: a body photo should not carry the GPS position or camera serial it was
 * taken with. Orientation is applied to the pixels first, so nothing depends on EXIF afterwards.
 */
class ProgressPhotoStore(context: Context) : PhotoFileStore {
    private val appContext = context.applicationContext
    private val filesDir: File get() = appContext.filesDir
    private val dir: File get() = File(filesDir, ProgressPhotoPaths.DIR)

    /** Decoded thumbnails (and the few full images a compare view holds), sized by bytes. */
    private val cache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Scratch file the camera app writes into; shared through FileProvider (`cache/camera/`). */
    fun newCameraCaptureFile(): File {
        val cameraDir = File(appContext.cacheDir, CAMERA_DIR).apply { mkdirs() }
        return File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
    }

    /**
     * Copies the image at [source] into app storage as photo [id] (+ its thumbnail). Returns the
     * relative path to store in the row, or null when the image could not be read.
     */
    suspend fun import(source: Uri, id: String): String? = withContext(Dispatchers.IO) {
        val relative = ProgressPhotoPaths.fullPath(id)
        val target = File(filesDir, relative)
        val thumb = File(filesDir, ProgressPhotoPaths.thumbPath(relative))
        try {
            dir.mkdirs()
            val full = decodeOriented(source, ProgressPhotoPaths.FULL_MAX_EDGE_PX)
                ?: return@withContext null.also { Log.w(TAG, "Picked file is not a decodable image") }
            writeJpeg(full, target, FULL_QUALITY)
            val small = scaleToEdge(full, ProgressPhotoPaths.THUMB_MAX_EDGE_PX)
            writeJpeg(small, thumb, THUMB_QUALITY)
            cache.put(thumb.path, small)
            if (small !== full) full.recycle()
            relative
        } catch (e: IOException) {
            Log.w(TAG, "Importing a progress photo failed", e)
            target.delete()
            thumb.delete()
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "No access to the picked photo", e)
            null
        }
    }

    /**
     * When the picked image was taken, from its EXIF DateTimeOriginal (local time), so a photo chosen
     * from the gallery lands on its real date rather than today. Null when absent, unreadable or in
     * the future.
     */
    suspend fun readTakenAt(source: Uri, nowMillis: Long = System.currentTimeMillis()): Long? = withContext(Dispatchers.IO) {
        try {
            val raw = appContext.contentResolver.openInputStream(source)?.use { stream ->
                ExifInterface(stream).let { it.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: it.getAttribute(ExifInterface.TAG_DATETIME) }
            } ?: return@withContext null
            ProgressPhotoPaths.parseExifDateTime(raw, java.time.ZoneId.systemDefault())?.takeIf { it <= nowMillis }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }

    /** The decoded thumbnail, or null when the file is missing (e.g. a row from a restored backup). */
    suspend fun loadThumbnail(relativePath: String): Bitmap? =
        load(ProgressPhotoPaths.thumbPath(relativePath), ProgressPhotoPaths.THUMB_MAX_EDGE_PX)
            ?: load(relativePath, ProgressPhotoPaths.THUMB_MAX_EDGE_PX)

    suspend fun loadFull(relativePath: String): Bitmap? = load(relativePath, ProgressPhotoPaths.FULL_MAX_EDGE_PX)

    private suspend fun load(relativePath: String, maxEdge: Int): Bitmap? {
        if (!ProgressPhotoPaths.isOwnedPath(relativePath)) return null
        val file = File(filesDir, relativePath)
        cache.get(file.path)?.let { return it }
        return withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0) return@withContext null
            val options = BitmapFactory.Options().apply {
                inSampleSize = ProgressPhotoPaths.sampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
            }
            BitmapFactory.decodeFile(file.path, options)?.also { cache.put(file.path, it) }
        }
    }

    /** Deletes a photo's image and thumbnail. Ignores paths this store doesn't own. */
    override suspend fun delete(relativePath: String): Unit = withContext(Dispatchers.IO) {
        if (!ProgressPhotoPaths.isOwnedPath(relativePath)) return@withContext
        listOf(relativePath, ProgressPhotoPaths.thumbPath(relativePath)).forEach { path ->
            val file = File(filesDir, path)
            cache.remove(file.path)
            file.delete()
        }
    }

    /** "Reset app data": removes the whole photo folder and any camera scratch files. */
    override suspend fun deleteAll(): Unit = withContext(Dispatchers.IO) {
        cache.evictAll()
        dir.deleteRecursively()
        File(appContext.cacheDir, CAMERA_DIR).deleteRecursively()
        Unit
    }

    /** Bare file names currently in the photo folder. */
    override suspend fun listFileNames(): List<String> = withContext(Dispatchers.IO) { dir.list()?.toList().orEmpty() }

    override suspend fun deleteFileNames(names: Collection<String>): Unit = withContext(Dispatchers.IO) {
        names.map { "${ProgressPhotoPaths.DIR}/$it" }.filter(ProgressPhotoPaths::isOwnedPath).forEach { File(filesDir, it).delete() }
    }

    private fun decodeOriented(source: Uri, maxEdge: Int): Bitmap? {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Bounds-only decoding returns null by design: check the stream opened, not the result.
        val opened = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds); true } ?: false
        if (!opened) return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = ProgressPhotoPaths.sampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        }
        val decoded = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val rotation = resolver.openInputStream(source)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scaled = scaleToEdge(decoded, maxEdge)
        if (scaled !== decoded) decoded.recycle()
        if (rotation == 0f) return scaled
        val rotated = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, Matrix().apply { postRotate(rotation) }, true)
        if (rotated !== scaled) scaled.recycle()
        return rotated
    }

    private fun scaleToEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val factor = maxEdge.toFloat() / longest
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt().coerceAtLeast(1), (bitmap.height * factor).toInt().coerceAtLeast(1), true)
    }

    private fun writeJpeg(bitmap: Bitmap, target: File, quality: Int) {
        val temp = File(target.parentFile, target.name + ".tmp")
        temp.outputStream().use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) throw IOException("JPEG encode failed")
        }
        if (!temp.renameTo(target)) {
            temp.delete()
            throw IOException("Could not move photo into place")
        }
    }

    private companion object {
        const val TAG = "ProgressPhotoStore"
        const val CAMERA_DIR = "camera"
        const val FULL_QUALITY = 88
        const val THUMB_QUALITY = 80
        const val CACHE_BYTES = 24 * 1024 * 1024
    }
}
