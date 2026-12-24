package com.proestate.app.ui.screens.leases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.core.util.uiRes
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.repository.LeaseRepository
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
import java.time.LocalDate

data class LeaseUiState(
    val isLoading: Boolean = false,
    val isCreatingLease: Boolean = false,
    val isTerminating: Boolean = false,
    val isSubmittingTenant: Boolean = false,
    val leases: List<Lease> = emptyList(),
    val tenants: List<Tenant> = emptyList(),
    val properties: List<Property> = emptyList(),
    val availableUnits: List<UnitItem> = emptyList(),
    val selectedLease: Lease? = null,
    val installments: List<RentInstallment> = emptyList(),
    val isInstallmentsLoading: Boolean = false,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null,
    /** نجاح جزئي: العملية تمت لكن جزءاً منها لم يتم (مثلاً أقساط لم تُلغَ بسبب الصلاحيات). */
    val warningMessage: UiText? = null
)

class LeaseViewModel(
    private val leaseRepository: LeaseRepository,
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeaseUiState())
    val uiState: StateFlow<LeaseUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var unitsJob: Job? = null
    private var installmentsJob: Job? = null

    fun loadData(orgId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val (leasesRes, tenantsRes, propsRes) = coroutineScope {
                val leasesDeferred = async { leaseRepository.getLeases(orgId) }
                val tenantsDeferred = async { leaseRepository.getTenants(orgId) }
                val propsDeferred = async { propertyRepository.getProperties(orgId) }
                Triple(leasesDeferred.await(), tenantsDeferred.await(), propsDeferred.await())
            }

            if (leasesRes is AppResult.Success &&
                tenantsRes is AppResult.Success &&
                propsRes is AppResult.Success
            ) {
                _uiState.update { st ->
                    st.copy(
                        isLoading = false,
                        leases = leasesRes.data,
                        tenants = tenantsRes.data,
                        properties = propsRes.data,
                        selectedLease = st.selectedLease?.let { sel ->
                            leasesRes.data.firstOrNull { it.id == sel.id } ?: sel
                        }
                    )
                }
            } else {
                val raw = (leasesRes as? AppResult.Error)?.message
                    ?: (tenantsRes as? AppResult.Error)?.message
                    ?: (propsRes as? AppResult.Error)?.message
                val err = if (raw.isNullOrBlank()) UiText.Res(R.string.err_leases_load)
                else backendErrorToUiText(raw)
                _uiState.update { it.copy(isLoading = false, errorMessage = err) }
            }
        }
    }

    fun loadLeaseData(orgId: String) = loadData(orgId)

    /**
     * الوحدات المتاحة لعقد جديد: الحالة التشغيلية AVAILABLE فقط (الواجهة).
     * المنع الحقيقي للوحدات تحت الصيانة وتعارض التواريخ في قاعدة البيانات
     * (Trigger الـ Migration 007 وقيد GIST).
     */
    fun loadUnitsForProperty(orgId: String, propertyId: String) {
        unitsJob?.cancel()
        unitsJob = viewModelScope.launch {
            when (val res = propertyRepository.getUnitsByProperty(orgId, propertyId)) {
                is AppResult.Success -> {
                    _uiState.update { st ->
                        st.copy(
                            availableUnits = res.data.filter {
                                it.operationalStatus == UnitOperationalStatus.AVAILABLE
                            }
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(errorMessage = backendErrorToUiText(res.message)) }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun selectLease(orgId: String, lease: Lease?) {
        installmentsJob?.cancel()
        installmentsJob = null
        _uiState.update {
            it.copy(
                selectedLease = lease,
                installments = emptyList(),
                errorMessage = null,
                successMessage = null,
                warningMessage = null
            )
        }
        if (lease != null) {
            loadInstallments(orgId, lease.id)
        }
    }

    fun loadInstallments(orgId: String, leaseId: String) {
        installmentsJob?.cancel()
        installmentsJob = viewModelScope.launch {
            _uiState.update { it.copy(isInstallmentsLoading = true) }
            when (val res = leaseRepository.getInstallmentsByLease(orgId, leaseId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isInstallmentsLoading = false,
                            installments = res.data
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isInstallmentsLoading = false,
                            errorMessage = backendErrorToUiText(res.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun createLeaseWithTenant(
        orgId: String,
        unitId: String,
        existingTenantId: String?,
        newTenantName: String,
        newTenantPhone: String,
        leaseNumber: String,
        startDate: LocalDate,
        endDate: LocalDate,
        totalAmount: BigDecimal,
        securityDeposit: BigDecimal,
        currency: String,
        frequency: PaymentFrequency,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCreatingLease = true,
                    errorMessage = null,
                    successMessage = null,
                    warningMessage = null
                )
            }

            val resolvedTenantId: String? = if (!existingTenantId.isNullOrBlank()) {
                existingTenantId
            } else if (newTenantName.isNotBlank()) {
                when (val tenantRes = leaseRepository.createTenant(
                    orgId,
                    newTenantName.trim(),
                    newTenantPhone.trim(),
                    ""
                )) {
                    is AppResult.Success -> tenantRes.data.id
                    is AppResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isCreatingLease = false,
                                errorMessage = backendErrorToUiText(tenantRes.message)
                            )
                        }
                        return@launch
                    }
                    is AppResult.Loading -> null
                }
            } else {
                _uiState.update {
                    it.copy(
                        isCreatingLease = false,
                        errorMessage = UiText.Res(R.string.err_tenant_required)
                    )
                }
                return@launch
            }

            if (resolvedTenantId != null) {
                when (val leaseRes = leaseRepository.createAndActivateLease(
                    organizationId = orgId,
                    unitId = unitId,
                    tenantId = resolvedTenantId,
                    leaseNumber = leaseNumber.trim(),
                    startDate = startDate,
                    endDate = endDate,
                    totalAmount = totalAmount,
                    securityDeposit = securityDeposit,
                    currency = currency,
                    frequency = frequency
                )) {
                    is AppResult.Success -> {
                        loadData(orgId)
                        _uiState.update {
                            it.copy(
                                isCreatingLease = false,
                                successMessage = UiText.Res(R.string.msg_lease_created)
                            )
                        }
                        onSuccess()
                    }
                    is AppResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isCreatingLease = false,
                                errorMessage = backendErrorToUiText(leaseRes.message)
                            )
                        }
                    }
                    is AppResult.Loading -> Unit
                }
            }
        }
    }

    /**
     * يعرض النتيجة الحقيقية للإنهاء:
     * - لم يُحدَّث العقد (صلاحية): خطأ.
     * - أُنهي العقد وأُلغيت كل الأقساط المطلوبة: نجاح.
     * - أُنهي العقد وبقيت أقساط لم تُلغَ (RLS): تحذير صريح بعددها.
     */
    fun terminateLease(
        orgId: String,
        leaseId: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTerminating = true,
                    errorMessage = null,
                    successMessage = null,
                    warningMessage = null
                )
            }
            // ترتيب الوسائط في المستودع: (leaseId, organizationId)
            when (val res = leaseRepository.terminateLease(leaseId, orgId)) {
                is AppResult.Success -> {
                    val r = res.data
                    val success: UiText?
                    val warning: UiText?
                    when {
                        r.remainingInstallments > 0 -> {
                            success = null
                            warning = uiRes(R.string.msg_lease_terminated_partial_fmt, r.remainingInstallments)
                        }
                        r.cancelledInstallments > 0 -> {
                            success = uiRes(R.string.msg_lease_terminated_cancelled_fmt, r.cancelledInstallments)
                            warning = null
                        }
                        else -> {
                            success = UiText.Res(R.string.msg_lease_terminated)
                            warning = null
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isTerminating = false,
                            successMessage = success,
                            warningMessage = warning,
                            selectedLease = null,
                            installments = emptyList()
                        )
                    }
                    loadData(orgId)
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTerminating = false,
                            errorMessage = backendErrorToUiText(res.message)
                        )
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null, warningMessage = null) }
    }

    fun clearState() {
        loadJob?.cancel()
        loadJob = null
        unitsJob?.cancel()
        unitsJob = null
        installmentsJob?.cancel()
        installmentsJob = null
        _uiState.value = LeaseUiState()
    }

    fun updateTenant(
        orgId: String,
        tenantId: String,
        fullName: String,
        phone: String,
        nationalId: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingTenant = true, errorMessage = null, successMessage = null) }
            when (val res = leaseRepository.updateTenant(orgId, tenantId, fullName, phone, nationalId)) {
                is AppResult.Success -> {
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmittingTenant = false, successMessage = UiText.Res(R.string.msg_tenant_updated)) }
                    onResult(true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmittingTenant = false, errorMessage = backendErrorToUiText(res.message)) }
                    onResult(false)
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun createTenant(
        orgId: String,
        fullName: String,
        phone: String,
        nationalId: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingTenant = true, errorMessage = null, successMessage = null) }
            when (val res = leaseRepository.createTenant(orgId, fullName.trim(), phone.trim(), nationalId.trim())) {
                is AppResult.Success -> {
                    loadData(orgId)
                    _uiState.update { it.copy(isSubmittingTenant = false, successMessage = UiText.Res(R.string.msg_tenant_created)) }
                    onResult(true)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmittingTenant = false, errorMessage = backendErrorToUiText(res.message)) }
                    onResult(false)
                }
                is AppResult.Loading -> Unit
            }
        }
    }
}