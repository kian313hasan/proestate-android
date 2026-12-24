package com.proestate.app.data.remote.dto

import com.proestate.app.domain.model.DashboardSummary
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class DashboardSummaryDto(
    @SerialName("totalProperties") val totalProperties: Int = 0,
    @SerialName("totalUnits") val totalUnits: Int = 0,
    @SerialName("occupiedUnits") val occupiedUnits: Int = 0,
    @SerialName("vacantUnits") val vacantUnits: Int = 0,
    @SerialName("maintenanceUnits") val maintenanceUnits: Int = 0,
    @SerialName("occupancyRatePercentage") val occupancyRatePercentage: Double = 0.0,
    @SerialName("totalCollectedRevenue") val totalCollectedRevenue: Double = 0.0,
    @SerialName("totalOverdueAmount") val totalOverdueAmount: Double = 0.0,
    @SerialName("totalExpenses") val totalExpenses: Double = 0.0,
    @SerialName("netOperatingIncome") val netOperatingIncome: Double = 0.0,
    @SerialName("openMaintenanceRequestsCount") val openMaintenanceRequestsCount: Int = 0,
    @SerialName("currencyCode") val currencyCode: String = "USD"
) {
    fun toDomain(): DashboardSummary {
        return DashboardSummary(
            totalProperties = totalProperties,
            totalUnits = totalUnits,
            occupiedUnits = occupiedUnits,
            vacantUnits = vacantUnits,
            maintenanceUnits = maintenanceUnits,
            occupancyRatePercentage = occupancyRatePercentage,
            totalCollectedRevenue = BigDecimal.valueOf(totalCollectedRevenue),
            totalOverdueAmount = BigDecimal.valueOf(totalOverdueAmount),
            totalExpenses = BigDecimal.valueOf(totalExpenses),
            netOperatingIncome = BigDecimal.valueOf(netOperatingIncome),
            openMaintenanceRequestsCount = openMaintenanceRequestsCount,
            currencyCode = currencyCode
        )
    }
}