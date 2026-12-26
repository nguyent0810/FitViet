package com.fitviet.app.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.health.HealthConnectAvailability
import com.fitviet.app.health.HealthConnectManager
import com.fitviet.app.health.HealthPermissions
import com.fitviet.app.health.WeightImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Health Connect settings page shows. */
data class HealthConnectUiState(
    val availability: HealthConnectAvailability? = null,
    val enabled: Boolean = false,
    val granted: Set<String> = emptySet(),
    /** The user came back from the permission dialog without the write permissions. */
    val permissionDenied: Boolean = false,
    val importing: Boolean = false,
) {
    val canRead: Boolean get() = HealthPermissions.READ_WEIGHT in granted
    /** On, but the write permissions were revoked in Health Connect since. */
    val permissionsRevoked: Boolean get() = enabled && !granted.containsAll(HealthPermissions.REQUIRED_FOR_SYNC)
}

enum class HealthEvent { Enabled, Disabled, Imported, ImportedNone, ImportNoPermission, ImportFailed, Unavailable }

class HealthConnectViewModel(
    private val manager: HealthConnectManager,
    private val packageName: String,
    private val onWeightsImported: suspend () -> Unit,
) : ViewModel() {
    private val _state = MutableStateFlow(HealthConnectUiState(enabled = manager.enabled.value))
    val state: StateFlow<HealthConnectUiState> = _state.asStateFlow()

    private val _event = MutableStateFlow<Pair<HealthEvent, Int>?>(null)
    val event: StateFlow<Pair<HealthEvent, Int>?> = _event.asStateFlow()

    init {
        refresh()
    }

    /** Re-reads availability and permissions (on open and whenever the screen resumes: the user may
     * have installed Health Connect or changed permissions there). */
    fun refresh() {
        viewModelScope.launch {
            val availability = manager.gateway.availability()
            val granted = if (availability == HealthConnectAvailability.AVAILABLE) safeGranted() else emptySet()
            _state.update { it.copy(availability = availability, granted = granted, enabled = manager.enabled.value) }
        }
    }

    private suspend fun safeGranted(): Set<String> = try {
        manager.gateway.grantedPermissions()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptySet()
    }

    /** Result of the Health Connect permission dialog. */
    fun onPermissionResult(granted: Set<String>) {
        val enabledNow = manager.enable(granted)
        _state.update { it.copy(granted = granted, enabled = manager.enabled.value, permissionDenied = !enabledNow) }
        if (enabledNow) _event.value = HealthEvent.Enabled to 0
    }

    /** Turning on with permissions already granted skips the dialog. Returns true when the caller
     * must launch the permission request. */
    fun requestEnable(): Boolean {
        val current = _state.value
        if (current.availability != HealthConnectAvailability.AVAILABLE) {
            _event.value = HealthEvent.Unavailable to 0
            return false
        }
        if (current.granted.containsAll(HealthPermissions.REQUIRED_FOR_SYNC)) {
            onPermissionResult(current.granted)
            return false
        }
        return true
    }

    fun disable() {
        manager.disable()
        _state.update { it.copy(enabled = false, permissionDenied = false) }
        _event.value = HealthEvent.Disabled to 0
    }

    fun importWeights() {
        if (_state.value.importing) return
        _state.update { it.copy(importing = true) }
        viewModelScope.launch {
            val result = manager.importWeights(packageName)
            _event.value = when (result) {
                is WeightImportResult.Imported -> {
                    if (result.count > 0) onWeightsImported()
                    (if (result.count > 0) HealthEvent.Imported else HealthEvent.ImportedNone) to result.count
                }
                WeightImportResult.NoPermission -> HealthEvent.ImportNoPermission to 0
                WeightImportResult.Failed -> HealthEvent.ImportFailed to 0
            }
            _state.update { it.copy(importing = false) }
        }
    }

    fun consumeEvent() {
        _event.value = null
    }

    class Factory(
        private val manager: HealthConnectManager,
        private val packageName: String,
        private val onWeightsImported: suspend () -> Unit,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HealthConnectViewModel(manager, packageName, onWeightsImported) as T
    }
}
