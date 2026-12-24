package com.proestate.app.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.core.util.onFailure
import com.proestate.app.core.util.onSuccess
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.repository.OperationsRepository
import com.proestate.app.domain.repository.PropertyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaintenanceUiState(
    val isLoading: Boolean = false,
    val requests: List<MaintenanceRequest> = emptyList(),
    val filteredRequests: List<MaintenanceRequest> = emptyList(),
    val units: List<UnitItem> = emptyList(),
    val selectedStatus: MaintenanceStatus? = null,
    val selectedPriority: MaintenancePriority? = null,
    val errorMessage: UiText? = null,
    val isCreating: Boolean = false,
    val isUpdating: Boolean = false
)

class MaintenanceViewModel(
    private val operationsRepository: OperationsRepository,
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MaintenanceUiState())
    val uiState: StateFlow<MaintenanceUiState> = _uiState.asStateFlow()

    private var currentOrgId: String = ""
    private var loadRequestsJob: Job? = null
    private var loadUnitsJob: Job? = null

    fun loadRequests(organizationId: String) {
        currentOrgId = organizationId
        loadRequestsJob?.cancel()
        loadRequestsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            operationsRepository.getMaintenanceRequests(organizationId)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            requests = list,
                            filteredRequests = applyFilter(list, it.selectedStatus, it.selectedPriority)
                        )
                    }
                }
                .onFailure { error ->
                    val err = if (error.message.isNullOrBlank()) UiText.Res(R.string.err_maint_load)
                    else backendErrorToUiText(error.message)
                    _uiState.update { it.copy(isLoading = false, errorMessage = err) }
                }
        }
    }

    /** وحدات كل عقارات المؤسسة (للاختيار من قائمة بدل إدخال المعرّف يدوياً). */
    fun loadUnits(organizationId: String) {
        currentOrgId = organizationId
        loadUnitsJob?.cancel()
        loadUnitsJob = viewModelScope.launch {
            val propsRes = propertyRepository.getProperties(organizationId)
            if (propsRes is AppResult.Success) {
                val allUnits = coroutineScope {
                    propsRes.data
                        .map { p -> async { propertyRepository.getUnitsByProperty(organizationId, p.id) } }
                        .awaitAll()
                }
                    .flatMap { (it as? AppResult.Success)?.data ?: emptyList() }
                    .sortedWith(compareBy({ it.propertyName }, { it.unitNumber }))
                _uiState.update { it.copy(units = allUnits) }
            }
        }
    }

    fun createRequest(
        unitId: String,
        tenantId: String?,
        title: String,
        description: String,
        priority: MaintenancePriority,
        onSuccess: () -> Unit
    ) {
        if (currentOrgId.isEmpty()) return
        if (unitId.isBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.maint_unit_required)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true, errorMessage = null) }
            operationsRepository.createMaintenanceRequest(
                orgId = currentOrgId,
                unitId = unitId,
                tenantId = tenantId,
                title = title,
                description = description,
                priority = priority
            )
                .onSuccess {
                    _uiState.update { it.copy(isCreating = false) }
                    loadRequests(currentOrgId)
                    onSuccess()
                }
                .onFailure { error ->
                    val err = if (error.message.isNullOrBlank()) UiText.Res(R.string.err_maint_create)
                    else backendErrorToUiText(error.message)
                    _uiState.update { it.copy(isCreating = false, errorMessage = err) }
                }
        }
    }

    fun updateMaintenanceStatus(
        requestId: String,
        newStatus: MaintenanceStatus,
        onSuccess: () -> Unit = {}
    ) {
        if (currentOrgId.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            operationsRepository.updateMaintenanceStatus(
                requestId = requestId,
                orgId = currentOrgId,
                newStatus = newStatus
            )
                .onSuccess {
                    _uiState.update { it.copy(isUpdating = false) }
                    loadRequests(currentOrgId)
                    onSuccess()
                }
                .onFailure { error ->
                    val err = if (error.message.isNullOrBlank()) UiText.Res(R.string.err_maint_update)
                    else backendErrorToUiText(error.message)
                    _uiState.update { it.copy(isUpdating = false, errorMessage = err) }
                }
        }
    }

    fun filterByStatus(status: MaintenanceStatus?) {
        _uiState.update { state ->
            state.copy(
                selectedStatus = status,
                filteredRequests = applyFilter(state.requests, status, state.selectedPriority)
            )
        }
    }

    fun filterByPriority(priority: MaintenancePriority?) {
        _uiState.update { state ->
            state.copy(
                selectedPriority = priority,
                filteredRequests = applyFilter(state.requests, state.selectedStatus, priority)
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearState() {
        loadRequestsJob?.cancel()
        loadRequestsJob = null
        loadUnitsJob?.cancel()
        loadUnitsJob = null
        currentOrgId = ""
        _uiState.value = MaintenanceUiState()
    }

    private fun applyFilter(
        list: List<MaintenanceRequest>,
        status: MaintenanceStatus?,
        priority: MaintenancePriority?
    ): List<MaintenanceRequest> {
        return list.filter { req ->
            (status == null || req.status == status) &&
                (priority == null || req.priority == priority)
        }
    }
}