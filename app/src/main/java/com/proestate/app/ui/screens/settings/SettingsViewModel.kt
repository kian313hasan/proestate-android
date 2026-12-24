package com.proestate.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.core.localization.AppLanguage
import com.proestate.app.core.localization.LocaleManager
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.domain.repository.OperationsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val currentLanguage: AppLanguage = AppLanguage.DEFAULT,
    val organizationName: String = "",
    val currency: String = "USD",
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val auditLogs: List<AuditLogItem> = emptyList(),
    val isAuditLogsLoading: Boolean = false,
    val auditLogsError: UiText? = null
)

class SettingsViewModel(
    private val operationsRepository: OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadCurrentSettings()
    }

    private fun loadCurrentSettings() {
        viewModelScope.launch {
            val lang = LocaleManager.getCurrentLanguage()
            _uiState.update { it.copy(currentLanguage = lang) }
        }
    }

    fun refreshLanguage() {
        val lang = LocaleManager.getCurrentLanguage()
        _uiState.update { it.copy(currentLanguage = lang) }
    }

    fun changeLanguage(language: AppLanguage) {
        LocaleManager.setLocale(language)
        _uiState.update { it.copy(currentLanguage = language) }
    }

    private var auditLogsJob: Job? = null

    fun loadAuditLogs(orgId: String) {
        val repo = operationsRepository ?: return
        auditLogsJob?.cancel()
        auditLogsJob = viewModelScope.launch {
            _uiState.update { it.copy(isAuditLogsLoading = true, auditLogsError = null) }
            when (val res = repo.getAuditLogs(orgId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuditLogsLoading = false,
                            auditLogs = res.data
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuditLogsLoading = false,
                            auditLogsError = backendErrorToUiText(res.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    fun clearState() {
        auditLogsJob?.cancel()
        auditLogsJob = null
        _uiState.value = SettingsUiState(currentLanguage = LocaleManager.getCurrentLanguage())
    }
}