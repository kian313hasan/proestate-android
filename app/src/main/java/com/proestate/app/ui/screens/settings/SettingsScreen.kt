package com.proestate.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.localization.AppLanguage
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.ConfirmActionDialog
import com.proestate.app.ui.components.ForwardArrowIcon
import com.proestate.app.ui.components.ProEstateTopBar

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onSignOut: () -> Unit,
    onSwitchOrg: () -> Unit,
    userRole: UserRole? = null,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToAuditLogs: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showSwitchOrgDialog by remember { mutableStateOf(false) }
    val canViewAuditLogs = onNavigateToAuditLogs != null && RolePermissions.canViewAuditLogs(userRole)

    LaunchedEffect(Unit) {
        viewModel.refreshLanguage()
    }

    if (showSignOutDialog) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.logout),
            message = stringResource(id = R.string.confirm_logout_msg),
            confirmLabel = stringResource(id = R.string.logout),
            isDestructive = true,
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }

    if (showSwitchOrgDialog) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.confirm_switch_title),
            message = stringResource(id = R.string.confirm_switch_msg),
            confirmLabel = stringResource(id = R.string.confirm),
            onConfirm = {
                showSwitchOrgDialog = false
                onSwitchOrg()
            },
            onDismiss = { showSwitchOrgDialog = false }
        )
    }

    val bodyContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Column(
            modifier = contentModifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onNavigateBack == null) {
                Text(
                    text = stringResource(id = R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            SettingsSectionTitle(title = stringResource(id = R.string.section_language))

            SettingsCard {
                AppLanguage.entries.forEach { language ->
                    val isSelected = uiState.currentLanguage == language
                    SettingsItem(
                        title = language.nativeName(),
                        subtitle = language.displayName(),
                        trailingContent = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        onClick = { viewModel.changeLanguage(language) },
                        modifier = Modifier.semantics { selected = isSelected }
                    )
                    if (language != AppLanguage.entries.last()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }

            SettingsSectionTitle(title = stringResource(id = R.string.section_account))

            SettingsCard {
                if (canViewAuditLogs) {
                    SettingsItem(
                        title = stringResource(id = R.string.audit_log_title),
                        subtitle = stringResource(id = R.string.audit_log_sub),
                        icon = Icons.Outlined.History,
                        showForwardArrow = true,
                        onClick = { onNavigateToAuditLogs.invoke() }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                SettingsItem(
                    title = stringResource(id = R.string.confirm_switch_title),
                    subtitle = stringResource(id = R.string.switch_org_sub),
                    icon = Icons.Outlined.SwapHoriz,
                    showForwardArrow = true,
                    onClick = { showSwitchOrgDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                SettingsItem(
                    title = stringResource(id = R.string.logout),
                    subtitle = stringResource(id = R.string.logout_sub),
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showSignOutDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (onNavigateBack != null) {
        Scaffold(
            modifier = modifier,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                ProEstateTopBar(
                    title = stringResource(id = R.string.settings_title),
                    onNavigateBack = onNavigateBack
                )
            }
        ) { innerPadding ->
            bodyContent(Modifier.padding(innerPadding))
        }
    } else {
        bodyContent(modifier)
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showForwardArrow: Boolean = false,
    trailingContent: @Composable (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = titleColor
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        when {
            trailingContent != null -> {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
            showForwardArrow -> {
                Spacer(modifier = Modifier.width(8.dp))
                ForwardArrowIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
