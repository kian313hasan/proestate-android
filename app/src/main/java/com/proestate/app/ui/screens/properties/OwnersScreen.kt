package com.proestate.app.ui.screens.properties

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
import com.proestate.app.domain.model.Owner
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
fun OwnersScreen(
    orgId: String,
    viewModel: PropertyViewModel,
    userRole: UserRole? = null,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var ownerToEdit by remember { mutableStateOf<Owner?>(null) }
    var showAddOwnerDialog by remember { mutableStateOf(false) }
    val canManageOwners = RolePermissions.canManageOwners(userRole)

    LaunchedEffect(orgId) {
        viewModel.loadData(orgId)
    }

    ownerToEdit?.let { owner ->
        EditOwnerDialog(
            owner = owner,
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                viewModel.clearMessages()
                ownerToEdit = null
            },
            onConfirm = { fullName, phone, nationalId ->
                viewModel.updateOwner(orgId, owner.id, fullName, phone, nationalId) { success ->
                    if (success) ownerToEdit = null
                }
            }
        )
    }

    if (showAddOwnerDialog) {
        AddOwnerDialog(
            isSubmitting = uiState.isSubmitting,
            backendError = uiState.errorMessage,
            onDismiss = {
                viewModel.clearMessages()
                showAddOwnerDialog = false
            },
            onConfirm = { fullName, phone, nationalId ->
                viewModel.createOwner(orgId, fullName, phone, nationalId) { success ->
                    if (success) showAddOwnerDialog = false
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            ProEstateTopBar(
                title = stringResource(id = R.string.owners_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (canManageOwners) {
                        Button(onClick = {
                            viewModel.clearMessages()
                            showAddOwnerDialog = true
                        }) {
                            Text(stringResource(id = R.string.add_owner))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val errorText = uiState.errorMessage
        val successText = uiState.successMessage
        when {
            uiState.isLoading && uiState.owners.isEmpty() -> LoadingView(
                modifier = Modifier.padding(innerPadding)
            )
            errorText != null && uiState.owners.isEmpty() -> ErrorView(
                message = errorText.asString(),
                onRetry = { viewModel.loadData(orgId) },
                modifier = Modifier.padding(innerPadding)
            )
            uiState.owners.isEmpty() -> EmptyView(
                title = stringResource(id = R.string.owners_empty),
                subtitle = stringResource(id = R.string.owners_empty_sub),
                emoji = "🏠",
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
                    if (errorText != null && ownerToEdit == null && !showAddOwnerDialog) {
                        item(key = "error_banner", contentType = "message") { InlineMessageCard(text = errorText.asString(), isError = true) }
                    }
                    items(
                        items = uiState.owners,
                        key = { it.id },
                        contentType = { "owner" }
                    ) { owner ->
                        OwnerCard(
                            owner = owner,
                            onEditClick = if (canManageOwners) {
                                {
                                    viewModel.clearMessages()
                                    ownerToEdit = owner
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
private fun OwnerCard(
    owner: Owner,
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
                    text = owner.fullName,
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
            if (owner.phone.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📞 ${ltrIsolate(owner.phone)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (owner.email.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "✉️ ${ltrIsolate(owner.email)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (owner.nationalId.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "🪪 ${ltrIsolate(owner.nationalId)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EditOwnerDialog(
    owner: Owner,
    onDismiss: () -> Unit,
    onConfirm: (fullName: String, phone: String, nationalId: String) -> Unit,
    isSubmitting: Boolean = false,
    backendError: UiText? = null
) {
    var fullName by remember(owner.id) { mutableStateOf(owner.fullName) }
    var phone by remember(owner.id) { mutableStateOf(owner.phone) }
    var nationalId by remember(owner.id) { mutableStateOf(owner.nationalId) }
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
                text = stringResource(id = R.string.edit_owner_title_fmt, owner.fullName),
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
                    label = stringResource(id = R.string.owner_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(id = R.string.owner_phone),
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
fun AddOwnerDialog(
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
        title = { Text(stringResource(id = R.string.add_owner)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                ProEstateTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = stringResource(id = R.string.owner_name),
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProEstateTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(id = R.string.owner_phone),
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