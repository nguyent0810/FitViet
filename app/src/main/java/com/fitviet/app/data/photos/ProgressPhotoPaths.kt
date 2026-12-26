package com.fitviet.app.data.photos

import com.fitviet.app.data.local.entity.ProgressPhotoEntity

/**
 * Pure naming and lifecycle rules for progress photos (P1-9), kept free of Android types so they are
 * unit tested. Files live in `filesDir/progress_photos/`: app-internal storage (never MediaStore, so
 * never in the gallery), excluded from Google cloud backup by `res/xml*` backup rules.
 */
object ProgressPhotoPaths {
    const val DIR = "progress_photos"
    private const val FULL_SUFFIX = ".jpg"
    private const val THUMB_SUFFIX = "_thumb.jpg"

    /** Longest edge of the stored photo: plenty for a phone screen, ~300–600 KB as JPEG. */
    const val FULL_MAX_EDGE_PX = 1600

    /** Longest edge of the grid/strip thumbnail. */
    const val THUMB_MAX_EDGE_PX = 360

    private val SAFE_NAME = Regex("[A-Za-z0-9-]+")

    /** Relative (to `filesDir`) path of a photo's full image. [id] is the row's uuid. */
    fun fullPath(id: String): String {
        require(SAFE_NAME.matches(id)) { "unsafe photo id" }
        return "$DIR/$id$FULL_SUFFIX"
    }

    /** The thumbnail that belongs to a full-image path from [fullPath]. */
    fun thumbPath(fullPath: String): String = fullPath.removeSuffix(FULL_SUFFIX) + THUMB_SUFFIX

    /**
     * True when [relativePath] points at a file directly inside [DIR] with a name this class could
     * have produced. Guards every file operation, so a tampered backup row can never make the app
     * read or delete files elsewhere (e.g. `../databases/fitviet.db`).
     */
    fun isOwnedPath(relativePath: String): Boolean {
        if (!relativePath.startsWith("$DIR/")) return false
        val name = relativePath.removePrefix("$DIR/")
        val stem = when {
            name.endsWith(THUMB_SUFFIX) -> name.removeSuffix(THUMB_SUFFIX)
            name.endsWith(FULL_SUFFIX) -> name.removeSuffix(FULL_SUFFIX)
            else -> return false
        }
        return SAFE_NAME.matches(stem)
    }

    /**
     * Files in [DIR] that no live row references (left behind by a crash between writing the file and
     * inserting the row, or by a restored backup). [fileNames] are bare names inside [DIR].
     */
    fun orphanFiles(fileNames: Collection<String>, livePhotos: Collection<ProgressPhotoEntity>): List<String> {
        val referenced = livePhotos.flatMap { listOf(it.filePath, thumbPath(it.filePath)) }
            .map { it.removePrefix("$DIR/") }
            .toSet()
        return fileNames.filter { it !in referenced }
    }

    /** Power-of-two decode sample size so the decoded bitmap's longest edge is >= [maxEdge] but not
     * needlessly larger (BitmapFactory.Options.inSampleSize semantics). */
    fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / (sample * 2) >= maxEdge) sample *= 2
        return sample
    }

    private val EXIF_FORMAT: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    /** EXIF "yyyy:MM:dd HH:mm:ss" (camera local time) -> epoch millis in [zone]; null if malformed. */
    fun parseExifDateTime(raw: String, zone: java.time.ZoneId): Long? = try {
        java.time.LocalDateTime.parse(raw.trim(), EXIF_FORMAT).atZone(zone).toInstant().toEpochMilli()
    } catch (e: java.time.format.DateTimeParseException) {
        null
    }

    /** Default pair for the before/after compare: oldest and newest photo, or null with fewer than 2.
     * [photos] in any order. */
    fun defaultComparePair(photos: List<ProgressPhotoEntity>): Pair<ProgressPhotoEntity, ProgressPhotoEntity>? {
        if (photos.size < 2) return null
        val sorted = photos.sortedWith(compareBy({ it.takenAt }, { it.id }))
        return sorted.first() to sorted.last()
    }
}
