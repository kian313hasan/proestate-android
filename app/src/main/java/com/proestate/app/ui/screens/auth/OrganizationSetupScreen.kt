package com.proestate.app.ui.screens.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.ProEstatePrimaryButton
import com.proestate.app.ui.components.ProEstateTextField
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.components.roleLabel

@Composable
fun OrganizationSetupScreen(
    uiState: AuthUiState,
    onSelectOrg: (OrganizationMembership) -> Unit,
    onCreateOrg: (name: String, currency: String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onClearError: () -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.organization_select),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(id = R.string.org_select_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onSignOut) {
                Text(
                    text = stringResource(id = R.string.logout),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!showCreateDialog) {
            uiState.errorMessage?.let { err ->
                InlineMessageCard(text = err.asString(), isError = true)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (uiState.organizations.isEmpty() && !uiState.isLoading) {
            EmptyView(
                title = stringResource(id = R.string.no_org_found),
                subtitle = stringResource(id = R.string.create_first_org_hint),
                emoji = "🏢",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.organizations,
                    key = { it.organizationId },
                    contentType = { "organization" }
                ) { org ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOrg(org) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = org.organizationName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${stringResource(id = R.string.role_label)}: ${roleLabel(org.role)} | ${stringResource(id = R.string.currency_label)}: ${ltrIsolate(org.defaultCurrency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.enter_org),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ProEstatePrimaryButton(
            text = stringResource(id = R.string.organization_create),
            isLoading = uiState.isLoading && !showCreateDialog,
            onClick = {
                onClearError()
                showCreateDialog = true
            }
        )
    }

    if (showCreateDialog) {
        CreateOrganizationDialog(
            isCreating = uiState.isLoading,
            backendError = uiState.errorMessage,
            onDismiss = {
                onClearError()
                showCreateDialog = false
            },
            onConfirm = { name, currency ->
                onCreateOrg(name, currency)
            }
        )
    }
}

internal fun sanitizeCurrencyCodeInput(raw: String): String =
    raw.filter { it in 'A'..'Z' || it in 'a'..'z' }.uppercase().take(3)

internal fun isValidCurrencyCode(code: String): Boolean =
    code.length == 3 && code.all { it in 'A'..'Z' }

@Composable
private fun CreateOrganizationDialog(
    isCreating: Boolean,
    backendError: UiText?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, currency: String) -> Unit
) {
    var newOrgName by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("USD") }
    val focusManager = LocalFocusManager.current
    val currencyValid = isValidCurrencyCode(selectedCurrency)

    fun submit() {
        focusManager.clearFocus()
        if (!isCreating && newOrgName.isNotBlank() && currencyValid) {
            onConfirm(newOrgName, selectedCurrency)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = { Text(text = stringResource(id = R.string.create_org_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                backendError?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                ProEstateTextField(
                    value = newOrgName,
                    onValueChange = { newOrgName = it },
                    label = stringResource(id = R.string.org_name_label),
                    placeholder = stringResource(id = R.string.org_name_hint),
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProEstateTextField(
                    value = selectedCurrency,
                    onValueChange = { selectedCurrency = sanitizeCurrencyCodeInput(it) },
                    label = stringResource(id = R.string.default_currency_label),
                    placeholder = stringResource(id = R.string.currency_code_placeholder),
                    enabled = !isCreating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isCreating && newOrgName.isNotBlank() && currencyValid,
                onClick = { submit() }
            ) {
                if (isCreating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = stringResource(id = R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isCreating,
                onClick = onDismiss
            ) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )
}