package com.proestate.app.domain.repository

import com.proestate.app.core.util.AppResult
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem
import java.math.BigDecimal
import java.time.LocalDate

interface FinanceRepository {
    suspend fun getPayments(organizationId: String): AppResult<List<PaymentTransaction>>
    suspend fun getExpenses(organizationId: String): AppResult<List<Expense>>
    suspend fun getPendingInstallments(organizationId: String): AppResult<List<RentInstallment>>
    suspend fun getAllInstallments(
        organizationId: String,
        statusFilter: InstallmentStatus?,
        propertyIdFilter: String?,
        leaseIdFilter: String?
    ): AppResult<List<RentInstallment>>
    suspend fun getUnits(organizationId: String): AppResult<List<UnitItem>>
    suspend fun recordRentPayment(
        organizationId: String,
        leaseId: String,
        installmentId: String,
        receiptNumber: String,
        amount: BigDecimal,
        paymentDate: LocalDate,
        paymentMethod: PaymentMethod,
        notes: String
    ): AppResult<Unit>
    suspend fun recordExpense(
        organizationId: String,
        propertyId: String?,
        unitId: String?,
        category: ExpenseCategory,
        amount: BigDecimal,
        expenseDate: LocalDate,
        description: String
    ): AppResult<Unit>
    suspend fun voidPayment(
        organizationId: String,
        paymentId: String,
        voidReason: String
    ): AppResult<Unit>
}