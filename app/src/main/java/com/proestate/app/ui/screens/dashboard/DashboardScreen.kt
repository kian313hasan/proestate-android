package com.proestate.app.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateOutlinedButton
import com.proestate.app.ui.components.ProEstatePrimaryButton
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.formatBidiPercent

@Composable
fun DashboardScreen(
    orgId: String,
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    onAddPropertyClick: () -> Unit,
    onNewLeaseClick: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onOpenFinancialReport: () -> Unit = {},
    userRole: UserRole? = null,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(orgId) {
        onRefresh()
    }

    if (uiState.isLoading && uiState.summary.totalUnits == 0) {
        LoadingView(
            message = stringResource(id = R.string.syncing_dashboard),
            modifier = modifier
        )
        return
    }

    val summary = uiState.summary
    // العملة من ملخص المؤسسة (default_currency) وتُعرض كما هي
    val currency = summary.currencyCode

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        uiState.errorMessage?.let { err ->
            InlineMessageCard(text = err.asString(), isError = true)
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 1. بطاقة نسبة الإشغال والوحدات
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.occupancy_rate),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = formatBidiPercent(summary.occupancyRatePercentage),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { (summary.occupancyRatePercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface
                )

                Spacer(modifier = Modifier.height(16.dp))

                val useTwoRowStats = LocalDensity.current.fontScale >= 1.3f
                val totalPropertiesValue = CurrencyFormatter.formatInt(summary.totalProperties)
                val totalUnitsValue = CurrencyFormatter.formatInt(summary.totalUnits)
                val occupiedUnitsValue = CurrencyFormatter.formatInt(summary.occupiedUnits)
                val vacantUnitsValue = CurrencyFormatter.formatInt(summary.vacantUnits)

                if (useTwoRowStats) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatMiniItem(
                                label = stringResource(id = R.string.total_properties),
                                value = totalPropertiesValue,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniItem(
                                label = stringResource(id = R.string.total_units),
                                value = totalUnitsValue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatMiniItem(
                                label = stringResource(id = R.string.occupied_units),
                                value = occupiedUnitsValue,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniItem(
                                label = stringResource(id = R.string.vacant_units),
                                value = vacantUnitsValue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatMiniItem(
                            label = stringResource(id = R.string.total_properties),
                            value = totalPropertiesValue,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniItem(
                            label = stringResource(id = R.string.total_units),
                            value = totalUnitsValue,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniItem(
                            label = stringResource(id = R.string.occupied_units),
                            value = occupiedUnitsValue,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniItem(
                            label = stringResource(id = R.string.vacant_units),
                            value = vacantUnitsValue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. المؤشرات المالية
        Text(
            text = stringResource(id = R.string.financial_overview),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FinancialCard(
                title = stringResource(id = R.string.collected_revenue),
                amount = formatBidiCurrency(summary.totalCollectedRevenue, currency),
                isPositive = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            FinancialCard(
                title = stringResource(id = R.string.overdue_amount),
                amount = formatBidiCurrency(summary.totalOverdueAmount, currency),
                isPositive = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FinancialCard(
                title = stringResource(id = R.string.total_expenses),
                amount = formatBidiCurrency(summary.totalExpenses, currency),
                isPositive = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            FinancialCard(
                title = stringResource(id = R.string.net_operating_income),
                amount = formatBidiCurrency(summary.netOperatingIncome, currency),
                isPositive = summary.netOperatingIncome.signum() >= 0,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. الإجراءات السريعة حسب صلاحيات الدور المطابقة لسياسات RLS
        val canAddProperty = RolePermissions.canCreateProperty(userRole)
        val canNewLease = RolePermissions.canCreateLease(userRole)
        val canRecordPayment = RolePermissions.canRecordPayment(userRole)
        val canViewReport = RolePermissions.canViewFinancialReports(userRole)
        if (canAddProperty || canNewLease || canRecordPayment || canViewReport) {
            Text(
                text = stringResource(id = R.string.quick_actions),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (canAddProperty) {
                Spacer(modifier = Modifier.height(12.dp))
                ProEstatePrimaryButton(
                    text = stringResource(id = R.string.action_add_property),
                    onClick = onAddPropertyClick
                )
            }

            if (canNewLease) {
                Spacer(modifier = Modifier.height(8.dp))
                ProEstateOutlinedButton(
                    text = stringResource(id = R.string.action_new_lease),
                    onClick = onNewLeaseClick
                )
            }

            if (canRecordPayment) {
                Spacer(modifier = Modifier.height(8.dp))
                ProEstateOutlinedButton(
                    text = stringResource(id = R.string.action_record_payment),
                    onClick = onRecordPaymentClick
                )
            }

            if (canViewReport) {
                Spacer(modifier = Modifier.height(8.dp))
                ProEstateOutlinedButton(
                    text = stringResource(id = R.string.report_title),
                    onClick = onOpenFinancialReport
                )
            }
        }
    }
}

@Composable
private fun StatMiniItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinancialCard(
    title: String,
    amount: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isPositive) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val titleColor = if (isPositive) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val valueColor = if (isPositive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}