package com.proestate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proestate.app.R
import com.proestate.app.domain.model.InstallmentStatus
import com.proestate.app.domain.model.LeaseStatus
import com.proestate.app.domain.model.MaintenanceStatus
import com.proestate.app.domain.model.UnitOccupancyStatus
import com.proestate.app.domain.model.UnitOperationalStatus
import com.proestate.app.ui.theme.LocalProEstateSemanticColors

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(
                color = containerColor,
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun UnitOccupancyBadge(status: UnitOccupancyStatus, modifier: Modifier = Modifier) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (containerColor, contentColor) = when (status) {
        UnitOccupancyStatus.VACANT ->
            Pair(semanticColors.successContainer, semanticColors.onSuccessContainer)
        UnitOccupancyStatus.OCCUPIED ->
            Pair(semanticColors.infoContainer, semanticColors.onInfoContainer)
        UnitOccupancyStatus.RESERVED_FUTURE ->
            Pair(semanticColors.warningContainer, semanticColors.onWarningContainer)
        UnitOccupancyStatus.UNDER_MAINTENANCE ->
            Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
    }
    Badge(modifier = modifier, containerColor = containerColor) {
        Text(
            text = occupancyLabel(status),
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun UnitOperationalBadge(status: UnitOperationalStatus, modifier: Modifier = Modifier) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (label, containerColor, contentColor) = when (status) {
        UnitOperationalStatus.AVAILABLE ->
            Triple(
                stringResource(id = R.string.status_available),
                semanticColors.successContainer,
                semanticColors.onSuccessContainer
            )
        UnitOperationalStatus.UNDER_MAINTENANCE ->
            Triple(
                stringResource(id = R.string.status_under_maintenance),
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer
            )
    }
    Badge(modifier = modifier, containerColor = containerColor) {
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun LeaseStatusBadge(status: LeaseStatus, modifier: Modifier = Modifier) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (containerColor, contentColor) = when (status) {
        LeaseStatus.ACTIVE ->
            Pair(semanticColors.successContainer, semanticColors.onSuccessContainer)
        LeaseStatus.DRAFT ->
            Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        LeaseStatus.EXPIRED ->
            Pair(semanticColors.warningContainer, semanticColors.onWarningContainer)
        LeaseStatus.TERMINATED ->
            Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        LeaseStatus.CANCELLED ->
            Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Badge(modifier = modifier, containerColor = containerColor) {
        Text(
            text = leaseStatusLabel(status),
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun InstallmentStatusBadge(status: InstallmentStatus, modifier: Modifier = Modifier) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (containerColor, contentColor) = when (status) {
        InstallmentStatus.UNPAID ->
            Pair(semanticColors.warningContainer, semanticColors.onWarningContainer)
        InstallmentStatus.PARTIALLY_PAID ->
            Pair(semanticColors.infoContainer, semanticColors.onInfoContainer)
        InstallmentStatus.PAID ->
            Pair(semanticColors.successContainer, semanticColors.onSuccessContainer)
        InstallmentStatus.OVERDUE ->
            Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        InstallmentStatus.CANCELLED ->
            Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Badge(modifier = modifier, containerColor = containerColor) {
        Text(
            text = installmentStatusLabel(status),
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun MaintenanceStatusBadge(status: MaintenanceStatus, modifier: Modifier = Modifier) {
    val semanticColors = LocalProEstateSemanticColors.current
    val (containerColor, contentColor) = when (status) {
        MaintenanceStatus.OPEN ->
            Pair(semanticColors.warningContainer, semanticColors.onWarningContainer)
        MaintenanceStatus.IN_PROGRESS ->
            Pair(semanticColors.infoContainer, semanticColors.onInfoContainer)
        MaintenanceStatus.RESOLVED ->
            Pair(semanticColors.successContainer, semanticColors.onSuccessContainer)
        MaintenanceStatus.CLOSED ->
            Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Badge(modifier = modifier, containerColor = containerColor) {
        Text(
            text = maintenanceStatusLabel(status),
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
