package com.proestate.app.ui.screens.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.domain.model.DashboardSummary
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.formatBidiPercent
import java.math.BigDecimal

@Composable
fun FinancialReportScreen(
    summary: DashboardSummary?,
    currencyCode: String = "USD",
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            ProEstateTopBar(
                title = stringResource(id = R.string.report_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        if (summary == null) {
            EmptyView(
                title = stringResource(id = R.string.report_no_data),
                emoji = "📊",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    Text(
                        text = stringResource(id = R.string.report_section_revenue),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    ReportCard {
                        ReportRow(
                            label = stringResource(id = R.string.collected_revenue),
                            value = formatBidiCurrency(summary.totalCollectedRevenue, currencyCode),
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.overdue_amount),
                            value = formatBidiCurrency(summary.totalOverdueAmount, currencyCode),
                            valueColor = MaterialTheme.colorScheme.error
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.total_expenses),
                            value = formatBidiCurrency(summary.totalExpenses, currencyCode),
                            valueColor = MaterialTheme.colorScheme.error
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.net_operating_income),
                            value = formatBidiCurrency(summary.netOperatingIncome, currencyCode),
                            valueColor = if (summary.netOperatingIncome >= BigDecimal.ZERO)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.error,
                            isHighlighted = true
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(id = R.string.report_section_properties),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    ReportCard {
                        ReportRow(
                            label = stringResource(id = R.string.total_properties),
                            value = CurrencyFormatter.formatInt(summary.totalProperties)
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.total_units),
                            value = CurrencyFormatter.formatInt(summary.totalUnits)
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.occupied_units),
                            value = CurrencyFormatter.formatInt(summary.occupiedUnits),
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.vacant_units),
                            value = CurrencyFormatter.formatInt(summary.vacantUnits),
                            valueColor = MaterialTheme.colorScheme.secondary
                        )
                        ReportDivider()
                        ReportRow(
                            label = stringResource(id = R.string.occupancy_rate),
                            value = formatBidiPercent(summary.occupancyRatePercentage),
                            isHighlighted = true
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ReportDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun ReportCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isHighlighted: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isHighlighted)
                MaterialTheme.typography.bodyLarge
            else
                MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (isHighlighted)
                MaterialTheme.typography.titleMedium
            else
                MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
            color = valueColor
        )
    }
}