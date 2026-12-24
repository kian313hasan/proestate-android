package com.proestate.app.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.core.util.onFailure
import com.proestate.app.core.util.onSuccess
import com.proestate.app.domain.model.AppNotification
import com.proestate.app.domain.repository.OperationsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val notifications: List<AppNotification> = emptyList(),
    val errorMessage: UiText? = null
)

class NotificationsViewModel(
    private val operationsRepository: OperationsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadNotifications(orgId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            operationsRepository.getNotifications(orgId)
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoading = false, notifications = list) }
                }
                .onFailure { e ->
                    val err = if (e.message.isNullOrBlank()) UiText.Res(R.string.err_notifications_load)
                    else backendErrorToUiText(e.message)
                    _uiState.update { it.copy(isLoading = false, errorMessage = err) }
                }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            operationsRepository.markNotificationAsRead(notificationId)
                .onSuccess {
                    _uiState.update { st ->
                        st.copy(
                            notifications = st.notifications.map { n ->
                                if (n.id == notificationId) n.copy(isRead = true) else n
                            }
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearState() {
        loadJob?.cancel()
        loadJob = null
        _uiState.value = NotificationsUiState()
    }
}