package com.proestate.app.domain.model

import java.math.BigDecimal

data class DashboardSummary(
    val totalProperties: Int = 0,
    val totalUnits: Int = 0,
    val occupiedUnits: Int = 0,
    val vacantUnits: Int = 0,
    val maintenanceUnits: Int = 0,
    val occupancyRatePercentage: Double = 0.0,
    val totalCollectedRevenue: BigDecimal = BigDecimal.ZERO,
    val totalOverdueAmount: BigDecimal = BigDecimal.ZERO,
    val totalExpenses: BigDecimal = BigDecimal.ZERO,
    val netOperatingIncome: BigDecimal = BigDecimal.ZERO,
    val openMaintenanceRequestsCount: Int = 0,
    val currencyCode: String = "USD"
)