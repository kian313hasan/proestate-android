package com.proestate.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.localization.AppLanguage
import com.proestate.app.core.localization.LocaleManager
import com.proestate.app.ui.components.InlineMessageCard
import com.proestate.app.ui.components.ProEstatePasswordField
import com.proestate.app.ui.components.ProEstatePrimaryButton
import com.proestate.app.ui.components.ProEstateTextField

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onSignIn: (email: String, pass: String) -> Unit,
    onSignUp: (email: String, pass: String, fullName: String) -> Unit,
    onSendResetPassword: (email: String) -> Unit,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    fun submit() {
        focusManager.clearFocus()
        if (uiState.isRegisterMode) {
            onSignUp(email, password, fullName)
        } else {
            onSignIn(email, password)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = stringResource(id = R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (uiState.isRegisterMode) stringResource(id = R.string.register_title) else stringResource(id = R.string.login_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                uiState.errorMessage?.let { err ->
                    InlineMessageCard(text = err.asString(), isError = true)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                uiState.successMessage?.let { msg ->
                    InlineMessageCard(text = msg.asString(), isError = false)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (uiState.isRegisterMode) {
                    ProEstateTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = stringResource(id = R.string.full_name),
                        placeholder = stringResource(id = R.string.full_name_hint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                ProEstateTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(id = R.string.login_email_hint),
                    placeholder = stringResource(id = R.string.email_placeholder),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProEstatePasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(id = R.string.login_password_hint),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submit() }
                    )
                )

                if (!uiState.isRegisterMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            showForgotPasswordDialog = true
                        }) {
                            Text(
                                text = stringResource(id = R.string.forgot_password),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                ProEstatePrimaryButton(
                    text = if (uiState.isRegisterMode) stringResource(id = R.string.register_button) else stringResource(id = R.string.login_button),
                    isLoading = uiState.isLoading,
                    onClick = { submit() }
                )

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = onToggleMode,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (uiState.isRegisterMode) stringResource(id = R.string.toggle_to_login) else stringResource(id = R.string.toggle_to_register),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        val currentLanguage = LocaleManager.getCurrentLanguage(LocalConfiguration.current)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            listOf(AppLanguage.ARABIC, AppLanguage.PERSIAN, AppLanguage.ENGLISH).forEach { lang ->
                FilterChip(
                    selected = currentLanguage == lang,
                    onClick = { LocaleManager.setLocale(lang) },
                    label = { Text(text = lang.nativeName()) }
                )
            }
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotPasswordDialog = false },
            onSend = { targetEmail ->
                onSendResetPassword(targetEmail)
                showForgotPasswordDialog = false
            }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var resetEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    val focusManager = LocalFocusManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.forgot_password_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(id = R.string.forgot_password_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProEstateTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = stringResource(id = R.string.login_email_hint),
                    placeholder = stringResource(id = R.string.email_placeholder),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (resetEmail.isNotBlank()) onSend(resetEmail)
                        }
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = resetEmail.isNotBlank(),
                onClick = {
                    focusManager.clearFocus()
                    onSend(resetEmail)
                }
            ) {
                Text(text = stringResource(id = R.string.send_reset_link))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cancel))
            }
        }
    )
}