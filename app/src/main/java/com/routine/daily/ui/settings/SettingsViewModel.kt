package com.routine.daily.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routine.daily.data.repository.ImportExportRepository
import com.routine.daily.service.RoutineNotificationService
import com.routine.daily.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        if (enabled) {
            RoutineNotificationService.start(appContext)
        } else {
            RoutineNotificationService.stop(appContext)
        }
    }

    fun importData(jsonString: String) {
        viewModelScope.launch {
            val result = importExportRepository.importData(jsonString)
            val message = if (result.isSuccess) {
                RoutineNotificationService.start(appContext)
                "Routine imported successfully."
            } else {
                "Import failed: ${result.exceptionOrNull()?.message}"
            }
            _uiState.update { it.copy(importMessage = message) }
        }
    }

    fun exportData() {
        viewModelScope.launch {
            val json = importExportRepository.exportData()
            _uiState.update { it.copy(exportedJson = json) }
        }
    }

    fun clearImportMessage() {
        _uiState.update { it.copy(importMessage = null) }
    }

    fun clearExportedJson() {
        _uiState.update { it.copy(exportedJson = null) }
    }
}
