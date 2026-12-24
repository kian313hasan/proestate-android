package com.proestate.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.proestate.app.R

object ProEstateDestinations {

    // Auth routes
    const val LOGIN_ROUTE = "login"
    const val ORGANIZATION_SETUP_ROUTE = "org_setup"

    // Main bottom navigation tabs (5 tabs)
    const val DASHBOARD_ROUTE = "dashboard"
    const val PROPERTIES_ROUTE = "properties"
    const val LEASES_ROUTE = "leases"
    const val FINANCE_ROUTE = "finance"
    const val MORE_ROUTE = "more"

    // Sub-screens accessible from More / feature screens
    const val OWNERS_ROUTE = "owners"
    const val TENANTS_ROUTE = "tenants"
    const val MAINTENANCE_ROUTE = "maintenance"
    const val NOTIFICATIONS_ROUTE = "notifications"
    const val SETTINGS_ROUTE = "settings"
    const val AUDIT_LOGS_ROUTE = "audit_logs"
    const val FINANCIAL_REPORT_ROUTE = "financial_report"
    const val INSTALLMENTS_ROUTE = "installments"

    val BOTTOM_NAV_ITEMS = listOf(
        BottomNavItem(
            route = DASHBOARD_ROUTE,
            labelRes = R.string.nav_dashboard,
            selectedIcon = Icons.Filled.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard
        ),
        BottomNavItem(
            route = PROPERTIES_ROUTE,
            labelRes = R.string.nav_properties,
            selectedIcon = Icons.Filled.Apartment,
            unselectedIcon = Icons.Outlined.Apartment
        ),
        BottomNavItem(
            route = LEASES_ROUTE,
            labelRes = R.string.nav_leases,
            selectedIcon = Icons.Filled.Description,
            unselectedIcon = Icons.Outlined.Description
        ),
        BottomNavItem(
            route = FINANCE_ROUTE,
            labelRes = R.string.nav_finance,
            selectedIcon = Icons.Filled.AccountBalanceWallet,
            unselectedIcon = Icons.Outlined.AccountBalanceWallet
        ),
        BottomNavItem(
            route = MORE_ROUTE,
            labelRes = R.string.more_title,
            selectedIcon = Icons.Filled.MoreHoriz,
            unselectedIcon = Icons.Outlined.MoreHoriz
        )
    )
}

data class BottomNavItem(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
