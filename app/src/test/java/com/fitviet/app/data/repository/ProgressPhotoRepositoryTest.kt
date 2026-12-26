package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ProgressPhotoDao
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.photos.PhotoFileStore
import com.fitviet.app.data.photos.ProgressPhotoPaths
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressPhotoRepositoryTest {
    private val log = mutableListOf<String>()

    private inner class FakeDao(var failInsert: Boolean = false) : ProgressPhotoDao {
        val rows = MutableStateFlow<List<ProgressPhotoEntity>>(emptyList())
        override fun observeAll(): Flow<List<ProgressPhotoEntity>> = rows
        override suspend fun getById(id: Long) = rows.value.firstOrNull { it.id == id && it.deletedAt == null }
        override suspend fun insert(photo: ProgressPhotoEntity): Long {
            if (failInsert) throw IllegalStateException("disk full")
            val id = rows.value.size + 1L
            rows.value = rows.value + photo.copy(id = id)
            log += "insert:${photo.filePath}"
            return id
        }
        override suspend fun update(photo: ProgressPhotoEntity) = Unit
        override suspend fun softDelete(id: Long, nowMillis: Long) {
            rows.value = rows.value.map { if (it.id == id) it.copy(deletedAt = nowMillis) else it }
            log += "softDelete:$id"
        }
        override suspend fun getAll() = rows.value.filter { it.deletedAt == null }
        override suspend fun deleteAll() { rows.value = emptyList() }
    }

    private inner class FakeFiles : PhotoFileStore {
        val files = mutableSetOf<String>()
        override suspend fun delete(relativePath: String) {
            files -= relativePath.removePrefix("${ProgressPhotoPaths.DIR}/")
            files -= ProgressPhotoPaths.thumbPath(relativePath).removePrefix("${ProgressPhotoPaths.DIR}/")
            log += "deleteFile:$relativePath"
        }
        override suspend fun deleteAll() { files.clear() }
        override suspend fun listFileNames() = files.toList()
        override suspend fun deleteFileNames(names: Collection<String>) { files -= names.toSet() }
    }

    private val files = FakeFiles()

    private fun writer(ok: Boolean = true): suspend (String) -> String? = { id ->
        if (ok) {
            val path = ProgressPhotoPaths.fullPath(id)
            files.files += "$id.jpg"
            files.files += "${id}_thumb.jpg"
            log += "write:$path"
            path
        } else {
            null
        }
    }

    @Test
    fun `add writes the file before inserting the row, named by the row uuid`() = runTest {
        val dao = FakeDao()
        val repo = ProgressPhotoRepository(dao, files, clock = { 42L })
        val saved = repo.add(takenAt = 1000L, writeFile = writer())
        assertNotNull(saved)
        assertTrue(log[0].startsWith("write:") && log[1].startsWith("insert:"))
        assertEquals(ProgressPhotoPaths.fullPath(saved!!.uuid), saved.filePath)
        assertEquals(1000L, saved.takenAt)
        assertEquals(42L, saved.updatedAt)
    }

    @Test
    fun `an unreadable image saves nothing`() = runTest {
        val dao = FakeDao()
        assertNull(ProgressPhotoRepository(dao, files).add(1L, writer(ok = false)))
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `a failed insert removes the written file`() = runTest {
        val dao = FakeDao(failInsert = true)
        val repo = ProgressPhotoRepository(dao, files)
        val result = runCatching { repo.add(1L, writer()) }
        assertTrue(result.isFailure)
        assertTrue(files.files.isEmpty())
    }

    @Test
    fun `delete soft-deletes the row before removing the file`() = runTest {
        val dao = FakeDao()
        val repo = ProgressPhotoRepository(dao, files)
        val saved = repo.add(1L, writer())!!
        log.clear()
        repo.delete(saved)
        assertEquals(listOf("softDelete:${saved.id}", "deleteFile:${saved.filePath}"), log)
        assertTrue(files.files.isEmpty())
        assertNotNull(dao.rows.value.single().deletedAt)
    }

    @Test
    fun `sweep removes only files without a live row`() = runTest {
        val dao = FakeDao()
        val repo = ProgressPhotoRepository(dao, files)
        val kept = repo.add(1L, writer())!!
        files.files += "orphan.jpg"
        repo.sweepOrphans()
        assertEquals(setOf("${kept.uuid}.jpg", "${kept.uuid}_thumb.jpg"), files.files)
    }
}
