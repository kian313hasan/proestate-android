package com.proestate.app.ui.screens.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.MaintenancePriority
import com.proestate.app.domain.model.MaintenanceRequest
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.UnitItem
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.MaintenanceStatusBadge
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.components.maintenancePriorityLabel
import com.proestate.app.ui.components.maintenanceStatusLabel
import com.proestate.app.ui.components.priorityEmoji

@Composable
fun MaintenanceScreen(
    orgId: String,
    viewModel: MaintenanceViewModel,
    userRole: UserRole? = null,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    val canCreateRequest = RolePermissions.canCreateMaintenanceRequest(userRole)
    val canUpdateStatus = RolePermissions.canUpdateMaintenanceStatus(userRole)

    LaunchedEffect(orgId) {
        viewModel.loadRequests(orgId)
        viewModel.loadUnits(orgId)
    }

    Scaffold(
        contentWindowInsets = if (onNavigateBack != null) WindowInsets.statusBars else WindowInsets(0),
        topBar = {
            if (onNavigateBack != null) {
                ProEstateTopBar(
                    title = stringResource(id = R.string.maintenance_title),
                    onNavigateBack = onNavigateBack
                )
            }
        },
        floatingActionButton = {
            if (canCreateRequest) {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.clearError()
                        showAddDialog = true
                    },
                    text = { Text(stringResource(id = R.string.add_maintenance_request)) },
                    icon = { Icon(imageVector = Icons.Outlined.Build, contentDescription = null) }
                )
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (onNavigateBack == null) {
                Text(
                    text = stringResource(id = R.string.maintenance_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "status_all", contentType = "filter_chip") {
                    FilterChip(
                        selected = uiState.selectedStatus == null,
                        onClick = { viewModel.filterByStatus(null) },
                        label = { Text(stringResource(id = R.string.filter_all)) }
                    )
                }
                items(
                    items = MaintenanceStatus.entries,
                    key = { it.name },
                    contentType = { "filter_chip" }
                ) { status ->
                    FilterChip(
                        selected = uiState.selectedStatus == status,
                        onClick = { viewModel.filterByStatus(status) },
                        label = { Text(maintenanceStatusLabel(status)) }
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "priority_all", contentType = "filter_chip") {
                    FilterChip(
                        selected = uiState.selectedPriority == null,
                        onClick = { viewModel.filterByPriority(null) },
                        label = { Text(stringResource(id = R.string.filter_all)) }
                    )
                }
                items(
                    items = MaintenancePriority.entries,
                    key = { it.name },
                    contentType = { "filter_chip" }
                ) { priority ->
                    FilterChip(
                        selected = uiState.selectedPriority == priority,
                        onClick = { viewModel.filterByPriority(priority) },
                        label = { Text("${priorityEmoji(priority)} ${maintenancePriorityLabel(priority)}") }
                    )
                }
            }

            if (!showAddDialog) {
                uiState.errorMessage?.let { err ->
                    InlineMessageCard(
                        text = err.asString(),
                        isError = true,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading && uiState.requests.isEmpty() -> {
                        LoadingView()
                    }
                    uiState.filteredRequests.isEmpty() -> {
                        EmptyView(
                            title = stringResource(id = R.string.no_maintenance_requests),
                            emoji = "🔧"
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.filteredRequests,
                                key = { it.id },
                                contentType = { "maintenance_request" }
                            ) { request ->
                                MaintenanceCard(
                                    request = request,
                                    isUpdating = uiState.isUpdating,
                                    canUpdateStatus = canUpdateStatus,
                                    onMarkInProgress = {
                                        viewModel.updateMaintenanceStatus(
                                            requestId = request.id,
                                            newStatus = MaintenanceStatus.IN_PROGRESS
                                        )
                                    },
                                    onMarkResolved = {
                                        viewModel.updateMaintenanceStatus(
                                            requestId = request.id,
                                            newStatus = MaintenanceStatus.RESOLVED
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMaintenanceRequestDialog(
            units = uiState.units,
            onDismiss = {
                viewModel.clearError()
                showAddDialog = false
            },
            onConfirm = { unitId, tenantId, title, description, priority ->
                viewModel.createRequest(
                    unitId = unitId,
                    tenantId = tenantId,
                    title = title,
                    description = description,
                    priority = priority,
                    onSuccess = { showAddDialog = false }
                )
            },
            isCreating = uiState.isCreating,
            backendError = uiState.errorMessage
        )
    }
}

@Composable
fun AddMaintenanceRequestDialog(
    units: List<UnitItem>,
    onDismiss: () -> Unit,
    onConfirm: (unitId: String, tenantId: String?, title: String, description: String, priority: MaintenancePriority) -> Unit,
    isCreating: Boolean,
    backendError: UiText? = null
) {
    var selectedUnitId by remember(units) { mutableStateOf(units.firstOrNull()?.id ?: "") }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(MaintenancePriority.MEDIUM) }
    var priorityDropdownExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val selectedUnit = units.find { it.id == selectedUnitId }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = { Text(stringResource(id = R.string.add_maintenance_request)) },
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
                Text(
                    text = stringResource(id = R.string.select_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (units.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.no_units_available),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { unitDropdownExpanded = true },
                            enabled = !isCreating,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedUnit?.let {
                                    stringResource(id = R.string.property_unit_fmt, it.propertyName, ltrIsolate(it.unitNumber))
                                } ?: stringResource(id = R.string.select_unit),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false }
                        ) {
                            units.forEach { u ->
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(id = R.string.property_unit_fmt, u.propertyName, ltrIsolate(u.unitNumber)))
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

                ProEstateTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(id = R.string.request_title_label),
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )

                ProEstateTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(id = R.string.problem_description),
                    enabled = !isCreating,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.priority_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Box {
                        OutlinedButton(
                            onClick = { priorityDropdownExpanded = true },
                            enabled = !isCreating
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
                                    onClick = {
                                        selectedPriority = p
                                        priorityDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedUnitId.isNotBlank() && title.isNotBlank() && !isCreating,
                onClick = {
                    onConfirm(selectedUnitId, null, title.trim(), description.trim(), selectedPriority)
                }
            ) {
                if (isCreating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(id = R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isCreating,
                onClick = onDismiss
            ) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun MaintenanceCard(
    request: MaintenanceRequest,
    isUpdating: Boolean = false,
    canUpdateStatus: Boolean = true,
    onMarkInProgress: () -> Unit = {},
    onMarkResolved: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = priorityEmoji(request.priority))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                MaintenanceStatusBadge(status = request.status)
            }

            Spacer(modifier = Modifier.padding(top = 8.dp))

            if (request.propertyName.isNotEmpty() || request.unitNumber.isNotEmpty()) {
                val location = when {
                    request.propertyName.isNotEmpty() && request.unitNumber.isNotEmpty() ->
                        stringResource(id = R.string.property_unit_fmt, request.propertyName, ltrIsolate(request.unitNumber))
                    request.propertyName.isNotEmpty() -> request.propertyName
                    else -> stringResource(id = R.string.unit_label_fmt, ltrIsolate(request.unitNumber))
                }
                Text(
                    text = location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.padding(top = 4.dp))
            }

            if (request.description.isNotBlank()) {
                Text(
                    text = request.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.padding(top = 4.dp))
            }

            if (!request.tenantName.isNullOrBlank()) {
                Text(
                    text = stringResource(id = R.string.tenant_value_fmt, request.tenantName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.padding(top = 4.dp))
            }

            Text(
                text = stringResource(
                    id = R.string.date_value_fmt,
                    ltrIsolate(DateFormatter.formatInstantDate(request.createdAt))
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (canUpdateStatus && request.status != MaintenanceStatus.RESOLVED && request.status != MaintenanceStatus.CLOSED) {
                Spacer(modifier = Modifier.padding(top = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (request.status == MaintenanceStatus.OPEN) {
                        Button(
                            onClick = onMarkInProgress,
                            enabled = !isUpdating,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Text(
                                text = stringResource(id = R.string.mark_in_progress),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (request.status == MaintenanceStatus.OPEN || request.status == MaintenanceStatus.IN_PROGRESS) {
                        Button(
                            onClick = onMarkResolved,
                            enabled = !isUpdating,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = stringResource(id = R.string.mark_resolved),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}