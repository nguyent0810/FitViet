package com.fitviet.app.ui.settings

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.backup.BackupManager
import com.fitviet.app.data.backup.BackupResult
import com.fitviet.app.data.export.BackupReminder
import com.fitviet.app.data.export.CsvExportResult
import com.fitviet.app.data.export.DataExportManager
import com.fitviet.app.data.export.ExportLabels
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.data.repository.SettingsRepository
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: SettingsEntity = SettingsEntity(),
    /** Feeds the "Nhắc nhở tập luyện" row's dynamic "N lịch ›" value (mockup) instead of a static
     * "›" that never reflected how many reminders actually exist. */
    val reminderCount: Int = 0,
    val showResetConfirmDialog: Boolean = false,
    /** True for one frame after [SettingsViewModel.confirmReset] completes — the screen observes
     * this to navigate all the way back to onboarding (see [SettingsViewModel]'s class doc for why
     * that needs an explicit nav call rather than relying on the reactive onboarding-completed
     * check `FitVietNavHost` already does on cold start). */
    val resetComplete: Boolean = false,
)

/** A finished backup/restore the screen still has to tell the user about (and, for a successful
 * restore, act on by restarting the app). Held as state, not a one-shot channel, so it survives
 * the screen being recreated mid-operation; the screen clears it via
 * [SettingsViewModel.consumeBackupEvent]. */
sealed interface BackupEvent {
    data class ExportFinished(val result: BackupResult) : BackupEvent

    data class RestoreFinished(val result: BackupResult) : BackupEvent

    /** W1-D — the CSV zip export finished. */
    data class CsvExportFinished(val result: CsvExportResult) : BackupEvent
}

/** W1-D — which Settings › Dữ liệu file operation is running (only one at a time). */
enum class DataOperation { Backup, Restore, CsvExport }

/**
 * Backs `ui/settings/SettingsScreen.kt` (feature #6, Gate 37). Read/write for language, units and
 * the rest time between sets all delegate to [ProfileRepository] — those settings already lived
 * there since Gate 6 and moving *where they're edited from* in the UI doesn't change *who owns the
 * data*. [SettingsRepository] is only consulted for the destructive reset, [BackupManager] for
 * backup/restore, [DataExportManager] for the CSV export and the backup reminder (W1-D).
 *
 * Reset navigation note: after [SettingsRepository.resetAppData] flips `SettingsEntity.onboardingCompleted`
 * back to `false`, simply letting that propagate through `FitVietNavHost`'s existing
 * `onboardingCompleted` check would NOT actually move the user anywhere — Compose Navigation's
 * `NavHost.startDestination` is only consulted on the graph's first composition, not on every
 * recomposition, and the already-live `NavController` would just keep sitting on whatever back
 * stack it had (e.g. still showing Settings). [resetComplete] exists so the screen can trigger an
 * explicit, imperative `navController.navigate(...)` back to the onboarding graph instead of
 * depending on that reactive (and here, ineffective) recomposition path.
 */
