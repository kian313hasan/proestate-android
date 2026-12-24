package com.proestate.app.ui.screens.properties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.repository.OperationsRepository
import com.proestate.app.domain.repository.PropertyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class PropertyUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val properties: List<Property> = emptyList(),
    val owners: List<Owner> = emptyList(),
    val selectedProperty: Property? = null,
    val units: List<UnitItem> = emptyList(),
    val isUnitsLoading: Boolean = false,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class PropertyViewModel(
    private val propertyRepository: PropertyRepository,
    private val operationsRepository: OperationsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PropertyUiState())
    val uiState: StateFlow<PropertyUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var unitsJob: Job? = null

    fun loadData(orgId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val (propsResult, ownersResult) = coroutineScope {
                val propsDeferred = async { propertyRepository.getProperties(orgId) }
                val ownersDeferred = async { propertyRepository.getOwners(orgId) }
                propsDeferred.await() to ownersDeferred.await()
            }

            if (propsResult is AppResult.Success && ownersResult is AppResult.Success) {
                _uiState.update { st ->
                    st.copy(
                        isLoading  = false,
                        properties = propsResult.data,
                        owners     = ownersResult.data,
                        // تحديث العقار المفتوح بعد التعديل
                        selectedProperty = st.selectedProperty?.let { sel ->
                            propsResult.data.firstOrNull { it.id == sel.id } ?: sel
                        }
                    )
                }
            } else {
                val raw = (propsResult as? AppResult.Error)?.message
                    ?: (ownersResult as? AppResult.Error)?.message
                val err = if (raw.isNullOrBlank()) UiText.Res(R.string.err_property_load)
                else backendErrorToUiText(raw)
                _uiState.update { it.copy(isLoading = false, errorMessage = err) }
            }
        }
    }

    fun selectProperty(orgId: String, property: Property?) {
        unitsJob?.cancel()
        unitsJob = null
        _uiState.update { it.copy(selectedProperty = property, units = emptyList()) }
        if (property != null) loadUnits(orgId, property.id)
    }

    fun loadUnits(orgId: String, propertyId: String) {
        unitsJob?.cancel()
        unitsJob = viewModelScope.launch {
            _uiState.update { it.copy(isUnitsLoading = true) }
            when (val result = propertyRepository.getUnitsByProperty(orgId, propertyId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isUnitsLoading = false, units = result.data) }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isUnitsLoading = false, errorMessage = backendErrorToUiText(result.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun createPropertyWithOwner(
        orgId: String,
        name: String,
        type: PropertyType,
        city: String,
        address: String,
        existingOwnerId: String?,
        newOwnerName: String,
        newOwnerPhone: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }

            val resolvedOwnerId: String? = if (!existingOwnerId.isNullOrBlank()) {
                existingOwnerId
            } else if (newOwnerName.isNotBlank()) {
                when (val ownerResult = propertyRepository.createOwner(
                    orgId, newOwnerName.trim(), newOwnerPhone.trim(), ""
                )) {
                    is AppResult.Success -> ownerResult.data.id
                    is AppResult.Error   -> {
                        _uiState.update {
                            it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(ownerResult.message))
                        }
                        return@launch
                    }
                    is AppResult.Loading -> null
                }
            } else {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = UiText.Res(R.string.err_owner_required))
                }
                return@launch
            }

            if (resolvedOwnerId != null) {
                when (val propResult = propertyRepository.createProperty(
                    orgId, resolvedOwnerId, name.trim(), type, address.trim(), city.trim()
                )) {
                    is AppResult.Success -> {
                        loadData(orgId)
                        _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_property_created)) }
                        onSuccess()
                    }
                    is AppResult.Error   -> {
                        _uiState.update {
                            it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(propResult.message))
                        }
                    }
                    is AppResult.Loading -> Unit
                }
            } else {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun updateProperty(
        orgId: String,
        propertyId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val result = propertyRepository.updateProperty(
                propertyId, name.trim(), type, address.trim(), city.trim()
            )) {
                is AppResult.Success -> {
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_property_updated)) }
                    onSuccess()
                }
                is AppResult.Error   -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(result.message)) }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun createUnit(
        orgId: String,
        propertyId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val result = propertyRepository.createUnit(
                organizationId = orgId,
                propertyId     = propertyId,
                unitNumber     = unitNumber.trim(),
                unitType       = unitType,
                floor          = floor,
                bedrooms       = bedrooms,
                bathrooms      = bathrooms,
                areaSqm        = areaSqm,
                rentAmount     = rentAmount
            )) {
                is AppResult.Success -> {
                    loadUnits(orgId, propertyId)
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_unit_created)) }
                    onSuccess()
                }
                is AppResult.Error   -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(result.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun updateUnit(
        orgId: String,
        propertyId: String,
        unitId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val result = propertyRepository.updateUnit(
                unitId     = unitId,
                unitNumber = unitNumber.trim(),
                unitType   = unitType,
                floor      = floor,
                bedrooms   = bedrooms,
                bathrooms  = bathrooms,
                areaSqm    = areaSqm,
                rentAmount = rentAmount
            )) {
                is AppResult.Success -> {
                    loadUnits(orgId, propertyId)
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_unit_updated)) }
                    onSuccess()
                }
                is AppResult.Error   -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(result.message)) }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    /**
     * منطق الصيانة: الحالة التشغيلية (units.operational_status) هي الأصل،
     * والـ View يعرضها بأولوية على الإشغال. لذلك لا يُسمح بتحويل وحدة لها عقد
     * نشط أو قادم إلى الصيانة (كانت ستخفي إشغالها وتُسقطها من إحصاءات لوحة التحكم).
     * الرجوع إلى AVAILABLE مسموح دائماً.
     */
    fun updateUnitOperationalStatus(
        orgId: String,
        propertyId: String,
        unitId: String,
        status: UnitOperationalStatus,
        onSuccess: () -> Unit = {}
    ) {
        if (status == UnitOperationalStatus.UNDER_MAINTENANCE) {
            val unit = _uiState.value.units.firstOrNull { it.id == unitId }
            if (unit != null &&
                (unit.computedOccupancyStatus == UnitOccupancyStatus.OCCUPIED ||
                        unit.computedOccupancyStatus == UnitOccupancyStatus.RESERVED_FUTURE)
            ) {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.maintenance_blocked_occupied)) }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            when (val res = propertyRepository.updateUnitOperationalStatus(orgId, unitId, status)) {
                is AppResult.Success -> {
                    loadUnits(orgId, propertyId)
                    onSuccess()
                }
                is AppResult.Error   -> {
                    _uiState.update { it.copy(errorMessage = backendErrorToUiText(res.message)) }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun clearState() {
        loadJob?.cancel()
        loadJob = null
        unitsJob?.cancel()
        unitsJob = null
        _uiState.value = PropertyUiState()
    }

    /**
     * إنشاء طلب صيانة اختياري عند تحويل الوحدة للصيانة
     */
    fun createMaintenanceRequestForUnit(
        orgId: String,
        unitId: String,
        title: String,
        description: String,
        priority: MaintenancePriority,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val unit = _uiState.value.units.firstOrNull { it.id == unitId }
            val tenantId = unit?.let { 
                // Maintenance requests created from the unit status toggle are not tied to a specific tenant.
                null
            }
            when (val res = operationsRepository.createMaintenanceRequest(
                orgId = orgId,
                unitId = unitId,
                tenantId = tenantId,
                title = title.trim(),
                description = description.trim(),
                priority = priority
            )) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_maint_request_created)) }
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(res.message)) }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    /**
     * حل طلبات الصيانة المفتوحة عند إعادة الوحدة للتشغيل
     */
    fun resolveMaintenanceRequestsForUnit(
        orgId: String,
        unitId: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            // Get open maintenance requests for this unit
            when (val res = operationsRepository.getMaintenanceRequests(orgId)) {
                is AppResult.Success -> {
                    val openRequests = res.data.filter { req ->
                        req.unitId == unitId &&
                        (req.status == com.proestate.app.domain.model.MaintenanceStatus.OPEN ||
                         req.status == com.proestate.app.domain.model.MaintenanceStatus.IN_PROGRESS)
                    }
                    if (openRequests.isNotEmpty()) {
                        // Resolve them one by one
                        openRequests.forEach { req ->
                            operationsRepository.updateMaintenanceStatus(
                                requestId = req.id,
                                orgId = orgId,
                                newStatus = com.proestate.app.domain.model.MaintenanceStatus.RESOLVED
                            )
                        }
                        loadUnits(orgId, _uiState.value.selectedProperty?.id ?: "")
                        _uiState.update { it.copy(successMessage = UiText.Res(R.string.msg_maint_requests_resolved)) }
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(errorMessage = backendErrorToUiText(res.message)) }
                    onSuccess()
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun updateOwner(
        orgId: String,
        ownerId: String,
        fullName: String,
        phone: String,
        nationalId: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = propertyRepository.updateOwner(orgId, ownerId, fullName, phone, nationalId)) {
                is AppResult.Success -> {
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_owner_updated)) }
                    onResult(true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(res.message)) }
                    onResult(false)
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun createOwner(
        orgId: String,
        fullName: String,
        phone: String,
        nationalId: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = propertyRepository.createOwner(orgId, fullName.trim(), phone.trim(), nationalId.trim())) {
                is AppResult.Success -> {
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmitting = false, successMessage = UiText.Res(R.string.msg_owner_created)) }
                    onResult(true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = backendErrorToUiText(res.message)) }
                    onResult(false)
                }
                is AppResult.Loading -> Unit
            }
        }
    }
}