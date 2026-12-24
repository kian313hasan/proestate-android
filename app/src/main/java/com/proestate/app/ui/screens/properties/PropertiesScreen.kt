package com.proestate.app.ui.screens.properties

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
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
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.Owner
import com.proestate.app.domain.model.Property
import com.proestate.app.domain.model.PropertyType
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.domain.model.UnitType
import com.proestate.app.domain.model.UserRole
import com.proestate.app.domain.validation.FinancialValidator
import com.proestate.app.domain.validation.NumericParseResult
import com.proestate.app.ui.components.BackArrowIcon
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.LabeledInfo
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.PropertyCard
import com.proestate.app.ui.components.UnitCard
import com.proestate.app.ui.components.formatEditableDecimal
import com.proestate.app.ui.components.formatEditableDouble
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.components.maintenancePriorityLabel
import com.proestate.app.ui.components.priorityEmoji
import com.proestate.app.ui.components.propertyTypeLabel
import com.proestate.app.ui.components.unitTypeLabel
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PropertiesScreen(
    orgId: String,
    currencyCode: String,
    uiState: PropertyUiState,
    onLoadData: () -> Unit,
    onSelectProperty: (Property?) -> Unit,
    onCreateProperty: (name: String, type: PropertyType, city: String, address: String, ownerId: String?, ownerName: String, ownerPhone: String, onSuccess: () -> Unit) -> Unit,
    onCreateUnit: (propertyId: String, unitNumber: String, unitType: UnitType, floor: Int, beds: Int, baths: Int, area: Double, rent: BigDecimal, onSuccess: () -> Unit) -> Unit,
    onToggleUnitStatus: (propertyId: String, unitId: String, status: UnitOperationalStatus) -> Unit,
    onUpdateProperty: (propertyId: String, name: String, type: PropertyType, address: String, city: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateUnit: (propertyId: String, unitId: String, unitNumber: String, unitType: UnitType, floor: Int, beds: Int, baths: Int, area: Double, rent: BigDecimal, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onOpenOwners: () -> Unit = {},
    autoOpenAddPropertyDialog: Boolean = false,
    onAddPropertyDialogConsumed: () -> Unit = {},
    userRole: UserRole? = null,
    propertyViewModel: PropertyViewModel,
    modifier: Modifier = Modifier
) {
    var showAddPropertyDialog by remember { mutableStateOf(false) }
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var propertyToEdit by remember { mutableStateOf<Property?>(null) }
    var unitToEdit by remember { mutableStateOf<UnitItem?>(null) }
    var showMaintenanceRequestDialog by remember { mutableStateOf(false) }
    var pendingUnitForMaintenance by remember { mutableStateOf<UnitItem?>(null) }

    LaunchedEffect(orgId) {
        onLoadData()
    }

    val canCreateProperty = RolePermissions.canCreateProperty(userRole)
    val canUpdateProperty = RolePermissions.canUpdateProperty(userRole)
    val canCreateUnit = RolePermissions.canCreateUnit(userRole)
    val canUpdateUnit = RolePermissions.canUpdateUnit(userRole)
    val canToggleUnitStatus = RolePermissions.canToggleUnitStatus(userRole)

    val anyDialogOpen = showAddPropertyDialog ||
        showAddUnitDialog ||
        propertyToEdit != null ||
        unitToEdit != null ||
        (showMaintenanceRequestDialog && pendingUnitForMaintenance != null)

    LaunchedEffect(autoOpenAddPropertyDialog, canCreateProperty) {
        if (autoOpenAddPropertyDialog) {
            if (canCreateProperty) {
                propertyViewModel.clearMessages()
                onSelectProperty(null)
                showAddPropertyDialog = true
            }
            onAddPropertyDialogConsumed()
        }
    }

    val selected = uiState.selectedProperty

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        uiState.successMessage?.let { msg ->
            InlineMessageCard(text = msg.asString(), isError = false)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (!anyDialogOpen) {
            uiState.errorMessage?.let { err ->
                InlineMessageCard(text = err.asString(), isError = true)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (selected == null) {
            // ───────────── قائمة العقارات ─────────────
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(id = R.string.properties_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(
                        id = R.string.properties_count_fmt,
                        CurrencyFormatter.formatInt(uiState.properties.size)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(onClick = onOpenOwners) {
                        Text(text = stringResource(id = R.string.owners_title))
                    }
                    if (canCreateProperty) {
                        Button(onClick = {
                            propertyViewModel.clearMessages()
                            showAddPropertyDialog = true
                        }) {
                            Text(text = stringResource(id = R.string.add_property))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading && uiState.properties.isEmpty()) {
                LoadingView()
            } else if (uiState.properties.isEmpty()) {
                EmptyView(
                    title = stringResource(id = R.string.no_properties_found),
                    subtitle = stringResource(id = R.string.no_properties_hint),
                    emoji = "🏢"
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(
                        items = uiState.properties,
                        key = { it.id },
                        contentType = { "property" }
                    ) { prop ->
                        PropertyCard(
                            property = prop,
                            onClick = {
                                propertyViewModel.clearMessages()
                                onSelectProperty(prop)
                            },
                            onEditClick = if (canUpdateProperty) {
                                {
                                    propertyViewModel.clearMessages()
                                    propertyToEdit = prop
                                }
                            } else null,
                            userRole = userRole
                        )
                    }
                }
            }
        } else {
            // ───────────── تفاصيل العقار ووحداته ─────────────
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = {
                    propertyViewModel.clearMessages()
                    onSelectProperty(null)
                }) {
                    BackArrowIcon(modifier = Modifier.padding(end = 4.dp))
                    Text(text = stringResource(id = R.string.back_to_properties))
                }
                if (canCreateUnit) {
                    Button(onClick = {
                        propertyViewModel.clearMessages()
                        showAddUnitDialog = true
                    }) {
                        Text(text = stringResource(id = R.string.add_unit))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "property_summary", contentType = "summary") {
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
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selected.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = propertyTypeLabel(selected.propertyType),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (canUpdateProperty) {
                                    TextButton(onClick = {
                                        propertyViewModel.clearMessages()
                                        propertyToEdit = selected
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(id = R.string.edit))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LabeledInfo(
                                    label = stringResource(id = R.string.owner_label),
                                    value = selected.ownerName.ifBlank { "—" },
                                    modifier = Modifier.weight(1f)
                                )
                                LabeledInfo(
                                    label = stringResource(id = R.string.property_city),
                                    value = selected.city.ifBlank { "—" },
                                    modifier = Modifier.weight(1f)
                                )
                                LabeledInfo(
                                    label = stringResource(id = R.string.units_count),
                                    value = CurrencyFormatter.formatInt(uiState.units.size)
                                )
                            }
                            if (selected.address.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "📍 ${selected.address}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalContentColor.current.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                item(key = "units_header", contentType = "header") {
                    Text(
                        text = "${stringResource(id = R.string.units_title)} (${CurrencyFormatter.formatInt(uiState.units.size)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                when {
                    uiState.isUnitsLoading && uiState.units.isEmpty() -> {
                        item(key = "units_loading", contentType = "loading") {
                            LoadingView(modifier = Modifier.padding(vertical = 32.dp))
                        }
                    }
                    uiState.units.isEmpty() -> {
                        item(key = "units_empty", contentType = "empty") {
                            EmptyView(
                                title = stringResource(id = R.string.no_units_found),
                                subtitle = stringResource(id = R.string.no_units_hint),
                                emoji = "🚪",
                                modifier = Modifier.padding(vertical = 32.dp)
                            )
                        }
                    }
                    else -> {
                        items(
                            items = uiState.units,
                            key = { it.id },
                            contentType = { "unit" }
                        ) { unit ->
                            UnitCard(
                                unit = unit,
                                currencyCode = currencyCode,
                                onClick = null,
                                onEditClick = if (canUpdateUnit) {
                                    {
                                        propertyViewModel.clearMessages()
                                        unitToEdit = unit
                                    }
                                } else null,
                                onToggleMaintenance = if (canToggleUnitStatus) { nextStatus ->
                                    when (nextStatus) {
                                        UnitOperationalStatus.UNDER_MAINTENANCE -> {
                                            propertyViewModel.clearMessages()
                                            showMaintenanceRequestDialog = true
                                            pendingUnitForMaintenance = unit
                                        }
                                        UnitOperationalStatus.AVAILABLE -> {
                                            propertyViewModel.resolveMaintenanceRequestsForUnit(
                                                orgId = orgId,
                                                unitId = unit.id
                                            ) {
                                                onToggleUnitStatus(selected.id, unit.id, nextStatus)
                                            }
                                        }
                                    }
                                } else null,
                                userRole = userRole
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddPropertyDialog) {
        AddPropertyDialog(
            owners = uiState.owners,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                propertyViewModel.clearMessages()
                showAddPropertyDialog = false
            },
            onConfirm = { name, type, city, address, ownerId, ownerName, ownerPhone ->
                onCreateProperty(name, type, city, address, ownerId, ownerName, ownerPhone) {
                    showAddPropertyDialog = false
                }
            }
        )
    }

    propertyToEdit?.let { prop ->
        EditPropertyDialog(
            property = prop,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                propertyViewModel.clearMessages()
                propertyToEdit = null
            },
            onConfirm = { name, type, city, address ->
                onUpdateProperty(prop.id, name, type, address, city) {
                    propertyToEdit = null
                }
            }
        )
    }

    if (showAddUnitDialog && selected != null) {
        AddUnitDialog(
            currency = currencyCode,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                propertyViewModel.clearMessages()
                showAddUnitDialog = false
            },
            onConfirm = { unitNum, unitType, floor, beds, baths, area, rent ->
                onCreateUnit(selected.id, unitNum, unitType, floor, beds, baths, area, rent) {
                    showAddUnitDialog = false
                }
            }
        )
    }

    unitToEdit?.let { unit ->
        EditUnitDialog(
            unit = unit,
            currency = currencyCode,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                propertyViewModel.clearMessages()
                unitToEdit = null
            },
            onConfirm = { unitNum, unitType, floor, beds, baths, area, rent ->
                onUpdateUnit(unit.propertyId, unit.id, unitNum, unitType, floor, beds, baths, area, rent) {
                    unitToEdit = null
                }
            }
        )
    }

    val pendingUnit = pendingUnitForMaintenance
    if (showMaintenanceRequestDialog && pendingUnit != null) {
        MaintenanceRequestDialog(
            unit = pendingUnit,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                propertyViewModel.clearMessages()
                showMaintenanceRequestDialog = false
                pendingUnitForMaintenance = null
            },
            onCreateRequest = { title, description, priority ->
                propertyViewModel.createMaintenanceRequestForUnit(
                    orgId = orgId,
                    unitId = pendingUnit.id,
                    title = title,
                    description = description,
                    priority = priority
                ) {
                    selected?.let { prop ->
                        onToggleUnitStatus(prop.id, pendingUnit.id, UnitOperationalStatus.UNDER_MAINTENANCE)
                    }
                    showMaintenanceRequestDialog = false
                    pendingUnitForMaintenance = null
                }
            },
            onSkip = {
                selected?.let { prop ->
                    onToggleUnitStatus(prop.id, pendingUnit.id, UnitOperationalStatus.UNDER_MAINTENANCE)
                }
                propertyViewModel.clearMessages()
                showMaintenanceRequestDialog = false
                pendingUnitForMaintenance = null
            }
        )
    }
}

// ───────────── حوارات العقار ─────────────

@Composable
fun EditPropertyDialog(
    property: Property,
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: PropertyType, city: String, address: String) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var name by remember(property.id) { mutableStateOf(property.name) }
    var selectedType by remember(property.id) { mutableStateOf(property.propertyType) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var city by remember(property.id) { mutableStateOf(property.city) }
    var address by remember(property.id) { mutableStateOf(property.address) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (!isSubmitting && name.isNotBlank()) {
            onConfirm(name, selectedType, city, address)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(id = R.string.edit_property_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(id = R.string.property_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.property_type), style = MaterialTheme.typography.bodyMedium)
                    Box {
                        OutlinedButton(
                            onClick = { typeDropdownExpanded = true },
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = propertyTypeLabel(selectedType),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = typeDropdownExpanded,
                            onDismissRequest = { typeDropdownExpanded = false }
                        ) {
                            PropertyType.entries.forEach { pType ->
                                DropdownMenuItem(
                                    text = { Text(text = propertyTypeLabel(pType)) },
                                    onClick = { selectedType = pType; typeDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = stringResource(id = R.string.property_city),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = stringResource(id = R.string.property_address),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting && name.isNotBlank(),
                onClick = { submit() }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(id = R.string.save_changes))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun AddPropertyDialog(
    owners: List<Owner>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: PropertyType, city: String, address: String, ownerId: String?, ownerName: String, ownerPhone: String) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(PropertyType.BUILDING) }
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var isNewOwner by remember { mutableStateOf(owners.isEmpty()) }
    var selectedOwnerId by remember { mutableStateOf(owners.firstOrNull()?.id) }
    var ownerDropdownExpanded by remember { mutableStateOf(false) }
    var newOwnerName by remember { mutableStateOf("") }
    var newOwnerPhone by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val canSubmit = !isSubmitting && name.isNotBlank() && city.isNotBlank() &&
        (if (isNewOwner) newOwnerName.isNotBlank() else selectedOwnerId != null)

    fun submit() {
        focusManager.clearFocus()
        if (canSubmit) {
            onConfirm(
                name, selectedType, city, address,
                if (isNewOwner) null else selectedOwnerId,
                if (isNewOwner) newOwnerName else "",
                if (isNewOwner) newOwnerPhone else ""
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(text = stringResource(id = R.string.add_property)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(id = R.string.property_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.property_type), style = MaterialTheme.typography.bodyMedium)
                    Box {
                        OutlinedButton(
                            onClick = { typeDropdownExpanded = true },
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = propertyTypeLabel(selectedType),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = typeDropdownExpanded,
                            onDismissRequest = { typeDropdownExpanded = false }
                        ) {
                            PropertyType.entries.forEach { pType ->
                                DropdownMenuItem(
                                    text = { Text(text = propertyTypeLabel(pType)) },
                                    onClick = { selectedType = pType; typeDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = stringResource(id = R.string.property_city),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = stringResource(id = R.string.property_address),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = if (isNewOwner) ImeAction.Next else ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        onDone = { focusManager.clearFocus() }
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.owner_label), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = stringResource(
                            id = if (isNewOwner) R.string.create_new_owner else R.string.select_existing_owner
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!isNewOwner) {
                    Box {
                        OutlinedButton(
                            onClick = { ownerDropdownExpanded = true },
                            enabled = !isSubmitting,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = owners.find { it.id == selectedOwnerId }?.fullName
                                    ?: stringResource(id = R.string.select_existing_owner),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = ownerDropdownExpanded,
                            onDismissRequest = { ownerDropdownExpanded = false }
                        ) {
                            owners.forEach { owner ->
                                DropdownMenuItem(
                                    text = { Text(owner.fullName) },
                                    onClick = { selectedOwnerId = owner.id; ownerDropdownExpanded = false }
                                )
                            }
                        }
                    }
                } else {
                    ProEstateTextField(
                        value = newOwnerName,
                        onValueChange = { newOwnerName = it },
                        label = stringResource(id = R.string.owner_name),
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ProEstateTextField(
                        value = newOwnerPhone,
                        onValueChange = { newOwnerPhone = it },
                        label = stringResource(id = R.string.owner_phone),
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() })
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (owners.isNotEmpty()) {
                        TextButton(
                            onClick = { isNewOwner = false },
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(id = R.string.select_existing_owner))
                        }
                    }
                    TextButton(
                        onClick = { isNewOwner = true },
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = stringResource(id = R.string.create_new_owner))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                onClick = { submit() }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(id = R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun AddUnitDialog(
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (unitNumber: String, unitType: UnitType, floor: Int, beds: Int, baths: Int, area: Double, rent: BigDecimal) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var unitNumber by remember { mutableStateOf("") }
    var selectedUnitType by remember { mutableStateOf(UnitType.RESIDENTIAL) }
    var unitTypeDropdownExpanded by remember { mutableStateOf(false) }
    var floorText by remember { mutableStateOf("1") }
    var bedsText by remember { mutableStateOf("1") }
    var bathsText by remember { mutableStateOf("1") }
    var areaText by remember { mutableStateOf("") }
    var rentText by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (isSubmitting || unitNumber.isBlank() || rentText.isBlank()) return
        val floor = floorText.trim().toIntOrNull() ?: 0
        val beds = bedsText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val baths = bathsText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val areaResult = FinancialValidator.parseUnitAreaInput(areaText)
        val rentResult = FinancialValidator.parseMonetaryInput(rentText)
        when {
            areaResult is NumericParseResult.Invalid -> errorRes = areaResult.errorRes
            rentResult is NumericParseResult.Invalid -> errorRes = rentResult.errorRes
            areaResult is NumericParseResult.Valid && rentResult is NumericParseResult.Valid ->
                onConfirm(unitNumber, selectedUnitType, floor, beds, baths, areaResult.value.toDouble(), rentResult.value)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(id = R.string.add_unit)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = unitNumber,
                    onValueChange = { unitNumber = it },
                    label = stringResource(id = R.string.unit_number),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.unit_type), style = MaterialTheme.typography.bodyMedium)
                    Box {
                        OutlinedButton(
                            onClick = { unitTypeDropdownExpanded = true },
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = unitTypeLabel(selectedUnitType),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = unitTypeDropdownExpanded,
                            onDismissRequest = { unitTypeDropdownExpanded = false }
                        ) {
                            UnitType.entries.forEach { uType ->
                                DropdownMenuItem(
                                    text = { Text(text = unitTypeLabel(uType)) },
                                    onClick = { selectedUnitType = uType; unitTypeDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProEstateTextField(
                        value = floorText,
                        onValueChange = { floorText = it },
                        label = stringResource(id = R.string.floor_number),
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    ProEstateTextField(
                        value = bedsText,
                        onValueChange = { bedsText = it },
                        label = stringResource(id = R.string.bedrooms),
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = bathsText,
                    onValueChange = { bathsText = it },
                    label = stringResource(id = R.string.bathrooms),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = areaText,
                    onValueChange = { areaText = it; errorRes = null },
                    label = stringResource(id = R.string.area_sqm),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = rentText,
                    onValueChange = { rentText = it; errorRes = null },
                    label = stringResource(id = R.string.default_rent) + " ($currency)",
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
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
                enabled = !isSubmitting && unitNumber.isNotBlank() && rentText.isNotBlank(),
                onClick = { submit() }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(id = R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun EditUnitDialog(
    unit: UnitItem,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (unitNumber: String, unitType: UnitType, floor: Int, beds: Int, baths: Int, area: Double, rent: BigDecimal) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var unitNumber by remember(unit.id) { mutableStateOf(unit.unitNumber) }
    var selectedUnitType by remember(unit.id) { mutableStateOf(unit.unitType) }
    var unitTypeDropdownExpanded by remember { mutableStateOf(false) }
    var floorText by remember(unit.id) { mutableStateOf(unit.floorNumber.toString()) }
    var bedsText by remember(unit.id) { mutableStateOf(unit.bedrooms.toString()) }
    var bathsText by remember(unit.id) { mutableStateOf(unit.bathrooms.toString()) }
    var areaText by remember(unit.id) { mutableStateOf(formatEditableDouble(unit.areaSqm)) }
    var rentText by remember(unit.id) { mutableStateOf(formatEditableDecimal(unit.defaultRentAmount)) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (isSubmitting || unitNumber.isBlank() || rentText.isBlank()) return
        val floor = floorText.trim().toIntOrNull() ?: 0
        val beds = bedsText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val baths = bathsText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val areaResult = FinancialValidator.parseUnitAreaInput(areaText)
        val rentResult = FinancialValidator.parseMonetaryInput(rentText)
        when {
            areaResult is NumericParseResult.Invalid -> errorRes = areaResult.errorRes
            rentResult is NumericParseResult.Invalid -> errorRes = rentResult.errorRes
            areaResult is NumericParseResult.Valid && rentResult is NumericParseResult.Valid ->
                onConfirm(unitNumber, selectedUnitType, floor, beds, baths, areaResult.value.toDouble(), rentResult.value)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(id = R.string.edit_unit_title_fmt, ltrIsolate(unit.unitNumber)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = unitNumber,
                    onValueChange = { unitNumber = it },
                    label = stringResource(id = R.string.unit_number),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.unit_type), style = MaterialTheme.typography.bodyMedium)
                    Box {
                        OutlinedButton(
                            onClick = { unitTypeDropdownExpanded = true },
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = unitTypeLabel(selectedUnitType),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = unitTypeDropdownExpanded,
                            onDismissRequest = { unitTypeDropdownExpanded = false }
                        ) {
                            UnitType.entries.forEach { uType ->
                                DropdownMenuItem(
                                    text = { Text(text = unitTypeLabel(uType)) },
                                    onClick = { selectedUnitType = uType; unitTypeDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProEstateTextField(
                        value = floorText,
                        onValueChange = { floorText = it },
                        label = stringResource(id = R.string.floor_number),
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    ProEstateTextField(
                        value = bedsText,
                        onValueChange = { bedsText = it },
                        label = stringResource(id = R.string.bedrooms),
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = bathsText,
                    onValueChange = { bathsText = it },
                    label = stringResource(id = R.string.bathrooms),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = areaText,
                    onValueChange = { areaText = it; errorRes = null },
                    label = stringResource(id = R.string.area_sqm),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = rentText,
                    onValueChange = { rentText = it; errorRes = null },
                    label = stringResource(id = R.string.default_rent) + " ($currency)",
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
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
                enabled = !isSubmitting && unitNumber.isNotBlank() && rentText.isNotBlank(),
                onClick = { submit() }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(id = R.string.save_changes))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun MaintenanceRequestDialog(
    unit: UnitItem,
    onDismiss: () -> Unit,
    onCreateRequest: (title: String, description: String, priority: MaintenancePriority) -> Unit,
    onSkip: () -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(MaintenancePriority.MEDIUM) }
    var priorityDropdownExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(id = R.string.add_maintenance_request)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = stringResource(id = R.string.maint_request_for_unit_fmt, unit.propertyName, ltrIsolate(unit.unitNumber)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(id = R.string.request_title_label),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(id = R.string.problem_description),
                    enabled = !isSubmitting,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(id = R.string.priority_label), style = MaterialTheme.typography.bodyMedium)
                    Box {
                        OutlinedButton(
                            onClick = { priorityDropdownExpanded = true },
                            enabled = !isSubmitting
                        ) {
                            Text(
                                text = "${priorityEmoji(selectedPriority)} ${maintenancePriorityLabel(selectedPriority)}",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = priorityDropdownExpanded,
                            onDismissRequest = { priorityDropdownExpanded = false }
                        ) {
                            MaintenancePriority.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${priorityEmoji(p)} ${maintenancePriorityLabel(p)}") },
                                    onClick = { selectedPriority = p; priorityDropdownExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && title.isNotBlank(),
                onClick = { onCreateRequest(title.trim(), description.trim(), selectedPriority) }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(id = R.string.create_request))
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                    Text(stringResource(id = R.string.cancel))
                }
                OutlinedButton(enabled = !isSubmitting, onClick = onSkip) {
                    Text(stringResource(id = R.string.skip))
                }
            }
        }
    )
}