package com.proestate.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.AuditAction
import com.proestate.app.domain.model.AuditLogItem
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ErrorView
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.StatusBadge
import com.proestate.app.ui.components.bidiMixedText
import com.proestate.app.ui.components.ltrIsolate
import com.proestate.app.ui.theme.LocalProEstateSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(
    orgId: String = "",
    auditLogs: List<AuditLogItem> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: UiText? = null,
    onLoadLogs: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(orgId) {
        if (orgId.isNotBlank()) onLoadLogs()
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            ProEstateTopBar(
                title = stringResource(id = R.string.audit_log_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        when {
            isLoading && auditLogs.isEmpty() -> {
                LoadingView(modifier = Modifier.fillMaxSize().padding(innerPadding))
            }
            errorMessage != null -> {
                ErrorView(
                    message = errorMessage.asString(),
                    onRetry = onLoadLogs,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }
            auditLogs.isEmpty() -> {
                EmptyView(
                    title = stringResource(id = R.string.audit_empty),
                    subtitle = stringResource(id = R.string.audit_empty_sub),
                    emoji = "📋",
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = isLoading,
                    onRefresh = onLoadLogs,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "top_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(8.dp)) }
                        items(
                            items = auditLogs,
                            key = { it.id },
                            contentType = { "audit_log" }
                        ) { log ->
                            AuditLogCard(log = log)
                        }
                        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun tableLabel(name: String): String = when (name) {
    "leases" -> stringResource(id = R.string.table_leases)
    "payments" -> stringResource(id = R.string.table_payments)
    "expenses" -> stringResource(id = R.string.table_expenses)
    "maintenance_requests" -> stringResource(id = R.string.table_maintenance_requests)
    else -> name
}

@Composable
private fun AuditLogCard(log: AuditLogItem) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (actionLabel, badgeContainerColor, badgeContentColor) = when (log.action) {
        AuditAction.INSERT -> Triple(
            stringResource(id = R.string.audit_action_insert),
            semanticColors.successContainer,
            semanticColors.onSuccessContainer
        )
        AuditAction.UPDATE -> Triple(
            stringResource(id = R.string.audit_action_update),
            semanticColors.infoContainer,
            semanticColors.onInfoContainer
        )
        AuditAction.VOID -> Triple(
            stringResource(id = R.string.audit_action_void),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        AuditAction.STATUS_CHANGE -> Triple(
            stringResource(id = R.string.audit_action_status_change),
            semanticColors.warningContainer,
            semanticColors.onWarningContainer
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                    text = tableLabel(log.tableName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                StatusBadge(
                    text = actionLabel,
                    containerColor = badgeContainerColor,
                    contentColor = badgeContentColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.audit_by_fmt, log.actorName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ltrIsolate(DateFormatter.formatInstant(log.createdAt)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (log.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bidiMixedText(log.details),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
