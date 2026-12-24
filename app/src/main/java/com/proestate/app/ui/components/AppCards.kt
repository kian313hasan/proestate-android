package com.proestate.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.CurrencyFormatter
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.Expense
import com.proestate.app.domain.model.Lease
import com.proestate.app.domain.model.PaymentTransaction
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.RentInstallment
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UserRole
import java.math.BigDecimal

// ============================================================
// بطاقة العقار - قائمة العقارات (قابلة للنقر، مع زر تعديل اختياري)
// ============================================================

@Composable
fun PropertyCard(
    property: Property,
    onClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    showUnitsCount: Boolean = true,
    showOwner: Boolean = true,
    showCity: Boolean = true,
    userRole: UserRole? = null,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = propertyTypeEmoji(property.propertyType),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = property.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = propertyTypeLabel(property.propertyType),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canEditProperty = RolePermissions.canUpdateProperty(userRole)
                    if (canEditProperty && onEditClick != null) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.edit),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (showUnitsCount && !(canEditProperty && onEditClick != null)) {
                        Text(
                            text = stringResource(
                                id = R.string.units_count_fmt,
                                CurrencyFormatter.formatInt(property.totalUnitsCount)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showOwner) {
                    LabeledInfo(
                        label = stringResource(id = R.string.owner_label),
                        value = property.ownerName.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showCity) {
                    LabeledInfo(
                        label = stringResource(id = R.string.property_city),
                        value = property.city.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showUnitsCount) {
                    LabeledInfo(
                        label = stringResource(id = R.string.units_count),
                        value = CurrencyFormatter.formatInt(property.totalUnitsCount)
                    )
                }
            }

            if (property.address.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "📍 ${property.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ============================================================
// بطاقة الوحدة - قائمة الوحدات (قابلة للنقر، مع شارة إشغال، زر تعديل، زر صيانة)
// ============================================================

@Composable
fun UnitCard(
    unit: UnitItem,
    currencyCode: String = "USD",
    onClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    onToggleMaintenance: ((UnitOperationalStatus) -> Unit)? = null,
    userRole: UserRole? = null,
    showOccupancyBadge: Boolean = true,
    showRent: Boolean = true,
    showFloor: Boolean = true,
    showRooms: Boolean = true,
    showArea: Boolean = true,
    modifier: Modifier = Modifier
) {
    val containerColor = when (unit.computedOccupancyStatus) {
        UnitOccupancyStatus.OCCUPIED -> MaterialTheme.colorScheme.primaryContainer
        UnitOccupancyStatus.RESERVED_FUTURE -> MaterialTheme.colorScheme.secondaryContainer
        UnitOccupancyStatus.UNDER_MAINTENANCE -> MaterialTheme.colorScheme.tertiaryContainer
        UnitOccupancyStatus.VACANT -> MaterialTheme.colorScheme.surface
    }
    val contentColor = androidx.compose.material3.contentColorFor(containerColor)

    // وحدة لها عقد نشط أو قادم لا يُسمح بتحويلها للصيانة
    val hasLease = unit.computedOccupancyStatus == UnitOccupancyStatus.OCCUPIED ||
            unit.computedOccupancyStatus == UnitOccupancyStatus.RESERVED_FUTURE

    val canToggleMaintenance = RolePermissions.canToggleUnitStatus(userRole)
    val canEditUnit = RolePermissions.canUpdateUnit(userRole)

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = unitTypeEmoji(unit.unitType),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = stringResource(id = R.string.unit_label_fmt, ltrIsolate(unit.unitNumber)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = unitTypeLabel(unit.unitType),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.88f)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showOccupancyBadge) {
                        UnitOccupancyBadge(status = unit.computedOccupancyStatus)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (canEditUnit && onEditClick != null) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.edit),
                                tint = contentColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showFloor) {
                    LabeledInfo(
                        label = stringResource(id = R.string.floor_number),
                        value = CurrencyFormatter.formatInt(unit.floorNumber)
                    )
                }
                if (showRooms) {
                    LabeledInfo(
                        label = stringResource(id = R.string.rooms_label),
                        value = stringResource(
                            id = R.string.rooms_value_fmt,
                            CurrencyFormatter.formatInt(unit.bedrooms),
                            CurrencyFormatter.formatInt(unit.bathrooms)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showArea) {
                    LabeledInfo(
                        label = stringResource(id = R.string.area_label),
                        value = stringResource(id = R.string.area_value_fmt, CurrencyFormatter.formatNumber(unit.areaSqm)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (showRent) {
                        Text(
                            text = stringResource(id = R.string.default_rent),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.88f)
                        )
                        Text(
                            text = formatBidiCurrency(unit.defaultRentAmount, currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (unit.computedOccupancyStatus == UnitOccupancyStatus.VACANT)
                                MaterialTheme.colorScheme.primary else contentColor
                        )
                    }
                }

                if (canToggleMaintenance && onToggleMaintenance != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        if (unit.operationalStatus == UnitOperationalStatus.UNDER_MAINTENANCE) {
                            OutlinedButton(onClick = { onToggleMaintenance(UnitOperationalStatus.AVAILABLE) }) {
                                Text(text = stringResource(id = R.string.set_available), style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onToggleMaintenance(UnitOperationalStatus.UNDER_MAINTENANCE) },
                                enabled = !hasLease
                            ) {
                                Text(text = stringResource(id = R.string.set_maintenance), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (hasLease && unit.operationalStatus != UnitOperationalStatus.UNDER_MAINTENANCE) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.maintenance_unavailable_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) { content() }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) { content() }
    }
}

// ============================================================
// بطاقة العقد - قائمة العقود (قابلة للنقر، مع شارة حالة)
// ============================================================

@Composable
fun LeaseCard(
    lease: Lease,
    onClick: () -> Unit,
    showTenant: Boolean = true,
    showLocation: Boolean = true,
    showPeriod: Boolean = true,
    showTotal: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(id = R.string.lease_number)}: ${ltrIsolate(lease.leaseNumber)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                LeaseStatusBadge(status = lease.uiStatus)
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (showTenant) {
                Text(
                    text = "${stringResource(id = R.string.tenant_label)}: ${lease.tenantName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (showLocation) {
                Text(
                    text = stringResource(
                        id = R.string.lease_location_fmt,
                        lease.propertyName,
                        ltrIsolate(lease.unitNumber)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (showPeriod) {
                Text(
                    text = stringResource(
                        id = R.string.lease_period_fmt,
                        ltrIsolate(DateFormatter.formatDate(lease.startDate)),
                        ltrIsolate(DateFormatter.formatDate(lease.effectiveEndDate))
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (showTotal) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatBidiCurrency(lease.totalContractAmount, lease.currencyCode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.view_installments),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ForwardArrowIcon(tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// ============================================================
// بطاقة القسط - جدول الأقساط (مع شارة حالة، زر دفع اختياري)
// ============================================================

@Composable
fun InstallmentCard(
    installment: RentInstallment,
    currencyCode: String = "USD",
    onPayClick: (() -> Unit)? = null,
    showDueDate: Boolean = true,
    showAmountDue: Boolean = true,
    showRemaining: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bidiMixedText(
                        stringResource(
                            id = R.string.installment_number_fmt,
                            CurrencyFormatter.formatInt(installment.installmentNumber)
                        )
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                InstallmentStatusBadge(status = installment.uiStatus)
            }
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showDueDate) {
                    Text(
                        text = stringResource(
                            id = R.string.installment_due_fmt,
                            ltrIsolate(DateFormatter.formatDate(installment.dueDate))
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showAmountDue) {
                    Text(
                        text = formatBidiCurrency(installment.amountDue, currencyCode),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (showRemaining && !installment.isFullyPaid && installment.amountPaid > BigDecimal.ZERO) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        id = R.string.remaining_value_fmt,
                        formatBidiCurrency(installment.remainingBalance, currencyCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (onPayClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onPayClick, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(id = R.string.record_payment_btn))
                }
            }
        }
    }
}

// ============================================================
// بطاقة المصروف
// ============================================================

@Composable
fun ExpenseCard(
    expense: Expense,
    currencyCode: String = "USD",
    showCategory: Boolean = true,
    showLocation: Boolean = true,
    showDate: Boolean = true,
    showDescription: Boolean = true,
    modifier: Modifier = Modifier
) {
    val location = when {
        expense.propertyName.isNotBlank() && expense.unitNumber.isNotBlank() ->
            stringResource(id = R.string.property_unit_fmt, expense.propertyName, ltrIsolate(expense.unitNumber))
        expense.propertyName.isNotBlank() ->
            "${expense.propertyName} — ${stringResource(id = R.string.whole_building)}"
        else -> ""
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (showCategory) {
                    Text(
                        text = expenseCategoryLabel(expense.category),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (showLocation && location.isNotBlank()) {
                    Text(
                        text = location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showDate) {
                    Text(
                        text = ltrIsolate(DateFormatter.formatDate(expense.expenseDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showDescription && expense.description.isNotBlank()) {
                    Text(
                        text = expense.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatBidiCurrency(expense.amount, currencyCode),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

// ============================================================
// بطاقة سند الدفع
// ============================================================

@Composable
fun PaymentCard(
    payment: PaymentTransaction,
    currencyCode: String = "USD",
    onVoid: ((String) -> Unit)? = null,
    onVoidClick: (() -> Unit)? = null,
    showLocation: Boolean = true,
    showTenant: Boolean = true,
    showLease: Boolean = true,
    showInstallment: Boolean = true,
    showDate: Boolean = true,
    showMethod: Boolean = true,
    modifier: Modifier = Modifier
) {
    val location = when {
        payment.propertyName.isNotBlank() && payment.unitNumber.isNotBlank() ->
            stringResource(id = R.string.property_unit_fmt, payment.propertyName, ltrIsolate(payment.unitNumber))
        payment.propertyName.isNotBlank() -> payment.propertyName
        else -> ""
    }
    var showVoidDialog by remember { mutableStateOf(false) }

    val isVoided = payment.status == "VOIDED"

    Card(
        modifier = modifier
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isVoided) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bidiMixedText(
                            stringResource(id = R.string.receipt_value_fmt, payment.receiptNumber.ifBlank { "—" })
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isVoided) {
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(
                            text = stringResource(id = R.string.status_voided),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                if (showLocation && location.isNotBlank()) {
                    Text(
                        text = location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (showTenant && payment.tenantName.isNotBlank()) {
                    Text(
                        text = stringResource(id = R.string.tenant_value_fmt, payment.tenantName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showLease && payment.leaseNumber.isNotBlank()) {
                    Text(
                        text = bidiMixedText(stringResource(id = R.string.lease_number_fmt, payment.leaseNumber)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showInstallment && payment.installmentNumber != null) {
                    Text(
                        text = bidiMixedText(
                            stringResource(
                                id = R.string.installment_number_fmt,
                                CurrencyFormatter.formatInt(payment.installmentNumber)
                            )
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (showInstallment && payment.installmentNumbers.size > 1) {
                    Text(
                        text = bidiMixedText(
                            stringResource(
                                id = R.string.installments_list_fmt,
                                payment.installmentNumbers.joinToString(", ") { "#${CurrencyFormatter.formatInt(it)}" }
                            )
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (showDate) {
                    Text(
                        text = ltrIsolate(DateFormatter.formatDate(payment.paymentDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showMethod) {
                    Text(
                        text = paymentMethodLabel(payment.paymentMethod),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val resolvedVoidReason = payment.voidReason?.takeIf { it.isNotBlank() }
                    ?: payment.notes.takeIf { it.startsWith("VOID: ") }?.removePrefix("VOID: ")
                if (isVoided && !resolvedVoidReason.isNullOrBlank()) {
                    Text(
                        text = stringResource(id = R.string.void_reason_fmt, resolvedVoidReason),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatBidiCurrency(payment.amount, currencyCode),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isVoided) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
                if ((onVoidClick != null || onVoid != null) && !isVoided) {
                    OutlinedButton(
                        onClick = { onVoidClick?.invoke() ?: run { showVoidDialog = true } },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(text = stringResource(id = R.string.void_payment_title), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showVoidDialog) {
        VoidPaymentDialog(
            onDismiss = { showVoidDialog = false },
            onConfirm = { reason ->
                onVoid?.invoke(reason)
                showVoidDialog = false
            }
        )
    }
}

@Composable
fun VoidPaymentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    isVoiding: Boolean = false,
    backendError: UiText? = null
) {
    var reason by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (reason.trim().isBlank()) {
            errorRes = R.string.void_reason_required
        } else {
            onConfirm(reason.trim())
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isVoiding) onDismiss() },
        title = { Text(text = stringResource(id = R.string.void_payment_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = stringResource(id = R.string.void_payment_msg),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProEstateTextField(
                    value = reason,
                    onValueChange = { reason = it; errorRes = null },
                    label = stringResource(id = R.string.void_reason_label),
                    enabled = !isVoiding,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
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
            Button(
                onClick = { submit() },
                enabled = !isVoiding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (isVoiding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(text = stringResource(id = R.string.void_payment_title))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isVoiding) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )
}

// ============================================================
// بطاقة إحصائية صغيرة (للوحة التحكم)
// ============================================================

@Composable
fun StatCard(
    title: String,
    value: String,
    emoji: String = "",
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (emoji.isNotBlank()) {
                Text(text = emoji, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

// ============================================================
// مساعدات مشتركة
// ============================================================

@Composable
fun LabeledInfo(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalContentColor.current.copy(alpha = 0.88f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun propertyTypeEmoji(type: com.proestate.app.domain.model.PropertyType): String = when (type) {
    com.proestate.app.domain.model.PropertyType.BUILDING -> "🏢"
    com.proestate.app.domain.model.PropertyType.VILLA -> "🏡"
    com.proestate.app.domain.model.PropertyType.COMPOUND -> "🏘️"
    com.proestate.app.domain.model.PropertyType.COMMERCIAL_TOWER -> "🏙️"
    com.proestate.app.domain.model.PropertyType.WAREHOUSE -> "🏭"
}

private fun unitTypeEmoji(type: com.proestate.app.domain.model.UnitType): String = when (type) {
    com.proestate.app.domain.model.UnitType.RESIDENTIAL -> "🏠"
    com.proestate.app.domain.model.UnitType.COMMERCIAL -> "🏪"
}