package com.proestate.app.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.core.util.DateFormatter
import com.proestate.app.domain.model.AppNotification
import com.proestate.app.ui.components.EmptyView
import com.proestate.app.ui.components.ErrorView
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.components.ProEstateTopBar
import com.proestate.app.ui.components.bidiMixedText
import com.proestate.app.ui.components.ltrIsolate
import java.time.LocalDate

private val ISO_DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
private val PAREN_CONTENT_REGEX = Regex("""\(([^)]+)\)""")
private val NUMBER_REGEX = Regex("""\b\d+\b""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    orgId: String,
    viewModel: NotificationsViewModel,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(orgId) {
        viewModel.loadNotifications(orgId)
    }

    val content: @Composable (Modifier) -> Unit = { contentModifier ->
        val errorText = uiState.errorMessage
        when {
            uiState.isLoading && uiState.notifications.isEmpty() -> LoadingView(modifier = contentModifier)
            errorText != null -> ErrorView(
                message = errorText.asString(),
                onRetry = { viewModel.loadNotifications(orgId) },
                modifier = contentModifier
            )
            uiState.notifications.isEmpty() -> EmptyView(
                title = stringResource(id = R.string.notifications_empty),
                subtitle = stringResource(id = R.string.notifications_empty_sub),
                emoji = "🔔",
                modifier = contentModifier
            )
            else -> {
                PullToRefreshBox(
                    isRefreshing = uiState.isLoading,
                    onRefresh = { viewModel.loadNotifications(orgId) },
                    modifier = contentModifier
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "top_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(8.dp)) }
                        items(
                            items = uiState.notifications,
                            key = { it.id },
                            contentType = { "notification" }
                        ) { notification ->
                            NotificationItem(
                                notification = notification,
                                onClick = {
                                    if (!notification.isRead) viewModel.markAsRead(notification.id)
                                }
                            )
                        }
                        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (onNavigateBack != null) {
        Scaffold(
            modifier = modifier,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                ProEstateTopBar(
                    title = stringResource(id = R.string.notifications_title),
                    onNavigateBack = onNavigateBack
                )
            }
        ) { innerPadding ->
            content(Modifier.fillMaxSize().padding(innerPadding))
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            Text(
                text = stringResource(id = R.string.notifications_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            content(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun localizedNotificationTitle(notification: AppNotification): String = when (notification.notificationType) {
    "INSTALLMENT_DUE" -> stringResource(id = R.string.notif_installment_due_title)
    "LEASE_EXPIRING" -> stringResource(id = R.string.notif_lease_expiring_title)
    else -> notification.title
}

@Composable
private fun localizedNotificationBody(notification: AppNotification): String = bidiMixedText(
    when (notification.notificationType) {
        "INSTALLMENT_DUE" -> {
            val dateStr = ISO_DATE_REGEX.find(notification.body)?.value
            val tenant = PAREN_CONTENT_REGEX.find(notification.body)?.groupValues?.getOrNull(1)
            val instNum = NUMBER_REGEX.find(notification.body)?.value
            if (dateStr != null && tenant != null && instNum != null) {
                val formattedDate = runCatching {
                    ltrIsolate(DateFormatter.formatDate(LocalDate.parse(dateStr)))
                }.getOrDefault(ltrIsolate(dateStr))
                stringResource(id = R.string.notif_installment_due_body_fmt, instNum, tenant, formattedDate)
            } else {
                notification.body
            }
        }
        "LEASE_EXPIRING" -> {
            val dateStr = ISO_DATE_REGEX.find(notification.body)?.value
            if (dateStr != null) {
                val formattedDate = runCatching {
                    ltrIsolate(DateFormatter.formatDate(LocalDate.parse(dateStr)))
                }.getOrDefault(ltrIsolate(dateStr))
                stringResource(id = R.string.notif_lease_expiring_body_fmt, formattedDate)
            } else {
                notification.body
            }
        }
        else -> notification.body
    }
)

@Composable
private fun NotificationItem(
    notification: AppNotification,
    onClick: () -> Unit
) {
    val titleColor = if (notification.isRead) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val secondaryColor = if (notification.isRead) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (notification.isRead) 1.dp else 3.dp
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = localizedNotificationTitle(notification),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )
                if (!notification.isRead) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = localizedNotificationBody(notification),
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = ltrIsolate(DateFormatter.formatInstant(notification.createdAt)),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor
            )
        }
    }
}
