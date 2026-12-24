package com.proestate.app.ui.screens.finance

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.proestate.app.domain.model.ExpenseCategory
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.PaymentMethod
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.validation.FinancialValidator
import com.proestate.app.domain.validation.NumericParseResult
import com.proestate.app.ui.components.DatePickerDialog
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ExpenseCard
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.PaymentCard
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.VoidPaymentDialog
import com.proestate.app.ui.components.bidiMixedText
import com.proestate.app.ui.components.expenseCategoryLabel
import com.proestate.app.ui.components.formatBidiCurrency
import com.proestate.app.ui.components.formatEditableDecimal
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.components.paymentMethodLabel
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FinanceScreen(
    orgId: String,
    currencyCode: String,
    uiState: FinanceUiState,
    onLoadData: () -> Unit,
    onRecordPayment: (RentInstallment, receiptNumber: String, amount: BigDecimal, date: LocalDate, method: PaymentMethod, notes: String, onSuccess: () -> Unit) -> Unit,
    onRecordExpense: (propertyId: String?, unitId: String?, category: ExpenseCategory, amount: BigDecimal, date: LocalDate, desc: String, onSuccess: () -> Unit) -> Unit,
    onVoidPayment: (paymentId: String, voidReason: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    autoOpenRecordPaymentDialog: Boolean = false,
    onRecordPaymentDialogConsumed: () -> Unit = {},
    userRole: UserRole? = null,
    onNavigateToInstallments: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClearMessages: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var paymentToVoid by remember { mutableStateOf<PaymentTransaction?>(null) }
    val canRecordPayment = RolePermissions.canRecordPayment(userRole)
    val canRecordExpense = RolePermissions.canRecordExpense(userRole)
    val canVoidPayment = RolePermissions.canVoidPayment(userRole)

    LaunchedEffect(orgId) {
        onLoadData()
    }

    val anyDialogOpen = showPaymentDialog || showExpenseDialog || paymentToVoid != null

    LaunchedEffect(autoOpenRecordPaymentDialog, canRecordPayment) {
        if (autoOpenRecordPaymentDialog) {
            if (canRecordPayment) {
                onClearMessages()
                selectedTab = 0
                showPaymentDialog = true
            }
            onRecordPaymentDialogConsumed()
        }
    }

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

        uiState.successMessage?.let { msg ->
            InlineMessageCard(text = msg.asString(), isError = false)
            Spacer(modifier = Modifier.height(10.dp))
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.finance_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (selectedTab == 0 && canRecordPayment) {
                Button(onClick = {
                    onClearMessages()
                    showPaymentDialog = true
                }) {
                    Text(text = stringResource(id = R.string.record_payment_btn))
                }
            } else if (selectedTab == 1 && canRecordExpense) {
                Button(onClick = {
                    onClearMessages()
                    showExpenseDialog = true
                }) {
                    Text(text = stringResource(id = R.string.record_expense_btn))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = {
                    if (selectedTab != 0) onClearMessages()
                    selectedTab = 0
                },
                text = { Text(text = stringResource(id = R.string.tab_receipts)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = {
                    if (selectedTab != 1) onClearMessages()
                    selectedTab = 1
                },
                text = { Text(text = stringResource(id = R.string.tab_expenses)) }
            )
        }

        // زر الانتقال لشاشة الأقساط الشاملة
        OutlinedButton(
            onClick = onNavigateToInstallments,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            Text(text = stringResource(id = R.string.installments_title))
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.isLoading && uiState.payments.isEmpty() && uiState.expenses.isEmpty()) {
            LoadingView()
        } else if (selectedTab == 0) {
            if (uiState.payments.isEmpty()) {
                EmptyView(
                    title = stringResource(id = R.string.no_payments_found),
                    emoji = "🧾"
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = uiState.payments,
                        key = { it.id },
                        contentType = { "payment" }
                    ) { pay ->
                        PaymentCard(
                            payment = pay,
                            currencyCode = currencyCode,
                            onVoidClick = if (canVoidPayment) {
                                {
                                    onClearMessages()
                                    paymentToVoid = pay
                                }
                            } else null
                        )
                    }
                }
            }
        } else {
            if (uiState.expenses.isEmpty()) {
                EmptyView(
                    title = stringResource(id = R.string.no_expenses_found),
                    emoji = "💸"
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = uiState.expenses,
                        key = { it.id },
                        contentType = { "expense" }
                    ) { exp ->
                        ExpenseCard(
                            expense = exp,
                            currencyCode = currencyCode
                        )
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            currency = currencyCode,
            isRecording = uiState.isRecording,
            backendError = uiState.errorMessage,
            properties = uiState.properties,
            leases = uiState.leases,
            units = uiState.units,
            pendingInstallments = uiState.pendingInstallments,
            onDismiss = {
                if (!uiState.isRecording) {
                    onClearMessages()
                    showPaymentDialog = false
                }
            },
            onConfirm = { inst, rNum, amount, date, method, notes ->
                onRecordPayment(inst, rNum, amount, date, method, notes) {
                    showPaymentDialog = false
                }
            }
        )
    }

    if (showExpenseDialog) {
        RecordExpenseDialog(
            currency = currencyCode,
            isRecording = uiState.isRecording,
            backendError = uiState.errorMessage,
            properties = uiState.properties,
            units = uiState.units,
            onDismiss = {
                if (!uiState.isRecording) {
                    onClearMessages()
                    showExpenseDialog = false
                }
            },
            onConfirm = { propId, unitId, cat, amount, date, desc ->
                onRecordExpense(propId, unitId, cat, amount, date, desc) {
                    showExpenseDialog = false
                }
            }
        )
    }

    paymentToVoid?.let { pay ->
        VoidPaymentDialog(
            isVoiding = uiState.isRecording,
            backendError = uiState.errorMessage,
            onDismiss = {
                if (!uiState.isRecording) {
                    onClearMessages()
                    paymentToVoid = null
                }
            },
            onConfirm = { reason ->
                onVoidPayment(pay.id, reason) {
                    paymentToVoid = null
                }
            }
        )
    }
}

// ───────────── تسجيل سند قبض ─────────────

@Composable
fun RecordPaymentDialog(
    currency: String,
    isRecording: Boolean,
    properties: List<Property>,
    leases: List<Lease>,
    units: List<UnitItem>,
    pendingInstallments: List<RentInstallment>,
    onDismiss: () -> Unit,
    onConfirm: (RentInstallment, receiptNumber: String, amount: BigDecimal, date: LocalDate, method: PaymentMethod, notes: String) -> Unit,
    backendError: UiText? = null
) {
    var receiptNumber by remember { mutableStateOf("REC-${System.currentTimeMillis().toString().takeLast(4)}") }
    val focusManager = LocalFocusManager.current

    // 1) العقار
    var selectedPropertyId by remember { mutableStateOf(properties.firstOrNull()?.id ?: "") }
    var propDropdownExpanded by remember { mutableStateOf(false) }
    val currentProp = properties.find { it.id == selectedPropertyId } ?: properties.firstOrNull()

    // 2) العقود الخاصة بالعقار (الربط: lease.unitId → unit.propertyId، والاحتياط بالاسم)
    val unitPropertyById = remember(units) { units.associate { it.id to it.propertyId } }
    val propertyLeases = remember(currentProp?.id, leases, unitPropertyById) {
        leases.filter { lease ->
            val pid = unitPropertyById[lease.unitId]
            if (pid != null) pid == currentProp?.id else lease.propertyName == currentProp?.name
        }
    }
    var selectedLeaseId by remember(currentProp?.id) { mutableStateOf("") }
    var leaseDropdownExpanded by remember { mutableStateOf(false) }
    val currentLease = propertyLeases.find { it.id == selectedLeaseId } ?: propertyLeases.firstOrNull()

    // 3) الأقساط المستحقة للعقد
    val leaseInstallments = remember(currentLease?.id, pendingInstallments) {
        pendingInstallments.filter { it.leaseId == currentLease?.id }
    }
    var selectedInstallmentId by remember(currentLease?.id) { mutableStateOf("") }
    var instDropdownExpanded by remember { mutableStateOf(false) }
    val activeInst = leaseInstallments.find { it.id == selectedInstallmentId } ?: leaseInstallments.firstOrNull()

    var amountText by remember(activeInst?.id) {
        mutableStateOf(activeInst?.remainingBalance?.let(::formatEditableDecimal) ?: "")
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var methodDropdownExpanded by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var paymentDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isRecording) onDismiss() },
        title = { Text(text = stringResource(id = R.string.record_payment_btn)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = receiptNumber,
                    onValueChange = { receiptNumber = it },
                    label = stringResource(id = R.string.receipt_number),
                    enabled = !isRecording,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = stringResource(id = R.string.step_property), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { propDropdownExpanded = true },
                        enabled = !isRecording && properties.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currentProp?.name ?: stringResource(id = R.string.select_property),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = propDropdownExpanded,
                        onDismissRequest = { propDropdownExpanded = false }
                    ) {
                        properties.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(text = p.name) },
                                onClick = {
                                    selectedPropertyId = p.id
                                    propDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = stringResource(id = R.string.step_lease), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                if (propertyLeases.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.no_leases_for_property),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { leaseDropdownExpanded = true },
                            enabled = !isRecording,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (currentLease != null) {
                                    stringResource(
                                        id = R.string.lease_option_fmt,
                                        ltrIsolate(currentLease.unitNumber),
                                        currentLease.tenantName,
                                        ltrIsolate(currentLease.leaseNumber)
                                    )
                                } else {
                                    stringResource(id = R.string.select_lease_hint)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = leaseDropdownExpanded,
                            onDismissRequest = { leaseDropdownExpanded = false }
                        ) {
                            propertyLeases.forEach { l ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(
                                                id = R.string.lease_option_fmt,
                                                ltrIsolate(l.unitNumber),
                                                l.tenantName,
                                                ltrIsolate(l.leaseNumber)
                                            )
                                        )
                                    },
                                    onClick = {
                                        selectedLeaseId = l.id
                                        leaseDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = stringResource(id = R.string.step_installment), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                if (currentLease != null && leaseInstallments.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.all_installments_paid),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { instDropdownExpanded = true },
                            enabled = !isRecording && leaseInstallments.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (activeInst != null) {
                                    bidiMixedText(
                                        stringResource(
                                            id = R.string.installment_option_fmt,
                                            CurrencyFormatter.formatInt(activeInst.installmentNumber),
                                            formatBidiCurrency(activeInst.remainingBalance, currency),
                                            ltrIsolate(DateFormatter.formatDate(activeInst.dueDate))
                                        )
                                    )
                                } else {
                                    stringResource(id = R.string.step_installment)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = instDropdownExpanded,
                            onDismissRequest = { instDropdownExpanded = false }
                        ) {
                            leaseInstallments.forEach { inst ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = bidiMixedText(
                                                stringResource(
                                                    id = R.string.installment_option_fmt,
                                                    CurrencyFormatter.formatInt(inst.installmentNumber),
                                                    formatBidiCurrency(inst.remainingBalance, currency),
                                                    ltrIsolate(DateFormatter.formatDate(inst.dueDate))
                                                )
                                            )
                                        )
                                    },
                                    onClick = {
                                        selectedInstallmentId = inst.id
                                        instDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ProEstateTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorRes = null },
                    label = stringResource(id = R.string.amount_collected_fmt, currency),
                    enabled = !isRecording && activeInst != null,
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
                        OutlinedButton(onClick = { methodDropdownExpanded = true }, enabled = !isRecording) {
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

                // Payment Date Picker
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
                        minDate = currentLease?.startDate ?: LocalDate.now().minusYears(10),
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
                enabled = !isRecording && activeInst != null && amountText.isNotBlank(),
                onClick = {
                    val inst = activeInst
                    val amountResult = FinancialValidator.parseMonetaryInput(amountText)
                    when {
                        inst == null -> Unit
                        amountResult is NumericParseResult.Invalid -> errorRes = amountResult.errorRes
                        amountResult is NumericParseResult.Valid && amountResult.value > inst.remainingBalance ->
                            errorRes = R.string.err_overpayment
                        amountResult is NumericParseResult.Valid ->
                            onConfirm(inst, receiptNumber, amountResult.value, paymentDate, selectedMethod, "")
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

// ───────────── تسجيل مصروف ─────────────
// expenses.property_id في قاعدة البيانات NOT NULL، لذلك اختيار العقار إلزامي.

@Composable
fun RecordExpenseDialog(
    currency: String,
    isRecording: Boolean,
    properties: List<Property>,
    units: List<UnitItem>,
    onDismiss: () -> Unit,
    onConfirm: (propertyId: String?, unitId: String?, category: ExpenseCategory, amount: BigDecimal, date: LocalDate, desc: String) -> Unit,
    backendError: UiText? = null
) {
    var selectedPropertyId by remember { mutableStateOf(properties.firstOrNull()?.id) }
    var propDropdownExpanded by remember { mutableStateOf(false) }
    val currentProp = properties.find { it.id == selectedPropertyId }

    val propertyUnits = remember(selectedPropertyId, units) {
        units.filter { it.propertyId == selectedPropertyId }
    }
    var selectedUnitId by remember(selectedPropertyId) { mutableStateOf<String?>(null) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    val currentUnit = propertyUnits.find { it.id == selectedUnitId }

    var selectedCategory by remember { mutableStateOf(ExpenseCategory.MAINTENANCE) }
    var catDropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var expenseDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = { if (!isRecording) onDismiss() },
        title = { Text(text = stringResource(id = R.string.record_expense_btn)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(text = stringResource(id = R.string.expense_property_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (properties.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.no_properties_for_expense),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { propDropdownExpanded = true },
                            enabled = !isRecording,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = currentProp?.name ?: stringResource(id = R.string.select_property),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = propDropdownExpanded,
                            onDismissRequest = { propDropdownExpanded = false }
                        ) {
                            properties.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(text = p.name) },
                                    onClick = {
                                        selectedPropertyId = p.id
                                        propDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = stringResource(id = R.string.expense_unit_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (propertyUnits.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.whole_building),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { unitDropdownExpanded = true },
                            enabled = !isRecording,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (currentUnit != null) {
                                    stringResource(id = R.string.property_unit_fmt, currentProp?.name ?: "", ltrIsolate(currentUnit.unitNumber))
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
                            DropdownMenuItem(
                                text = { Text(text = stringResource(id = R.string.whole_building)) },
                                onClick = {
                                    selectedUnitId = null
                                    unitDropdownExpanded = false
                                }
                            )
                            propertyUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = {
                                        Text(text = stringResource(id = R.string.property_unit_fmt, currentProp?.name ?: "", ltrIsolate(u.unitNumber)))
                                    },
                                    onClick = {
                                        selectedUnitId = u.id
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(text = stringResource(id = R.string.expense_category), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { catDropdownExpanded = true },
                        enabled = !isRecording,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = expenseCategoryLabel(selectedCategory),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = catDropdownExpanded,
                        onDismissRequest = { catDropdownExpanded = false }
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(text = expenseCategoryLabel(cat)) },
                                onClick = {
                                    selectedCategory = cat
                                    catDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ProEstateTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorRes = null },
                    label = stringResource(id = R.string.expense_amount_fmt, currency),
                    enabled = !isRecording,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.expense_date))
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        enabled = !isRecording
                    ) {
                        Text(text = ltrIsolate(DateFormatter.formatDate(expenseDate)))
                    }
                }

                if (showDatePicker) {
                    DatePickerDialog(
                        selectedDate = expenseDate,
                        onConfirm = { expenseDate = it; showDatePicker = false },
                        onDismiss = { showDatePicker = false },
                        minDate = LocalDate.now().minusYears(10),
                        maxDate = LocalDate.now(),
                        title = stringResource(id = R.string.expense_date)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                ProEstateTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(id = R.string.expense_desc_hint),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isRecording
                )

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
                enabled = !isRecording && selectedPropertyId != null && amountText.isNotBlank(),
                onClick = {
                    when (val amountResult = FinancialValidator.parseMonetaryInput(amountText)) {
                        is NumericParseResult.Invalid -> errorRes = amountResult.errorRes
                        is NumericParseResult.Valid -> onConfirm(
                            selectedPropertyId,
                            selectedUnitId,
                            selectedCategory,
                            amountResult.value,
                            expenseDate,
                            description.trim()
                        )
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