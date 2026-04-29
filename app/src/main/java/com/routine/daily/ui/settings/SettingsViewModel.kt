package com.routine.daily.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routine.daily.R
import com.routine.daily.data.repository.ImportExportRepository
import com.routine.daily.data.repository.SettingsRepository
import com.routine.daily.service.RoutineNotificationService
import com.routine.daily.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val importMessage: String? = null,
    val exportedJson: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val importExportRepository: ImportExportRepository,
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val transient = MutableStateFlow(TransientState())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.themeMode,
        settingsRepository.notificationsEnabled,
        transient,
    ) { theme, notifications, t ->
        SettingsUiState(
            themeMode = theme,
            notificationsEnabled = notifications,
            importMessage = t.importMessage,
            exportedJson = t.exportedJson,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            if (enabled) {
                RoutineNotificationService.start(appContext)
            } else {
                RoutineNotificationService.stop(appContext)
            }
        }
    }

    fun importData(jsonString: String) {
        viewModelScope.launch {
            val result = importExportRepository.importData(jsonString)
            val message = if (result.isSuccess) {
                if (settingsRepository.notificationsEnabled.first()) {
                    RoutineNotificationService.start(appContext)
                }
                appContext.getString(R.string.import_success)
            } else {
                appContext.getString(
                    R.string.import_error_with_reason,
                    result.exceptionOrNull()?.message ?: "unknown",
                )
            }
            transient.update { it.copy(importMessage = message) }
        }
    }

    fun exportData() {
        viewModelScope.launch {
            val json = importExportRepository.exportData()
            transient.update { it.copy(exportedJson = json) }
        }
    }

    fun clearImportMessage() {
        transient.update { it.copy(importMessage = null) }
    }

    fun clearExportedJson() {
        transient.update { it.copy(exportedJson = null) }
    }

    private data class TransientState(
        val importMessage: String? = null,
        val exportedJson: String? = null,
    )
}
