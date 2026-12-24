package com.proestate.app.ui.screens.more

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.ForwardArrowIcon

@Composable
fun MoreScreen(
    userRole: UserRole?,
    onOpenOwners: () -> Unit,
    onOpenTenants: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenFinancialReport: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canViewAuditLogs = RolePermissions.canViewAuditLogs(userRole)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.more_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        MoreSectionTitle(title = stringResource(id = R.string.section_people_properties))
        MoreSectionCard {
            MoreMenuItem(
                icon = Icons.Outlined.Person,
                title = stringResource(id = R.string.owners_title),
                subtitle = stringResource(id = R.string.owners_sub),
                onClick = onOpenOwners
            )
            MoreDivider()
            MoreMenuItem(
                icon = Icons.Outlined.Groups,
                title = stringResource(id = R.string.tenants_title),
                subtitle = stringResource(id = R.string.tenants_sub),
                onClick = onOpenTenants
            )
        }

        MoreSectionTitle(title = stringResource(id = R.string.section_operations))
        MoreSectionCard {
            MoreMenuItem(
                icon = Icons.Outlined.CalendarMonth,
                title = stringResource(id = R.string.installments_title),
                subtitle = stringResource(id = R.string.installments_sub),
                onClick = onOpenInstallments
            )
            MoreDivider()
            MoreMenuItem(
                icon = Icons.Outlined.Assessment,
                title = stringResource(id = R.string.report_title),
                subtitle = stringResource(id = R.string.report_sub),
                onClick = onOpenFinancialReport
            )
            MoreDivider()
            MoreMenuItem(
                icon = Icons.Outlined.Build,
                title = stringResource(id = R.string.maintenance_title),
                subtitle = stringResource(id = R.string.maintenance_sub),
                onClick = onOpenMaintenance
            )
            MoreDivider()
            MoreMenuItem(
                icon = Icons.Outlined.Notifications,
                title = stringResource(id = R.string.notifications_title),
                subtitle = stringResource(id = R.string.notifications_sub),
                onClick = onOpenNotifications
            )
        }

        MoreSectionTitle(title = stringResource(id = R.string.section_system))
        MoreSectionCard {
            if (canViewAuditLogs) {
                MoreMenuItem(
                    icon = Icons.Outlined.History,
                    title = stringResource(id = R.string.audit_log_title),
                    subtitle = stringResource(id = R.string.audit_log_sub),
                    onClick = onOpenAuditLogs
                )
                MoreDivider()
            }
            MoreMenuItem(
                icon = Icons.Outlined.Settings,
                title = stringResource(id = R.string.settings_title),
                subtitle = stringResource(id = R.string.settings_sub),
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MoreSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun MoreSectionCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column { content() }
    }
}

@Composable
private fun MoreDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun MoreMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        ForwardArrowIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
