package com.fitviet.app.data.repository

import com.fitviet.app.data.local.SyncIds
import com.fitviet.app.data.local.dao.ProgressPhotoDao
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.photos.PhotoFileStore
import com.fitviet.app.data.photos.ProgressPhotoPaths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Progress photos (P1-9): rows in `progress_photos`, images in app-internal storage.
 *
 * Lifecycle: the file is written before the row is inserted (a crash in between leaves an orphan
 * file, swept by [sweepOrphans], never a row pointing at nothing); on delete the row is soft-deleted
 * before the file goes (a crash in between leaves an orphan file, never a visible broken photo).
 */
class ProgressPhotoRepository(
    private val dao: ProgressPhotoDao,
    private val files: PhotoFileStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeAll(): Flow<List<ProgressPhotoEntity>> = dao.observeAll()

    /**
     * Adds a photo. [writeFile] copies the image in under the given id and returns its relative path
     * (null = unreadable image). Returns the new row, or null when nothing was saved.
     */
    suspend fun add(takenAt: Long, writeFile: suspend (id: String) -> String?): ProgressPhotoEntity? {
        val uuid = SyncIds.newUuid()
        val path = writeFile(uuid) ?: return null
        val entity = ProgressPhotoEntity(takenAt = takenAt, filePath = path, uuid = uuid, updatedAt = clock())
        return try {
            entity.copy(id = dao.insert(entity))
        } catch (e: CancellationException) {
            files.delete(path)
            throw e
        } catch (e: Exception) {
            files.delete(path)
            throw e
        }
    }

    suspend fun delete(photo: ProgressPhotoEntity) {
        dao.softDelete(photo.id, clock())
        files.delete(photo.filePath)
    }

    /** Removes files no live row points at. Cheap; run once per process start. */
    suspend fun sweepOrphans() {
        val orphans = ProgressPhotoPaths.orphanFiles(files.listFileNames(), dao.getAll())
        if (orphans.isNotEmpty()) files.deleteFileNames(orphans)
    }
}
