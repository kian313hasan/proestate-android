package com.proestate.app.ui.screens.leases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.PaymentFrequency
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.validation.FinancialValidator
import com.proestate.app.domain.validation.NumericParseResult
import com.proestate.app.ui.components.BackArrowIcon
import com.proestate.app.ui.components.ConfirmActionDialog
import com.proestate.app.ui.components.DatePickerDialog
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.InstallmentCard
import com.proestate.app.ui.components.LeaseCard
import com.proestate.app.ui.components.LeaseStatusBadge
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.frequencyLabel
import com.proestate.app.ui.components.ltrIsolate
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeasesScreen(
    orgId: String,
    currencyCode: String,
    uiState: LeaseUiState,
    onLoadData: () -> Unit,
    onLoadUnitsForProperty: (propertyId: String) -> Unit,
    onSelectLease: (Lease?) -> Unit,
    onCreateLease: (
        unitId: String,
        tenantId: String?,
        newTenantName: String,
        newTenantPhone: String,
        leaseNumber: String,
        startDate: LocalDate,
        endDate: LocalDate,
        totalAmount: BigDecimal,
        deposit: BigDecimal,
        frequency: PaymentFrequency,
        onSuccess: () -> Unit
    ) -> Unit,
    onTerminateLease: (leaseId: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    canTerminateLease: Boolean = true,
    onOpenTenants: () -> Unit = {},
    autoOpenCreateDialog: Boolean = false,
    onCreateDialogConsumed: () -> Unit = {},
    userRole: UserRole? = null,
    modifier: Modifier = Modifier,
    onClearMessages: () -> Unit = {}
) {
    var showCreateLeaseDialog by remember { mutableStateOf(false) }
    var showTerminateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(orgId) {
        onLoadData()
    }

    val canCreateLease = RolePermissions.canCreateLease(userRole)

    val anyDialogOpen = showCreateLeaseDialog || showTerminateDialog

    LaunchedEffect(autoOpenCreateDialog, canCreateLease) {
        if (autoOpenCreateDialog) {
            if (canCreateLease) {
                onClearMessages()
                onSelectLease(null)
                showCreateLeaseDialog = true
            }
            onCreateDialogConsumed()
        }
    }

    val selected = uiState.selectedLease

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (!anyDialogOpen) {
            uiState.errorMessage?.let { err ->
                InlineMessageCard(text = err.asString(), isError = true)
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        uiState.warningMessage?.let { msg ->
            InlineMessageCard(text = "⚠️ ${msg.asString()}", isWarning = true)
            Spacer(modifier = Modifier.height(10.dp))
        }

        uiState.successMessage?.let { msg ->
            InlineMessageCard(text = msg.asString(), isError = false)
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (selected == null) {
            // ───────────── قائمة العقود ─────────────
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(id = R.string.leases_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(onClick = onOpenTenants) {
                        Text(text = stringResource(id = R.string.tenants_title))
                    }
                    if (canCreateLease) {
                        Button(onClick = {
                            onClearMessages()
                            showCreateLeaseDialog = true
                        }) {
                            Text(text = stringResource(id = R.string.create_lease))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading && uiState.leases.isEmpty()) {
                LoadingView()
            } else if (uiState.leases.isEmpty()) {
                EmptyView(
                    title = stringResource(id = R.string.no_leases_found),
                    subtitle = stringResource(id = R.string.no_leases_hint),
                    emoji = "📄"
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(
                        items = uiState.leases,
                        key = { it.id },
                        contentType = { "lease" }
                    ) { lease ->
                        LeaseCard(
                            lease = lease,
                            onClick = {
                                onClearMessages()
                                onSelectLease(lease)
                            }
                        )
                    }
                }
            }
        } else {
            // ───────────── تفاصيل العقد وجدول الأقساط ─────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    onClearMessages()
                    onSelectLease(null)
                }) {
                    BackArrowIcon(modifier = Modifier.padding(end = 4.dp))
                    Text(text = stringResource(id = R.string.back_to_leases))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "lease_summary", contentType = "summary") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stringResource(id = R.string.lease_number)}: ${ltrIsolate(selected.leaseNumber)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                LeaseStatusBadge(status = selected.uiStatus)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "${stringResource(id = R.string.tenant_label)}: ${selected.tenantName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.lease_location_fmt,
                                    selected.propertyName,
                                    ltrIsolate(selected.unitNumber)
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.lease_period_fmt,
                                    ltrIsolate(DateFormatter.formatDate(selected.startDate)),
                                    ltrIsolate(DateFormatter.formatDate(selected.effectiveEndDate))
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = stringResource(
                                    id = R.string.lease_total_fmt,
                                    formatBidiCurrency(selected.totalContractAmount, selected.currencyCode),
                                    formatBidiCurrency(selected.securityDeposit, selected.currencyCode)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )

                            val canTerminate = canTerminateLease && RolePermissions.canTerminateLease(userRole)
                            if (selected.uiStatus == LeaseStatus.ACTIVE && canTerminate) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        onClearMessages()
                                        showTerminateDialog = true
                                    },
                                    enabled = !uiState.isTerminating,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    if (uiState.isTerminating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = stringResource(id = R.string.terminate_lease),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "installments_header", contentType = "header") {
                    Text(
                        text = "${stringResource(id = R.string.installments_schedule)} (${CurrencyFormatter.formatInt(uiState.installments.size)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                if (uiState.isInstallmentsLoading && uiState.installments.isEmpty()) {
                    item(key = "installments_loading", contentType = "loading") {
                        LoadingView(modifier = Modifier.padding(vertical = 32.dp))
                    }
                } else {
                    items(
                        items = uiState.installments,
                        key = { it.id },
                        contentType = { "installment" }
                    ) { inst ->
                        InstallmentCard(
                            installment = inst,
                            currencyCode = currencyCode
                        )
                    }
                }
            }
        }
    }

    if (showCreateLeaseDialog) {
        CreateLeaseDialog(
            currency = currencyCode,
            isCreating = uiState.isCreatingLease,
            backendError = uiState.errorMessage,
            tenants = uiState.tenants,
            properties = uiState.properties,
            availableUnits = uiState.availableUnits,
            onPropertySelected = { propId -> onLoadUnitsForProperty(propId) },
            onDismiss = {
                if (!uiState.isCreatingLease) {
                    onClearMessages()
                    showCreateLeaseDialog = false
                }
            },
            onConfirm = { unitId, tenantId, tName, tPhone, leaseNum, sDate, eDate, amount, deposit, freq ->
                onCreateLease(unitId, tenantId, tName, tPhone, leaseNum, sDate, eDate, amount, deposit, freq) {
                    showCreateLeaseDialog = false
                }
            }
        )
    }

    if (showTerminateDialog && selected != null) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.terminate_lease_confirm_title),
            message = stringResource(id = R.string.terminate_lease_confirm_body),
            confirmLabel = stringResource(id = R.string.terminate_lease_confirm_btn),
            isDestructive = true,
            isLoading = uiState.isTerminating,
            errorMessage = uiState.errorMessage?.asString(),
            onConfirm = {
                onTerminateLease(selected.id) {
                    showTerminateDialog = false
                }
            },
            onDismiss = {
                onClearMessages()
                showTerminateDialog = false
            }
        )
    }
}

