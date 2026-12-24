package com.proestate.app.domain.model

import java.math.BigDecimal
import java.time.LocalDate

enum class ExpenseCategory {
    MAINTENANCE,
    UTILITIES,
    TAXES,
    MANAGEMENT,
    OTHER
}

data class PaymentTransaction(
    val id: String,
    val organizationId: String,
    val leaseId: String,
    val installmentId: String,
    val receiptNumber: String,
    val amount: BigDecimal,
    val paymentDate: LocalDate,
    val paymentMethod: PaymentMethod,
    val notes: String = "",
    val status: String = "POSTED",
    val leaseNumber: String = "",
    val propertyName: String = "",
    val unitNumber: String = "",
    val tenantName: String = "",
    val installmentNumber: Int? = null,
    val installmentNumbers: List<Int> = emptyList(),
    val voidReason: String? = null
)

data class Expense(
    val id: String,
    val organizationId: String,
    val propertyId: String?,
    val propertyName: String = "",
    val unitId: String? = null,
    val unitNumber: String = "",
    val category: ExpenseCategory,
    val amount: BigDecimal,
    val expenseDate: LocalDate,
    val description: String = ""
)
