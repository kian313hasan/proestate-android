package com.proestate.app.ui.screens.leases

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.Tenant
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ErrorView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.ltrIsolate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantsScreen(
    orgId: String,
    viewModel: LeaseViewModel,
    userRole: UserRole? = null,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var tenantToEdit by remember { mutableStateOf<Tenant?>(null) }
    var showAddTenantDialog by remember { mutableStateOf(false) }
    val canManageTenants = RolePermissions.canManageTenants(userRole)

    LaunchedEffect(orgId) {
        viewModel.loadLeaseData(orgId)
    }

    tenantToEdit?.let { tenant ->
        EditTenantDialog(
            tenant = tenant,
            isSubmitting = uiState.isSubmittingTenant,
            backendError = uiState.errorMessage,
            onDismiss = {
                viewModel.clearMessages()
                tenantToEdit = null
            },
            onConfirm = { fullName, phone, nationalId ->
                viewModel.updateTenant(orgId, tenant.id, fullName, phone, nationalId) { success ->
                    if (success) tenantToEdit = null
                }
            }
        )
    }

    if (showAddTenantDialog) {
        AddTenantDialog(
            isSubmitting = uiState.isSubmittingTenant,
            backendError = uiState.errorMessage,
            onDismiss = {
                viewModel.clearMessages()
                showAddTenantDialog = false
            },
            onConfirm = { fullName, phone, nationalId ->
                viewModel.createTenant(orgId, fullName, phone, nationalId) { success ->
                    if (success) showAddTenantDialog = false
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            ProEstateTopBar(
                title = stringResource(id = R.string.tenants_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (canManageTenants) {
                        Button(onClick = {
                            viewModel.clearMessages()
                            showAddTenantDialog = true
                        }) {
                            Text(stringResource(id = R.string.add_tenant))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val errorText = uiState.errorMessage
        val successText = uiState.successMessage
        when {
            uiState.isLoading && uiState.tenants.isEmpty() -> LoadingView(
                modifier = Modifier.padding(innerPadding)
            )
            errorText != null && uiState.tenants.isEmpty() -> ErrorView(
                message = errorText.asString(),
                onRetry = { viewModel.loadLeaseData(orgId) },
                modifier = Modifier.padding(innerPadding)
            )
            uiState.tenants.isEmpty() -> EmptyView(
                title = stringResource(id = R.string.tenants_empty),
                subtitle = stringResource(id = R.string.tenants_empty_sub),
                emoji = "👥",
                modifier = Modifier.padding(innerPadding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "top_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(8.dp)) }
                    if (successText != null) {
                        item(key = "success_banner", contentType = "message") { InlineMessageCard(text = successText.asString(), isError = false) }
                    }
                    if (errorText != null && tenantToEdit == null && !showAddTenantDialog) {
                        item(key = "error_banner", contentType = "message") { InlineMessageCard(text = errorText.asString(), isError = true) }
                    }
                    items(
                        items = uiState.tenants,
                        key = { it.id },
                        contentType = { "tenant" }
                    ) { tenant ->
                        TenantCard(
                            tenant = tenant,
                            onEditClick = if (canManageTenants) {
                                {
                                    viewModel.clearMessages()
                                    tenantToEdit = tenant
                                }
                            } else null
                        )
                    }
                    item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TenantCard(
    tenant: Tenant,
    onEditClick: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tenant.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (onEditClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(onClick = onEditClick) {
                        Text(text = stringResource(id = R.string.edit))
                    }
                }
            }
            if (tenant.phone.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📞 ${ltrIsolate(tenant.phone)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (tenant.email.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "✉️ ${ltrIsolate(tenant.email)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (tenant.nationalId.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "🪪 ${ltrIsolate(tenant.nationalId)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EditTenantDialog(
    tenant: Tenant,
    onDismiss: () -> Unit,
    onConfirm: (fullName: String, phone: String, nationalId: String) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var fullName by remember(tenant.id) { mutableStateOf(tenant.fullName) }
    var phone by remember(tenant.id) { mutableStateOf(tenant.phone) }
    var nationalId by remember(tenant.id) { mutableStateOf(tenant.nationalId) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (!isSubmitting && fullName.isNotBlank() && phone.isNotBlank()) {
            onConfirm(fullName.trim(), phone.trim(), nationalId.trim())
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(id = R.string.edit_tenant_title_fmt, tenant.fullName),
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
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = stringResource(id = R.string.tenant_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(id = R.string.tenant_phone),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it },
                    label = stringResource(id = R.string.national_id),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting && fullName.isNotBlank() && phone.isNotBlank(),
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
fun AddTenantDialog(
    onDismiss: () -> Unit,
    onConfirm: (fullName: String, phone: String, nationalId: String) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (!isSubmitting && fullName.isNotBlank() && phone.isNotBlank()) {
            onConfirm(fullName.trim(), phone.trim(), nationalId.trim())
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(id = R.string.add_tenant)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = stringResource(id = R.string.tenant_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(id = R.string.tenant_phone),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it },
                    label = stringResource(id = R.string.national_id),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting && fullName.isNotBlank() && phone.isNotBlank(),
                onClick = { submit() }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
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