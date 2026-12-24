package com.proestate.app.ui.screens.finance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.validation.FinancialValidator
import com.proestate.app.domain.validation.NumericParseResult
import com.proestate.app.ui.components.DatePickerDialog
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ErrorView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.InstallmentCard
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.bidiMixedText
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.formatEditableDecimal
import com.proestate.app.ui.components.installmentStatusLabel
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.components.paymentMethodLabel
import com.proestate.app.ui.theme.LocalProEstateSemanticColors
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsGlobalScreen(
    orgId: String,
    currencyCode: String,
    viewModel: FinanceViewModel,
    userRole: UserRole? = null,
    onPaymentRecorded: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val canRecordPayment = RolePermissions.canRecordPayment(userRole)

    var showStatusFilter by remember { mutableStateOf(false) }
    var showPropertyFilter by remember { mutableStateOf(false) }
    var showLeaseFilter by remember { mutableStateOf(false) }
    var installmentToPay by remember { mutableStateOf<RentInstallment?>(null) }

    val selectedStatus = uiState.installmentsStatusFilter
    val selectedPropertyId = uiState.installmentsPropertyFilter
    val selectedLeaseId = uiState.installmentsLeaseFilter

    val properties = uiState.properties
    val leases = uiState.leases

    val selectedProperty = properties.find { it.id == selectedPropertyId }
    val selectedLease = leases.find { it.id == selectedLeaseId }

    val unitPropertyById = remember(uiState.units) {
        uiState.units.associate { it.id to it.propertyId }
    }
    val propertyLeases = remember(selectedPropertyId, leases, unitPropertyById) {
        if (selectedPropertyId == null) {
            leases
        } else {
            leases.filter { lease -> unitPropertyById[lease.unitId] == selectedPropertyId }
        }
    }

    LaunchedEffect(orgId) {
        if (uiState.properties.isEmpty() && uiState.leases.isEmpty()) {
            viewModel.loadData(orgId)
        }
        viewModel.loadAllInstallments(
            orgId = orgId,
            statusFilter = selectedStatus,
            propertyIdFilter = selectedPropertyId,
            leaseIdFilter = selectedLeaseId
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            ProEstateTopBar(
                title = stringResource(id = R.string.global_installments_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Filters row below the top bar so title is never crowded
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Filter
                Box {
                    OutlinedButton(onClick = { showStatusFilter = !showStatusFilter }) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedStatus?.let { installmentStatusLabel(it) }
                                    ?: stringResource(id = R.string.filter_all),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp)
                            )
                            if (selectedStatus != null) {
                                Icon(
                                    imageVector = Icons.Filled.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = showStatusFilter,
                        onDismissRequest = { showStatusFilter = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.filter_all)) },
                            onClick = {
                                viewModel.loadAllInstallments(
                                    orgId = orgId,
                                    statusFilter = null,
                                    propertyIdFilter = selectedPropertyId,
                                    leaseIdFilter = selectedLeaseId
                                )
                                showStatusFilter = false
                            }
                        )
                        InstallmentStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = { Text(text = installmentStatusLabel(status)) },
                                onClick = {
                                    viewModel.loadAllInstallments(
                                        orgId = orgId,
                                        statusFilter = status,
                                        propertyIdFilter = selectedPropertyId,
                                        leaseIdFilter = selectedLeaseId
                                    )
                                    showStatusFilter = false
                                }
                            )
                        }
                    }
                }

                // Property Filter
                if (properties.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { showPropertyFilter = !showPropertyFilter }) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedProperty?.name
                                        ?: stringResource(id = R.string.select_property),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 180.dp)
                                )
                                if (selectedPropertyId != null) {
                                    Icon(
                                        imageVector = Icons.Filled.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showPropertyFilter,
                            onDismissRequest = { showPropertyFilter = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(text = stringResource(id = R.string.filter_all)) },
                                onClick = {
                                    viewModel.loadAllInstallments(
                                        orgId = orgId,
                                        statusFilter = selectedStatus,
                                        propertyIdFilter = null,
                                        leaseIdFilter = null
                                    )
                                    showPropertyFilter = false
                                }
                            )
                            properties.forEach { prop ->
                                DropdownMenuItem(
                                    text = { Text(text = prop.name) },
                                    onClick = {
                                        viewModel.loadAllInstallments(
                                            orgId = orgId,
                                            statusFilter = selectedStatus,
                                            propertyIdFilter = prop.id,
                                            leaseIdFilter = null
                                        )
                                        showPropertyFilter = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Lease Filter
                if (propertyLeases.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { showLeaseFilter = !showLeaseFilter }) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedLease?.leaseNumber?.let(::ltrIsolate)
                                        ?: stringResource(id = R.string.select_lease_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 180.dp)
                                )
                                if (selectedLeaseId != null) {
                                    Icon(
                                        imageVector = Icons.Filled.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showLeaseFilter,
                            onDismissRequest = { showLeaseFilter = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(text = stringResource(id = R.string.filter_all)) },
                                onClick = {
                                    viewModel.loadAllInstallments(
                                        orgId = orgId,
                                        statusFilter = selectedStatus,
                                        propertyIdFilter = selectedPropertyId,
                                        leaseIdFilter = null
                                    )
                                    showLeaseFilter = false
                                }
                            )
                            propertyLeases.forEach { lease ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(
                                                id = R.string.lease_option_fmt,
                                                ltrIsolate(lease.unitNumber),
                                                lease.tenantName,
                                                ltrIsolate(lease.leaseNumber)
                                            )
                                        )
                                    },
                                    onClick = {
                                        viewModel.loadAllInstallments(
                                            orgId = orgId,
                                            statusFilter = selectedStatus,
                                            propertyIdFilter = selectedPropertyId,
                                            leaseIdFilter = lease.id
                                        )
                                        showLeaseFilter = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (selectedStatus != null || selectedPropertyId != null || selectedLeaseId != null) {
                    TextButton(onClick = {
                        viewModel.clearInstallmentsFilters()
                        viewModel.loadAllInstallments(orgId = orgId)
                    }) {
                        Text(text = stringResource(id = R.string.global_clear_filters))
                    }
                }
            }

            val errorMsg = uiState.errorMessage
            when {
                uiState.isInstallmentsLoading && uiState.allInstallments.isEmpty() -> {
                    LoadingView(modifier = Modifier.fillMaxSize())
                }
                errorMsg != null && uiState.allInstallments.isEmpty() -> {
                    ErrorView(
                        message = errorMsg.asString(),
                        onRetry = {
                            viewModel.loadAllInstallments(
                                orgId = orgId,
                                statusFilter = selectedStatus,
                                propertyIdFilter = selectedPropertyId,
                                leaseIdFilter = selectedLeaseId
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                uiState.allInstallments.isEmpty() -> {
                    EmptyView(
                        title = stringResource(id = R.string.global_installments_empty),
                        subtitle = stringResource(id = R.string.global_installments_empty_sub),
                        emoji = "📅",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isInstallmentsLoading,
                        onRefresh = {
                            viewModel.loadAllInstallments(
                                orgId = orgId,
                                statusFilter = selectedStatus,
                                propertyIdFilter = selectedPropertyId,
                                leaseIdFilter = selectedLeaseId
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "summary_header", contentType = "summary") {
                                InstallmentsSummaryRow(
                                    installments = uiState.allInstallments,
                                    currencyCode = currencyCode,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            if (errorMsg != null && installmentToPay == null) {
                                item(key = "inline_error", contentType = "message") {
                                    InlineMessageCard(text = errorMsg.asString(), isError = true)
                                }
                            }
                            items(
                                items = uiState.allInstallments,
                                key = { it.id },
                                contentType = { "installment" }
                            ) { installment ->
                                val canPayThis = canRecordPayment &&
                                    !installment.isFullyPaid &&
                                    installment.uiStatus != InstallmentStatus.PAID &&
                                    installment.uiStatus != InstallmentStatus.CANCELLED
                                InstallmentCard(
                                    installment = installment,
                                    currencyCode = currencyCode,
                                    onPayClick = if (canPayThis) {
                                        {
                                            viewModel.clearMessages()
                                            installmentToPay = installment
                                        }
                                    } else null
                                )
                            }
                            item(key = "bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    installmentToPay?.let { inst ->
        QuickPayInstallmentDialog(
            installment = inst,
            currencyCode = currencyCode,
            isRecording = uiState.isRecording,
            backendError = uiState.errorMessage,
            onDismiss = {
                if (!uiState.isRecording) {
                    viewModel.clearMessages()
                    installmentToPay = null
                }
            },
            onConfirm = { receiptNumber, amount, paymentDate, method ->
                viewModel.recordPayment(
                    orgId = orgId,
                    installment = inst,
                    receiptNumber = receiptNumber,
                    amount = amount,
                    paymentDate = paymentDate,
                    paymentMethod = method,
                    notes = "",
                    onSuccess = {
                        installmentToPay = null
                        viewModel.loadAllInstallments(
                            orgId = orgId,
                            statusFilter = selectedStatus,
                            propertyIdFilter = selectedPropertyId,
                            leaseIdFilter = selectedLeaseId
                        )
                    },
                    onDashboardRefresh = onPaymentRecorded
                )
            }
        )
    }
}

@Composable
private fun QuickPayInstallmentDialog(
    installment: RentInstallment,
    currencyCode: String,
    isRecording: Boolean,
    backendError: UiText?,
    onDismiss: () -> Unit,
    onConfirm: (receiptNumber: String, amount: BigDecimal, paymentDate: LocalDate, method: PaymentMethod) -> Unit
) {
    var receiptNumber by remember(installment.id) {
        mutableStateOf("REC-${System.currentTimeMillis().toString().takeLast(4)}")
    }
    var amountText by remember(installment.id) {
        mutableStateOf(formatEditableDecimal(installment.remainingBalance))
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var methodDropdownExpanded by remember { mutableStateOf(false) }
    var paymentDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = { if (!isRecording) onDismiss() },
        title = { Text(text = stringResource(id = R.string.record_payment_btn)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = bidiMixedText(
                        stringResource(
                            id = R.string.installment_option_fmt,
                            CurrencyFormatter.formatInt(installment.installmentNumber),
                            formatBidiCurrency(installment.remainingBalance, currencyCode),
                            ltrIsolate(DateFormatter.formatDate(installment.dueDate))
                        )
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                ProEstateTextField(
                    value = receiptNumber,
                    onValueChange = { receiptNumber = it },
                    label = stringResource(id = R.string.receipt_number),
                    enabled = !isRecording,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )

                Spacer(modifier = Modifier.height(10.dp))

                ProEstateTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorRes = null },
                    label = stringResource(id = R.string.amount_collected_fmt, currencyCode),
                    enabled = !isRecording,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.payment_method))
                    Box {
                        OutlinedButton(
                            onClick = { methodDropdownExpanded = true },
                            enabled = !isRecording
                        ) {
                            Text(
                                text = paymentMethodLabel(selectedMethod),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = methodDropdownExpanded,
                            onDismissRequest = { methodDropdownExpanded = false }
                        ) {
                            PaymentMethod.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(text = paymentMethodLabel(m)) },
                                    onClick = {
                                        selectedMethod = m
                                        methodDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.payment_date))
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        enabled = !isRecording
                    ) {
                        Text(text = ltrIsolate(DateFormatter.formatDate(paymentDate)))
                    }
                }

                if (showDatePicker) {
                    DatePickerDialog(
                        selectedDate = paymentDate,
                        onConfirm = { paymentDate = it; showDatePicker = false },
                        onDismiss = { showDatePicker = false },
                        minDate = LocalDate.now().minusYears(10),
                        maxDate = LocalDate.now().plusDays(1),
                        title = stringResource(id = R.string.payment_date)
                    )
                }

                errorRes?.let { res ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = res),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isRecording && amountText.isNotBlank(),
                onClick = {
                    when (val amountResult = FinancialValidator.parseMonetaryInput(amountText)) {
                        is NumericParseResult.Invalid -> errorRes = amountResult.errorRes
                        is NumericParseResult.Valid -> if (amountResult.value > installment.remainingBalance) {
                            errorRes = R.string.err_overpayment
                        } else {
                            onConfirm(receiptNumber, amountResult.value, paymentDate, selectedMethod)
                        }
                    }
                }
            ) {
                if (isRecording) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = stringResource(id = R.string.confirm))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isRecording, onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )
}

private data class InstallmentsSummaryTotals(
    val totalDue: BigDecimal,
    val totalPaid: BigDecimal,
    val totalRemaining: BigDecimal,
    val overdueCount: Int,
    val paidCount: Int
)

@Composable
fun InstallmentsSummaryRow(
    installments: List<RentInstallment>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalProEstateSemanticColors.current
    val summary = remember(installments) {
        var totalDue = BigDecimal.ZERO
        var totalPaid = BigDecimal.ZERO
        var totalRemaining = BigDecimal.ZERO
        var overdueCount = 0
        var paidCount = 0
        for (inst in installments) {
            totalDue += inst.amountDue
            totalPaid += inst.amountPaid
            totalRemaining += inst.remainingBalance
            when (inst.uiStatus) {
                InstallmentStatus.OVERDUE -> overdueCount++
                InstallmentStatus.PAID -> paidCount++
                else -> Unit
            }
        }
        InstallmentsSummaryTotals(
            totalDue = totalDue,
            totalPaid = totalPaid,
            totalRemaining = totalRemaining,
            overdueCount = overdueCount,
            paidCount = paidCount
        )
    }
    val totalDue = summary.totalDue
    val totalPaid = summary.totalPaid
    val totalRemaining = summary.totalRemaining
    val overdueCount = summary.overdueCount
    val paidCount = summary.paidCount

    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(id = R.string.global_installments_summary_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatItem(
                    label = stringResource(id = R.string.global_total_due),
                    value = formatBidiCurrency(totalDue, currencyCode),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatItem(
                    label = stringResource(id = R.string.global_total_paid),
                    value = formatBidiCurrency(totalPaid, currencyCode),
                    valueColor = semanticColors.success,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatItem(
                    label = stringResource(id = R.string.global_total_remaining),
                    value = formatBidiCurrency(totalRemaining, currencyCode),
                    valueColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatItem(
                    label = stringResource(id = R.string.global_overdue_count),
                    value = CurrencyFormatter.formatInt(overdueCount),
                    valueColor = if (overdueCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatItem(
                    label = stringResource(id = R.string.global_paid_count),
                    value = CurrencyFormatter.formatInt(paidCount),
                    valueColor = semanticColors.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryStatItem(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