// ───────────── إنشاء عقد ─────────────

@Composable
private fun TenantModeButton(
    selected: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) {
            Text(text = text, style = MaterialTheme.typography.labelSmall)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) {
            Text(text = text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CreateLeaseDialog(
    currency: String,
    isCreating: Boolean,
    backendError: UiText?,
    tenants: List<Tenant>,
    properties: List<Property>,
    availableUnits: List<UnitItem>,
    onPropertySelected: (propertyId: String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        unitId: String,
        tenantId: String?,
        tenantName: String,
        tenantPhone: String,
        leaseNumber: String,
        startDate: LocalDate,
        endDate: LocalDate,
        totalAmount: BigDecimal,
        deposit: BigDecimal,
        frequency: PaymentFrequency
    ) -> Unit
) {
    var leaseNumber by remember { mutableStateOf("L-${System.currentTimeMillis().toString().takeLast(4)}") }
    var selectedPropertyId by remember { mutableStateOf(properties.firstOrNull()?.id ?: "") }
    var propDropdownExpanded by remember { mutableStateOf(false) }

    var selectedUnitId by remember { mutableStateOf("") }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    var isNewTenant by remember { mutableStateOf(tenants.isEmpty()) }
    var selectedTenantId by remember { mutableStateOf(tenants.firstOrNull()?.id) }
    var tenantDropdownExpanded by remember { mutableStateOf(false) }
    var newTenantName by remember { mutableStateOf("") }
    var newTenantPhone by remember { mutableStateOf("") }

    var startDate by remember { mutableStateOf<LocalDate?>(null) }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var totalAmountText by remember { mutableStateOf("") }
    var depositText by remember { mutableStateOf("0") }
    var selectedFrequency by remember { mutableStateOf(PaymentFrequency.MONTHLY) }
    var freqDropdownExpanded by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current
    val selectedUnit = availableUnits.find { it.id == selectedUnitId }

    // تحميل وحدات العقار المحدد تلقائياً (بما فيها العقار الأول عند فتح النافذة)
    LaunchedEffect(selectedPropertyId) {
        if (selectedPropertyId.isNotBlank()) {
            selectedUnitId = ""
            onPropertySelected(selectedPropertyId)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = { Text(stringResource(id = R.string.create_lease), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                }
                ProEstateTextField(
                    value = leaseNumber,
                    onValueChange = { leaseNumber = it },
                    label = stringResource(id = R.string.lease_number),
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )

                Text(
                    text = stringResource(id = R.string.select_property),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    OutlinedButton(
                        onClick = { propDropdownExpanded = true },
                        enabled = !isCreating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = properties.find { it.id == selectedPropertyId }?.name
                                ?: stringResource(id = R.string.select_property),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = propDropdownExpanded,
                        onDismissRequest = { propDropdownExpanded = false }
                    ) {
                        properties.forEach { prop ->
                            DropdownMenuItem(
                                text = { Text(prop.name) },
                                onClick = {
                                    selectedPropertyId = prop.id
                                    propDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(id = R.string.select_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    OutlinedButton(
                        onClick = { unitDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isCreating && availableUnits.isNotEmpty()
                    ) {
                        Text(
                            text = if (selectedUnit != null) {
                                stringResource(id = R.string.unit_label_fmt, ltrIsolate(selectedUnit.unitNumber))
                            } else if (availableUnits.isEmpty()) {
                                stringResource(id = R.string.no_units_available)
                            } else {
                                stringResource(id = R.string.select_unit)
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = unitDropdownExpanded,
                        onDismissRequest = { unitDropdownExpanded = false }
                    ) {
                        availableUnits.forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.unit_label_fmt, ltrIsolate(unit.unitNumber))) },
                                onClick = {
                                    selectedUnitId = unit.id
                                    unitDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tenants.isNotEmpty()) {
                        TenantModeButton(
                            selected = !isNewTenant,
                            text = stringResource(id = R.string.select_existing_tenant),
                            onClick = { isNewTenant = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TenantModeButton(
                        selected = isNewTenant,
                        text = stringResource(id = R.string.create_new_tenant),
                        onClick = { isNewTenant = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isNewTenant) {
                    Box {
                        OutlinedButton(
                            onClick = { tenantDropdownExpanded = true },
                            enabled = !isCreating,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tenants.find { it.id == selectedTenantId }?.fullName
                                    ?: stringResource(id = R.string.select_existing_tenant),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = tenantDropdownExpanded,
                            onDismissRequest = { tenantDropdownExpanded = false }
                        ) {
                            tenants.forEach { tenant ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (tenant.phone.isBlank()) tenant.fullName
                                            else "${tenant.fullName} - ${ltrIsolate(tenant.phone)}"
                                        )
                                    },
                                    onClick = {
                                        selectedTenantId = tenant.id
                                        tenantDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    ProEstateTextField(
                        value = newTenantName,
                        onValueChange = { newTenantName = it },
                        label = stringResource(id = R.string.tenant_name),
                        enabled = !isCreating,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    ProEstateTextField(
                        value = newTenantPhone,
                        onValueChange = { newTenantPhone = it },
                        label = stringResource(id = R.string.tenant_phone),
                        enabled = !isCreating,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                }

                // Start Date Picker
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(id = R.string.start_date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showStartDatePicker = true },
                        enabled = !isCreating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = startDate?.let { ltrIsolate(DateFormatter.formatDate(it)) }
                                ?: stringResource(id = R.string.select_date),
                            color = if (startDate != null) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // End Date Picker
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(id = R.string.end_date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showEndDatePicker = true },
                        enabled = !isCreating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = endDate?.let { ltrIsolate(DateFormatter.formatDate(it)) }
                                ?: stringResource(id = R.string.select_date),
                            color = if (endDate != null) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ProEstateTextField(
                    value = totalAmountText,
                    onValueChange = { totalAmountText = it; errorRes = null },
                    label = "${stringResource(id = R.string.contract_amount)} ($currency)",
                    placeholder = selectedUnit?.let { formatBidiCurrency(it.defaultRentAmount, currency) } ?: "",
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                ProEstateTextField(
                    value = depositText,
                    onValueChange = { depositText = it; errorRes = null },
                    label = "${stringResource(id = R.string.security_deposit)} ($currency)",
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Text(
                    text = stringResource(id = R.string.payment_frequency),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    OutlinedButton(
                        onClick = { freqDropdownExpanded = true },
                        enabled = !isCreating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = frequencyLabel(selectedFrequency),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = freqDropdownExpanded,
                        onDismissRequest = { freqDropdownExpanded = false }
                    ) {
                        PaymentFrequency.entries.forEach { freq ->
                            DropdownMenuItem(
                                text = { Text(frequencyLabel(freq)) },
                                onClick = {
                                    selectedFrequency = freq
                                    freqDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                errorRes?.let { res ->
                    Text(
                        text = stringResource(id = res),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isCreating && selectedUnitId.isNotBlank() && leaseNumber.isNotBlank() &&
                        totalAmountText.isNotBlank() && startDate != null && endDate != null &&
                        (if (isNewTenant) newTenantName.isNotBlank() else selectedTenantId != null),
                onClick = {
                    val amountResult = FinancialValidator.parseMonetaryInput(totalAmountText)
                    val depositResult = FinancialValidator.parseMonetaryInput(
                        raw = depositText,
                        allowZero = true,
                        allowBlankAsZero = true
                    )
                    val sDate = startDate
                    val eDate = endDate
                    when {
                        sDate == null || eDate == null ->
                            errorRes = R.string.err_invalid_dates_numbers
                        !eDate.isAfter(sDate) ->
                            errorRes = R.string.err_end_after_start
                        amountResult is NumericParseResult.Invalid ->
                            errorRes = amountResult.errorRes
                        depositResult is NumericParseResult.Invalid ->
                            errorRes = depositResult.errorRes
                        amountResult is NumericParseResult.Valid && depositResult is NumericParseResult.Valid -> onConfirm(
                            selectedUnitId,
                            if (!isNewTenant) selectedTenantId else null,
                            if (isNewTenant) newTenantName.trim() else "",
                            if (isNewTenant) newTenantPhone.trim() else "",
                            leaseNumber.trim(),
                            sDate,
                            eDate,
                            amountResult.value,
                            depositResult.value,
                            selectedFrequency
                        )
                    }
                }
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = stringResource(id = R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isCreating, onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )

    // Date Pickers
    if (showStartDatePicker) {
        DatePickerDialog(
            selectedDate = startDate ?: LocalDate.now(),
            onConfirm = { startDate = it; showStartDatePicker = false },
            onDismiss = { showStartDatePicker = false },
            minDate = LocalDate.now().minusYears(10),
            maxDate = LocalDate.now().plusYears(30),
            title = stringResource(id = R.string.start_date)
        )
    }
    if (showEndDatePicker) {
        DatePickerDialog(
            selectedDate = endDate ?: (startDate?.plusYears(1) ?: LocalDate.now().plusYears(1)),
            onConfirm = { endDate = it; showEndDatePicker = false },
            onDismiss = { showEndDatePicker = false },
            minDate = startDate?.plusDays(1) ?: LocalDate.now().minusYears(10),
            maxDate = LocalDate.now().plusYears(30),
            title = stringResource(id = R.string.end_date)
        )
    }
}