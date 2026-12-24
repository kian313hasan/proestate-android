package com.proestate.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.repository.AuthRepository
import com.proestate.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isInitializing: Boolean = true,
    val isLoggedIn: Boolean = false,
    val isRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    val currentUserId: String? = null,
    val activeOrganizationId: String? = null,
    val activeOrganizationName: String? = null,
    val activeUserRole: UserRole? = null,
    val activeCurrency: String = "USD",
    val organizations: List<OrganizationMembership> = emptyList(),
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            authRepository.awaitSessionInitialization()
            val loggedIn = authRepository.isUserLoggedIn()
            val userId = authRepository.getCurrentUserId()
            val activeOrgId = preferencesRepository.activeOrganizationId.firstOrNull()
            val activeOrgName = preferencesRepository.activeOrganizationName.firstOrNull()
            val activeRole = preferencesRepository.activeUserRole.firstOrNull()
            val currency = preferencesRepository.activeCurrency.firstOrNull() ?: "USD"

            _uiState.update {
                it.copy(
                    isInitializing = false,
                    isLoggedIn = loggedIn,
                    currentUserId = userId,
                    activeOrganizationId = activeOrgId,
                    activeOrganizationName = activeOrgName,
                    activeUserRole = activeRole,
                    activeCurrency = currency
                )
            }

            if (loggedIn) {
                loadUserOrganizations()
            }
        }
    }

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                isRegisterMode = !it.isRegisterMode,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun signIn(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_enter_credentials)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.signIn(email.trim(), pass)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            currentUserId = authRepository.getCurrentUserId()
                        )
                    }
                    loadUserOrganizations()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = backendErrorToUiText(result.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun signUp(email: String, pass: String, fullName: String) {
        if (email.isBlank() || pass.isBlank() || fullName.isBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_fill_all_fields)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.signUp(email.trim(), pass, fullName.trim())) {
                is AppResult.Success -> {
                    if (authRepository.isUserLoggedIn()) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = true,
                                currentUserId = authRepository.getCurrentUserId(),
                                successMessage = UiText.Res(R.string.msg_account_created)
                            )
                        }
                        loadUserOrganizations()
                    } else {
                        // المشروع يتطلب تأكيد البريد: لا توجد جلسة بعد التسجيل
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRegisterMode = false,
                                successMessage = UiText.Res(R.string.msg_confirm_email)
                            )
                        }
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = backendErrorToUiText(result.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_enter_email)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.sendPasswordReset(email.trim())) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = UiText.Res(R.string.reset_link_sent)
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = backendErrorToUiText(result.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun loadUserOrganizations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = authRepository.getUserOrganizations()) {
                is AppResult.Success -> {
                    val orgs = result.data
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            organizations = orgs
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = backendErrorToUiText(result.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun selectOrganization(membership: OrganizationMembership) {
        viewModelScope.launch {
            preferencesRepository.saveActiveOrganization(
                orgId = membership.organizationId,
                orgName = membership.organizationName,
                role = membership.role,
                currency = membership.defaultCurrency
            )
            _uiState.update {
                it.copy(
                    activeOrganizationId = membership.organizationId,
                    activeOrganizationName = membership.organizationName,
                    activeUserRole = membership.role,
                    activeCurrency = membership.defaultCurrency
                )
            }
        }
    }

    fun createOrganization(name: String, currency: String) {
        if (name.isBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_org_name)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = authRepository.createOrganization(name.trim(), currency)) {
                is AppResult.Success -> {
                    loadUserOrganizations()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activeOrganizationId = result.data.id,
                            activeOrganizationName = result.data.name,
                            activeUserRole = UserRole.ORG_ADMIN,
                            activeCurrency = result.data.defaultCurrency,
                            successMessage = UiText.Res(R.string.msg_org_created)
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = backendErrorToUiText(result.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun clearActiveOrganization() {
        viewModelScope.launch {
            preferencesRepository.clearActiveSession()
            _uiState.update {
                it.copy(
                    activeOrganizationId = null,
                    activeOrganizationName = null,
                    activeUserRole = null
                )
            }
            loadUserOrganizations()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.value = AuthUiState(isInitializing = false, isLoggedIn = false)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}