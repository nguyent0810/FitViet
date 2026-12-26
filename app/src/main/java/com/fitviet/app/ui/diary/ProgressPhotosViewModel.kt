package com.fitviet.app.ui.diary

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.photos.ProgressPhotoPaths
import com.fitviet.app.data.photos.ProgressPhotoStore
import com.fitviet.app.data.repository.ProgressPhotoRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PhotoEvent { Saved, ImportFailed, Deleted }

data class ProgressPhotosUiState(
    val isLoaded: Boolean = false,
    /** Newest first. */
    val photos: List<ProgressPhotoEntity> = emptyList(),
    /** Ids picked for compare/delete, in pick order (max 2). */
    val selectedIds: List<Long> = emptyList(),
    val isBusy: Boolean = false,
    /** Non-null while the before/after view is open: (older, newer). */
    val comparing: Pair<ProgressPhotoEntity, ProgressPhotoEntity>? = null,
) {
    val selectedPhotos: List<ProgressPhotoEntity> get() = selectedIds.mapNotNull { id -> photos.firstOrNull { it.id == id } }

    /** What "So sánh" would open: the two selected photos, else oldest vs newest. */
    val comparePair: Pair<ProgressPhotoEntity, ProgressPhotoEntity>?
        get() = if (selectedPhotos.size == 2) ProgressPhotoPaths.defaultComparePair(selectedPhotos) else ProgressPhotoPaths.defaultComparePair(photos)
}

class ProgressPhotosViewModel(
    private val repository: ProgressPhotoRepository,
    private val store: ProgressPhotoStore,
) : ViewModel() {
    private val selection = MutableStateFlow<List<Long>>(emptyList())
    private val busy = MutableStateFlow(false)
    private val comparing = MutableStateFlow<Pair<ProgressPhotoEntity, ProgressPhotoEntity>?>(null)

    private val _event = MutableStateFlow<PhotoEvent?>(null)
    val event: StateFlow<PhotoEvent?> = _event.asStateFlow()

    val uiState: StateFlow<ProgressPhotosUiState> = combine(repository.observeAll(), selection, busy, comparing) { photos, selected, isBusy, compare ->
        val liveIds = photos.map { it.id }.toSet()
        ProgressPhotosUiState(
            isLoaded = true,
            photos = photos,
            selectedIds = selected.filter { it in liveIds },
            isBusy = isBusy,
            comparing = compare,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressPhotosUiState())

    suspend fun loadThumbnail(path: String): Bitmap? = store.loadThumbnail(path)

    suspend fun loadFull(path: String): Bitmap? = store.loadFull(path)

    fun newCameraFile(): File = store.newCameraCaptureFile()

    /** Imports [uri] (gallery pick or camera output). [cleanup] runs afterwards (deletes the camera
     * scratch file). */
    fun add(uri: Uri, cleanup: () -> Unit = {}) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                // A gallery photo keeps the date it was taken (EXIF); a fresh camera shot is "now".
                val takenAt = store.readTakenAt(uri) ?: System.currentTimeMillis()
                val saved = repository.add(takenAt) { id -> store.import(uri, id) }
                _event.value = if (saved != null) PhotoEvent.Saved else PhotoEvent.ImportFailed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Saving a progress photo failed", e)
                _event.value = PhotoEvent.ImportFailed
            } finally {
                runCatching(cleanup)
                busy.value = false
            }
        }
    }

    fun toggleSelection(photo: ProgressPhotoEntity) {
        val current = selection.value
        selection.value = when {
            photo.id in current -> current - photo.id
            current.size >= 2 -> listOf(current.last(), photo.id)
            else -> current + photo.id
        }
    }

    fun clearSelection() {
        selection.value = emptyList()
    }

    fun openCompare() {
        comparing.value = uiState.value.comparePair
    }

    fun closeCompare() {
        comparing.value = null
    }

    fun deleteSelected() {
        val toDelete = uiState.value.selectedPhotos
        if (toDelete.isEmpty()) return
        selection.value = emptyList()
        viewModelScope.launch {
            toDelete.forEach { repository.delete(it) }
            _event.value = PhotoEvent.Deleted
        }
    }

    fun consumeEvent() {
        _event.value = null
    }

    class Factory(private val repository: ProgressPhotoRepository, private val store: ProgressPhotoStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProgressPhotosViewModel(repository, store) as T
    }

    private companion object {
        const val TAG = "ProgressPhotosVM"
    }
}
