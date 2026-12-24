package com.proestate.app.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proestate.app.R
import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.UiText
import com.proestate.app.core.util.backendErrorToUiText
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.repository.FinanceRepository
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

data class FinanceUiState(
    val isLoading: Boolean = false,
    val isRecording: Boolean = false,
    val payments: List<PaymentTransaction> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val pendingInstallments: List<RentInstallment> = emptyList(),
    val properties: List<Property> = emptyList(),
    val leases: List<Lease> = emptyList(),
    val units: List<UnitItem> = emptyList(),
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null,
    // Installments screen state
    val allInstallments: List<RentInstallment> = emptyList(),
    val isInstallmentsLoading: Boolean = false,
    val installmentsStatusFilter: InstallmentStatus? = null,
    val installmentsPropertyFilter: String? = null,
    val installmentsLeaseFilter: String? = null
)

class FinanceViewModel(
    private val financeRepository: FinanceRepository,
    private val propertyRepository: PropertyRepository,
    private val leaseRepository: LeaseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var installmentsJob: Job? = null

    fun loadData(orgId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            coroutineScope {
                val paymentsDeferred = async { financeRepository.getPayments(orgId) }
                val expensesDeferred = async { financeRepository.getExpenses(orgId) }
                val installmentsDeferred = async { financeRepository.getPendingInstallments(orgId) }
                val propsDeferred = async { propertyRepository.getProperties(orgId) }
                val leasesDeferred = async { leaseRepository.getLeases(orgId) }
                val unitsDeferred = async { financeRepository.getUnits(orgId) }

                val pRes = paymentsDeferred.await()
                val eRes = expensesDeferred.await()
                val iRes = installmentsDeferred.await()
                val prRes = propsDeferred.await()
                val lRes = leasesDeferred.await()
                val uRes = unitsDeferred.await()

                if (pRes is AppResult.Success && eRes is AppResult.Success && iRes is AppResult.Success &&
                    prRes is AppResult.Success && lRes is AppResult.Success
                ) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            payments = pRes.data,
                            expenses = eRes.data,
                            pendingInstallments = iRes.data,
                            properties = prRes.data,
                            leases = lRes.data,
                            units = (uRes as? AppResult.Success)?.data ?: emptyList()
                        )
                    }
                } else {
                    val raw = (pRes as? AppResult.Error)?.message
                        ?: (eRes as? AppResult.Error)?.message
                        ?: (iRes as? AppResult.Error)?.message
                        ?: (prRes as? AppResult.Error)?.message
                        ?: (lRes as? AppResult.Error)?.message
                    val err = if (raw.isNullOrBlank()) UiText.Res(R.string.err_finance_load)
                    else backendErrorToUiText(raw)
                    _uiState.update { it.copy(isLoading = false, errorMessage = err) }
                }
            }
        }
    }

    fun recordPayment(
        orgId: String,
        installment: RentInstallment,
        receiptNumber: String,
        amount: BigDecimal,
        paymentDate: LocalDate,
        paymentMethod: PaymentMethod,
        notes: String,
        onSuccess: () -> Unit,
        onDashboardRefresh: (() -> Unit)? = null
    ) {
        if (amount.signum() <= 0) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_invalid_amount)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRecording = true, errorMessage = null, successMessage = null) }
            when (val res = financeRepository.recordRentPayment(
                organizationId = orgId,
                leaseId = installment.leaseId,
                installmentId = installment.id,
                receiptNumber = receiptNumber.trim(),
                amount = amount,
                paymentDate = paymentDate,
                paymentMethod = paymentMethod,
                notes = notes.trim()
            )) {
                is AppResult.Success -> {
                    loadData(orgId)
                    onDashboardRefresh?.invoke()
                    _uiState.update {
                        it.copy(
                            isRecording = false,
                            successMessage = UiText.Res(R.string.msg_payment_recorded)
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isRecording = false, errorMessage = backendErrorToUiText(res.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun recordExpense(
        orgId: String,
        propertyId: String?,
        unitId: String?,
        category: ExpenseCategory,
        amount: BigDecimal,
        expenseDate: LocalDate,
        description: String,
        onSuccess: () -> Unit,
        onDashboardRefresh: (() -> Unit)? = null
    ) {
        if (amount.signum() <= 0) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.err_invalid_amount)) }
            return
        }
        if (propertyId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.no_properties_for_expense)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRecording = true, errorMessage = null, successMessage = null) }
            when (val res = financeRepository.recordExpense(
                organizationId = orgId,
                propertyId = propertyId,
                unitId = unitId,
                category = category,
                amount = amount,
                expenseDate = expenseDate,
                description = description.trim()
            )) {
                is AppResult.Success -> {
                    loadData(orgId)
                    onDashboardRefresh?.invoke()
                    _uiState.update {
                        it.copy(
                            isRecording = false,
                            successMessage = UiText.Res(R.string.msg_expense_recorded)
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isRecording = false, errorMessage = backendErrorToUiText(res.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun voidPayment(
        orgId: String,
        paymentId: String,
        voidReason: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRecording = true, errorMessage = null, successMessage = null) }
            when (val res = financeRepository.voidPayment(
                organizationId = orgId,
                paymentId = paymentId,
                voidReason = voidReason.trim()
            )) {
                is AppResult.Success -> {
                    loadData(orgId)
                    if (_uiState.value.allInstallments.isNotEmpty()) {
                        val st = _uiState.value
                        loadAllInstallments(
                            orgId = orgId,
                            statusFilter = st.installmentsStatusFilter,
                            propertyIdFilter = st.installmentsPropertyFilter,
                            leaseIdFilter = st.installmentsLeaseFilter
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isRecording = false,
                            successMessage = UiText.Res(R.string.msg_payment_voided)
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isRecording = false, errorMessage = backendErrorToUiText(res.message))
                    }
                }
                is AppResult.Loading -> Unit
            }
        }
    }

    fun loadAllInstallments(
        orgId: String,
        statusFilter: InstallmentStatus? = null,
        propertyIdFilter: String? = null,
        leaseIdFilter: String? = null
    ) {
        installmentsJob?.cancel()
        installmentsJob = viewModelScope.launch {
            _uiState.update { it.copy(isInstallmentsLoading = true, errorMessage = null) }
            when (val res = financeRepository.getAllInstallments(
                organizationId = orgId,
                statusFilter = statusFilter,
                propertyIdFilter = propertyIdFilter,
                leaseIdFilter = leaseIdFilter
            )) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isInstallmentsLoading = false,
                            allInstallments = res.data,
                            installmentsStatusFilter = statusFilter,
                            installmentsPropertyFilter = propertyIdFilter,
                            installmentsLeaseFilter = leaseIdFilter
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

    fun clearInstallmentsFilters() {
        _uiState.update {
            it.copy(
                installmentsStatusFilter = null,
                installmentsPropertyFilter = null,
                installmentsLeaseFilter = null
            )
        }
    }

    fun clearState() {
        loadJob?.cancel()
        loadJob = null
        installmentsJob?.cancel()
        installmentsJob = null
        _uiState.value = FinanceUiState()
    }
}