package com.fitviet.app.data.photos

import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressPhotoPathsTest {
    private val id = "3f2b6c1e-8a4d-4f1b-9c2e-1d2e3f4a5b6c"

    @Test
    fun `paths live in the private photo folder`() {
        val full = ProgressPhotoPaths.fullPath(id)
        assertEquals("progress_photos/$id.jpg", full)
        assertEquals("progress_photos/${id}_thumb.jpg", ProgressPhotoPaths.thumbPath(full))
        assertTrue(ProgressPhotoPaths.isOwnedPath(full))
        assertTrue(ProgressPhotoPaths.isOwnedPath(ProgressPhotoPaths.thumbPath(full)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an id with path characters is refused`() {
        ProgressPhotoPaths.fullPath("../evil")
    }

    @Test
    fun `paths outside the folder or with traversal are not owned`() {
        assertFalse(ProgressPhotoPaths.isOwnedPath("databases/fitviet.db"))
        assertFalse(ProgressPhotoPaths.isOwnedPath("progress_photos/../databases/fitviet.db"))
        assertFalse(ProgressPhotoPaths.isOwnedPath("progress_photos/a/b.jpg"))
        assertFalse(ProgressPhotoPaths.isOwnedPath("progress_photos/x.png"))
        assertFalse(ProgressPhotoPaths.isOwnedPath("/data/data/com.fitviet.app/files/progress_photos/$id.jpg"))
    }

    @Test
    fun `orphans are files no live row references`() {
        val live = listOf(ProgressPhotoEntity(id = 1, takenAt = 1, filePath = ProgressPhotoPaths.fullPath(id)))
        val files = listOf("$id.jpg", "${id}_thumb.jpg", "dead.jpg", "dead_thumb.jpg", "x.jpg.tmp")
        assertEquals(listOf("dead.jpg", "dead_thumb.jpg", "x.jpg.tmp"), ProgressPhotoPaths.orphanFiles(files, live))
        assertEquals(files, ProgressPhotoPaths.orphanFiles(files, emptyList()))
    }

    @Test
    fun `sample size keeps the decoded edge at or above the target`() {
        assertEquals(1, ProgressPhotoPaths.sampleSize(1200, 900, 1600))
        assertEquals(2, ProgressPhotoPaths.sampleSize(4000, 3000, 1600))
        assertEquals(8, ProgressPhotoPaths.sampleSize(3000, 4000, 360))
        assertEquals(1, ProgressPhotoPaths.sampleSize(3199, 100, 1600))
    }

    @Test
    fun `default compare pair is oldest versus newest`() {
        val a = ProgressPhotoEntity(id = 1, takenAt = 300, filePath = "p")
        val b = ProgressPhotoEntity(id = 2, takenAt = 100, filePath = "p")
        val c = ProgressPhotoEntity(id = 3, takenAt = 200, filePath = "p")
        assertEquals(b to a, ProgressPhotoPaths.defaultComparePair(listOf(a, b, c)))
        assertNull(ProgressPhotoPaths.defaultComparePair(listOf(a)))
    }

    @Test
    fun `exif date time parses in the given zone and rejects garbage`() {
        val zone = java.time.ZoneId.of("Asia/Ho_Chi_Minh")
        assertEquals(
            java.time.LocalDateTime.of(2026, 10, 1, 7, 30, 5).atZone(zone).toInstant().toEpochMilli(),
            ProgressPhotoPaths.parseExifDateTime("2026:10:01 07:30:05", zone),
        )
        assertNull(ProgressPhotoPaths.parseExifDateTime("0000:00:00 00:00:00", zone))
        assertNull(ProgressPhotoPaths.parseExifDateTime("yesterday", zone))
    }
}