class SettingsViewModel(
    private val profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val remindersRepository: RemindersRepository,
    private val backupManager: BackupManager,
    private val dataExportManager: DataExportManager,
) : ViewModel() {
    private val showResetConfirmDialog = MutableStateFlow(false)
    private val resetComplete = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        profileRepository.observe(), remindersRepository.observeAll(), showResetConfirmDialog, resetComplete,
    ) { data, reminders, showConfirm, reset ->
        SettingsUiState(
            settings = data.settings,
            reminderCount = reminders.size,
            showResetConfirmDialog = showConfirm,
            resetComplete = reset,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _dataOperation = MutableStateFlow<DataOperation?>(null)

    /** Non-null while a backup, restore or CSV export is running — the screen disables the file
     * rows so a second tap can't start an overlapping file operation, and labels the busy one. */
    val dataOperation: StateFlow<DataOperation?> = _dataOperation.asStateFlow()

    private val _backupReminder = MutableStateFlow<BackupReminder?>(null)

    /** W1-D — "time to back up" banner in Settings › Dữ liệu (see BackupReminderPolicy). */
    val backupReminder: StateFlow<BackupReminder?> = _backupReminder.asStateFlow()

    private val _lastBackupAt = MutableStateFlow(dataExportManager.preferences.lastBackupAt)
    val lastBackupAt: StateFlow<Long?> = _lastBackupAt.asStateFlow()

    /** Called when Settings resumes: a workout finished or imported since may make a reminder due. */
    fun refreshBackupReminder() {
        viewModelScope.launch { _backupReminder.value = dataExportManager.backupReminder() }
    }

    /** "Để sau" on the backup reminder: hide it for a week. */
    fun snoozeBackupReminder() {
        dataExportManager.snoozeReminder()
        _backupReminder.value = null
    }

    private val _backupEvent = MutableStateFlow<BackupEvent?>(null)
    val backupEvent: StateFlow<BackupEvent?> = _backupEvent.asStateFlow()

    fun cycleLanguage() = viewModelScope.launch { profileRepository.cycleLanguage() }

    fun cycleUnits() = viewModelScope.launch { profileRepository.cycleUnits() }

    fun setAscendingSets(ascending: Boolean) = viewModelScope.launch { profileRepository.setAscendingSets(ascending) }

    fun setRestSeconds(seconds: Int) = viewModelScope.launch { profileRepository.setRestSeconds(seconds) }

    private val _bodyProfileForm = MutableStateFlow<BodyProfileForm?>(null)

    /** P0-4 — non-null while the body-profile sheet is open (Settings › Dinh dưỡng). */
    val bodyProfileForm: StateFlow<BodyProfileForm?> = _bodyProfileForm.asStateFlow()

    fun openBodyProfileSheet() = viewModelScope.launch { _bodyProfileForm.value = profileRepository.getBodyProfileForm() }

    fun dismissBodyProfileSheet() {
        _bodyProfileForm.value = null
    }

    fun saveBodyProfile(profile: BodyProfile) {
        _bodyProfileForm.value = null
        viewModelScope.launch { profileRepository.saveBodyProfile(profile) }
    }

    /** [uri] is the document the user just created through the system file picker. */
    fun exportBackup(uri: Uri) = runBackupOperation(DataOperation.Backup) {
        val result = backupManager.exportTo(uri)
        if (result == BackupResult.Success) {
            dataExportManager.recordBackup()
            _lastBackupAt.value = dataExportManager.preferences.lastBackupAt
            _backupReminder.value = null
        }
        BackupEvent.ExportFinished(result)
    }

    /** W1-D — [uri] is the .zip the user just created; [labels] are resolved in the UI's locale. */
    fun exportCsv(uri: Uri, labels: ExportLabels) = runBackupOperation(DataOperation.CsvExport) {
        BackupEvent.CsvExportFinished(dataExportManager.exportCsv(uri, labels))
    }

    /** [uri] is the document the user picked and then confirmed replacing their data with. On
     * success the backup is only *staged*; the screen restarts the app to apply it. */
    fun restoreBackup(uri: Uri) = runBackupOperation(DataOperation.Restore) {
        BackupEvent.RestoreFinished(backupManager.restoreFrom(uri))
    }

    fun consumeBackupEvent() {
        _backupEvent.value = null
    }

    private fun runBackupOperation(kind: DataOperation, operation: suspend () -> BackupEvent) {
        if (!_dataOperation.compareAndSet(expect = null, update = kind)) return
        viewModelScope.launch {
            try {
                _backupEvent.value = operation()
            } finally {
                _dataOperation.value = null
            }
        }
    }

    fun requestReset() {
        showResetConfirmDialog.value = true
    }

    fun dismissResetConfirm() {
        showResetConfirmDialog.value = false
    }

    fun confirmReset() {
        showResetConfirmDialog.value = false
        viewModelScope.launch {
            settingsRepository.resetAppData()
            // The reminder rows are gone, but their alarms live in the system, outside the
            // database: re-sync so nothing fires for a reminder that no longer exists. A failure
            // here must not strand the user on Settings with their data already wiped.
            try {
                remindersRepository.rescheduleAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not re-sync reminder alarms after reset", e)
            }
            resetComplete.value = true
        }
    }

    class Factory(
        private val profileRepository: ProfileRepository,
        private val settingsRepository: SettingsRepository,
        private val remindersRepository: RemindersRepository,
        private val backupManager: BackupManager,
        private val dataExportManager: DataExportManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(profileRepository, settingsRepository, remindersRepository, backupManager, dataExportManager) as T
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
