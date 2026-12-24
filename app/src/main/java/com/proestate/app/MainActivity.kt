package com.proestate.app

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.proestate.app.core.di.AppViewModelProvider
import com.proestate.app.core.localization.LocaleManager
import com.proestate.app.core.util.RolePermissions
import com.proestate.app.domain.model.UserRole
import com.proestate.app.ui.components.LoadingView
import com.proestate.app.ui.navigation.ProEstateDestinations
import com.proestate.app.ui.screens.auth.AuthViewModel
import com.proestate.app.ui.screens.auth.LoginScreen
import com.proestate.app.ui.screens.auth.OrganizationSetupScreen
import com.proestate.app.ui.screens.dashboard.DashboardScreen
import com.proestate.app.ui.screens.dashboard.DashboardUiState
import com.proestate.app.ui.screens.dashboard.DashboardViewModel
import com.proestate.app.ui.screens.finance.FinanceScreen
import com.proestate.app.ui.screens.finance.FinanceUiState
import com.proestate.app.ui.screens.finance.FinanceViewModel
import com.proestate.app.ui.screens.finance.FinancialReportScreen
import com.proestate.app.ui.screens.finance.InstallmentsGlobalScreen
import com.proestate.app.ui.screens.leases.LeaseUiState
import com.proestate.app.ui.screens.leases.LeaseViewModel
import com.proestate.app.ui.screens.leases.LeasesScreen
import com.proestate.app.ui.screens.leases.TenantsScreen
import com.proestate.app.ui.screens.maintenance.MaintenanceScreen
import com.proestate.app.ui.screens.maintenance.MaintenanceViewModel
import com.proestate.app.ui.screens.more.MoreScreen
import com.proestate.app.ui.screens.notifications.NotificationsScreen
import com.proestate.app.ui.screens.notifications.NotificationsViewModel
import com.proestate.app.ui.screens.properties.OwnersScreen
import com.proestate.app.ui.screens.properties.PropertiesScreen
import com.proestate.app.ui.screens.properties.PropertyUiState
import com.proestate.app.ui.screens.properties.PropertyViewModel
import com.proestate.app.ui.screens.settings.AuditLogsScreen
import com.proestate.app.ui.screens.settings.SettingsScreen
import com.proestate.app.ui.screens.settings.SettingsUiState
import com.proestate.app.ui.screens.settings.SettingsViewModel
import com.proestate.app.ui.theme.ProEstateTheme

class MainActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels { AppViewModelProvider.Factory }
    private val dashboardViewModel: DashboardViewModel by viewModels { AppViewModelProvider.Factory }
    private val propertyViewModel: PropertyViewModel by viewModels { AppViewModelProvider.Factory }
    private val leaseViewModel: LeaseViewModel by viewModels { AppViewModelProvider.Factory }
    private val financeViewModel: FinanceViewModel by viewModels { AppViewModelProvider.Factory }
    private val notificationsViewModel: NotificationsViewModel by viewModels { AppViewModelProvider.Factory }
    private val maintenanceViewModel: MaintenanceViewModel by viewModels { AppViewModelProvider.Factory }
    private val settingsViewModel: SettingsViewModel by viewModels { AppViewModelProvider.Factory }

    private fun clearFeatureViewModels() {
        dashboardViewModel.clearState()
        propertyViewModel.clearState()
        leaseViewModel.clearState()
        financeViewModel.clearState()
        notificationsViewModel.clearState()
        maintenanceViewModel.clearState()
        settingsViewModel.clearState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleManager.syncDefaultLocale(resources.configuration)
        settingsViewModel.refreshLanguage()
        enableEdgeToEdge()

        setContent {
            ProEstateTheme {
                val uiState by authViewModel.uiState.collectAsState()
                val dashboardState by dashboardViewModel.uiState.collectAsState()
                val propertyState by propertyViewModel.uiState.collectAsState()
                val leaseState by leaseViewModel.uiState.collectAsState()
                val financeState by financeViewModel.uiState.collectAsState()
                val settingsState by settingsViewModel.uiState.collectAsState()

                when {
                    uiState.isInitializing -> {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            LoadingView(modifier = Modifier.padding(innerPadding))
                        }
                    }
                    !uiState.isLoggedIn -> {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            LoginScreen(
                                uiState = uiState,
                                onSignIn = { email, pass -> authViewModel.signIn(email, pass) },
                                onSignUp = { email, pass, name -> authViewModel.signUp(email, pass, name) },
                                onSendResetPassword = { email -> authViewModel.sendPasswordReset(email) },
                                onToggleMode = { authViewModel.toggleAuthMode() },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                    uiState.activeOrganizationId == null -> {
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            OrganizationSetupScreen(
                                uiState = uiState,
                                onSelectOrg = { org -> authViewModel.selectOrganization(org) },
                                onCreateOrg = { name, cur -> authViewModel.createOrganization(name, cur) },
                                onSignOut = {
                                    clearFeatureViewModels()
                                    authViewModel.signOut()
                                },
                                modifier = Modifier.padding(innerPadding),
                                onClearError = { authViewModel.clearMessages() }
                            )
                        }
                    }
                    else -> {
                        MainAppShell(
                            orgName = uiState.activeOrganizationName ?: "",
                            orgId = uiState.activeOrganizationId ?: "",
                            currency = uiState.activeCurrency,
                            userRole = uiState.activeUserRole,
                            onSwitchOrg = {
                                clearFeatureViewModels()
                                authViewModel.clearActiveOrganization()
                            },
                            onSignOut = {
                                clearFeatureViewModels()
                                authViewModel.signOut()
                            },
                            dashboardState = dashboardState,
                            onRefreshDashboard = {
                                uiState.activeOrganizationId?.let {
                                    dashboardViewModel.loadDashboard(it)
                                }
                            },
                            propertyState = propertyState,
                            propertyViewModel = propertyViewModel,
                            leaseState = leaseState,
                            leaseViewModel = leaseViewModel,
                            financeState = financeState,
                            financeViewModel = financeViewModel,
                            notificationsViewModel = notificationsViewModel,
                            maintenanceViewModel = maintenanceViewModel,
                            settingsState = settingsState,
                            settingsViewModel = settingsViewModel,
                            dashboardViewModel = dashboardViewModel
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    orgName: String,
    orgId: String,
    currency: String,
    userRole: UserRole?,
    onSwitchOrg: () -> Unit,
    onSignOut: () -> Unit,
    dashboardState: DashboardUiState,
    onRefreshDashboard: () -> Unit,
    propertyState: PropertyUiState,
    propertyViewModel: PropertyViewModel,
    leaseState: LeaseUiState,
    leaseViewModel: LeaseViewModel,
    financeState: FinanceUiState,
    financeViewModel: FinanceViewModel,
    notificationsViewModel: NotificationsViewModel,
    maintenanceViewModel: MaintenanceViewModel,
    settingsState: SettingsUiState,
    settingsViewModel: SettingsViewModel,
    dashboardViewModel: DashboardViewModel
) {
    // rememberSaveable keeps the selected tab and open sub-screen across Activity recreation on locale change.
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeSubScreen by rememberSaveable { mutableStateOf<String?>(null) }
    var previousSubScreen by rememberSaveable { mutableStateOf<String?>(null) }

    var shouldOpenAddPropertyDialog by remember { mutableStateOf(false) }
    var shouldOpenNewLeaseDialog by remember { mutableStateOf(false) }
    var shouldOpenRecordPaymentDialog by remember { mutableStateOf(false) }

    val effectiveSubScreen = if (
        activeSubScreen == ProEstateDestinations.AUDIT_LOGS_ROUTE &&
        !RolePermissions.canViewAuditLogs(userRole)
    ) {
        null
    } else {
        activeSubScreen
    }
    val isSubScreenOpen = effectiveSubScreen != null

    fun clearAllTransientMessages() {
        dashboardViewModel.clearMessages()
        propertyViewModel.clearMessages()
        leaseViewModel.clearMessages()
        financeViewModel.clearMessages()
        maintenanceViewModel.clearError()
        notificationsViewModel.clearError()
        settingsViewModel.clearMessages()
    }

    fun openSubScreen(route: String, parentRoute: String? = null) {
        clearAllTransientMessages()
        previousSubScreen = parentRoute
        activeSubScreen = route
    }

    fun navigateBackFromSubScreen() {
        clearAllTransientMessages()
        val backTarget = previousSubScreen
        previousSubScreen = null
        activeSubScreen = backTarget
    }

    fun closeAllSubScreens() {
        clearAllTransientMessages()
        previousSubScreen = null
        activeSubScreen = null
    }

    val canHandleBack = isSubScreenOpen ||
        (selectedTab == 1 && propertyState.selectedProperty != null) ||
        (selectedTab == 2 && leaseState.selectedLease != null) ||
        selectedTab != 0

    BackHandler(enabled = canHandleBack) {
        when {
            isSubScreenOpen -> navigateBackFromSubScreen()
            selectedTab == 1 && propertyState.selectedProperty != null -> {
                propertyViewModel.clearMessages()
                propertyViewModel.selectProperty(orgId, null)
            }
            selectedTab == 2 && leaseState.selectedLease != null -> {
                leaseViewModel.clearMessages()
                leaseViewModel.selectLease(orgId, null)
            }
            selectedTab != 0 -> {
                clearAllTransientMessages()
                selectedTab = 0
            }
        }
    }

    val canTerminateLease = RolePermissions.canTerminateLease(userRole)

    Scaffold(
        topBar = {
            if (!isSubScreenOpen) {
                TopAppBar(
                    title = {
                        Text(
                            text = orgName,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                ProEstateDestinations.BOTTOM_NAV_ITEMS.forEachIndexed { index, item ->
                    val selected = index == selectedTab
                    val label = stringResource(id = item.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (index != selectedTab || isSubScreenOpen) {
                                closeAllSubScreens()
                                selectedTab = index
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val subScreenModifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        when (effectiveSubScreen) {
            ProEstateDestinations.AUDIT_LOGS_ROUTE -> {
                AuditLogsScreen(
                    orgId = orgId,
                    auditLogs = settingsState.auditLogs,
                    isLoading = settingsState.isAuditLogsLoading,
                    errorMessage = settingsState.auditLogsError,
                    onLoadLogs = { settingsViewModel.loadAuditLogs(orgId) },
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.INSTALLMENTS_ROUTE -> {
                InstallmentsGlobalScreen(
                    orgId = orgId,
                    currencyCode = currency,
                    viewModel = financeViewModel,
                    userRole = userRole,
                    onPaymentRecorded = {
                        dashboardViewModel.loadDashboard(orgId)
                        leaseState.selectedLease?.let { leaseViewModel.loadInstallments(orgId, it.id) }
                    },
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.OWNERS_ROUTE -> {
                OwnersScreen(
                    orgId = orgId,
                    viewModel = propertyViewModel,
                    userRole = userRole,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.TENANTS_ROUTE -> {
                TenantsScreen(
                    orgId = orgId,
                    viewModel = leaseViewModel,
                    userRole = userRole,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.FINANCIAL_REPORT_ROUTE -> {
                FinancialReportScreen(
                    summary = dashboardState.summary,
                    currencyCode = currency,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.MAINTENANCE_ROUTE -> {
                MaintenanceScreen(
                    orgId = orgId,
                    viewModel = maintenanceViewModel,
                    userRole = userRole,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.NOTIFICATIONS_ROUTE -> {
                NotificationsScreen(
                    orgId = orgId,
                    viewModel = notificationsViewModel,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    modifier = subScreenModifier
                )
            }
            ProEstateDestinations.SETTINGS_ROUTE -> {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onSignOut = onSignOut,
                    onSwitchOrg = onSwitchOrg,
                    userRole = userRole,
                    onNavigateBack = { navigateBackFromSubScreen() },
                    onNavigateToAuditLogs = {
                        openSubScreen(
                            route = ProEstateDestinations.AUDIT_LOGS_ROUTE,
                            parentRoute = ProEstateDestinations.SETTINGS_ROUTE
                        )
                    },
                    modifier = subScreenModifier
                )
            }
            else -> {
                when (selectedTab) {
                    0 -> DashboardScreen(
                        orgId = orgId,
                        uiState = dashboardState,
                        onRefresh = onRefreshDashboard,
                        onAddPropertyClick = {
                            closeAllSubScreens()
                            selectedTab = 1
                            shouldOpenAddPropertyDialog = true
                        },
                        onNewLeaseClick = {
                            closeAllSubScreens()
                            selectedTab = 2
                            shouldOpenNewLeaseDialog = true
                        },
                        onRecordPaymentClick = {
                            closeAllSubScreens()
                            selectedTab = 3
                            shouldOpenRecordPaymentDialog = true
                        },
                        onOpenFinancialReport = {
                            openSubScreen(ProEstateDestinations.FINANCIAL_REPORT_ROUTE)
                        },
                        userRole = userRole,
                        modifier = Modifier.padding(innerPadding)
                    )
                    1 -> PropertiesScreen(
                        orgId = orgId,
                        currencyCode = currency,
                        uiState = propertyState,
                        onLoadData = { propertyViewModel.loadData(orgId) },
                        onSelectProperty = { prop -> propertyViewModel.selectProperty(orgId, prop) },
                        onCreateProperty = { name, type, city, address, ownerId, ownerName, ownerPhone, onDone ->
                            propertyViewModel.createPropertyWithOwner(
                                orgId, name, type, city, address, ownerId, ownerName, ownerPhone
                            ) {
                                dashboardViewModel.loadDashboard(orgId)
                                onDone()
                            }
                        },
                        onCreateUnit = { propId, unitNum, unitType, floor, beds, baths, area, rent, onDone ->
                            propertyViewModel.createUnit(
                                orgId, propId, unitNum, unitType, floor, beds, baths, area, rent
                            ) {
                                dashboardViewModel.loadDashboard(orgId)
                                onDone()
                            }
                        },
                        onToggleUnitStatus = { propId, unitId, status ->
                            propertyViewModel.updateUnitOperationalStatus(orgId, propId, unitId, status) {
                                dashboardViewModel.loadDashboard(orgId)
                            }
                        },
                        onUpdateProperty = { propId, name, type, address, city, onDone ->
                            propertyViewModel.updateProperty(orgId, propId, name, type, address, city) {
                                onDone()
                            }
                        },
                        onUpdateUnit = { propId, unitId, unitNum, unitType, floor, beds, baths, area, rent, onDone ->
                            propertyViewModel.updateUnit(
                                orgId, propId, unitId, unitNum, unitType, floor, beds, baths, area, rent
                            ) {
                                onDone()
                            }
                        },
                        onOpenOwners = {
                            openSubScreen(ProEstateDestinations.OWNERS_ROUTE)
                        },
                        autoOpenAddPropertyDialog = shouldOpenAddPropertyDialog,
                        onAddPropertyDialogConsumed = { shouldOpenAddPropertyDialog = false },
                        userRole = userRole,
                        propertyViewModel = propertyViewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                    2 -> LeasesScreen(
                        orgId = orgId,
                        currencyCode = currency,
                        uiState = leaseState,
                        onLoadData = { leaseViewModel.loadData(orgId) },
                        onLoadUnitsForProperty = { propId ->
                            leaseViewModel.loadUnitsForProperty(orgId, propId)
                        },
                        onSelectLease = { lease -> leaseViewModel.selectLease(orgId, lease) },
                        onCreateLease = { unitId, tenantId, tName, tPhone, leaseNum, sDate, eDate, amount, deposit, freq, onDone ->
                            leaseViewModel.createLeaseWithTenant(
                                orgId = orgId,
                                unitId = unitId,
                                existingTenantId = tenantId,
                                newTenantName = tName,
                                newTenantPhone = tPhone,
                                leaseNumber = leaseNum,
                                startDate = sDate,
                                endDate = eDate,
                                totalAmount = amount,
                                securityDeposit = deposit,
                                currency = currency,
                                frequency = freq,
                                onSuccess = {
                                    dashboardViewModel.loadDashboard(orgId)
                                    financeViewModel.loadData(orgId)
                                    onDone()
                                }
                            )
                        },
                        onTerminateLease = { leaseId, onDone ->
                            leaseViewModel.terminateLease(orgId, leaseId) {
                                dashboardViewModel.loadDashboard(orgId)
                                financeViewModel.loadData(orgId)
                                onDone()
                            }
                        },
                        canTerminateLease = canTerminateLease,
                        onOpenTenants = {
                            openSubScreen(ProEstateDestinations.TENANTS_ROUTE)
                        },
                        autoOpenCreateDialog = shouldOpenNewLeaseDialog,
                        onCreateDialogConsumed = { shouldOpenNewLeaseDialog = false },
                        userRole = userRole,
                        modifier = Modifier.padding(innerPadding),
                        onClearMessages = { leaseViewModel.clearMessages() }
                    )
                    3 -> FinanceScreen(
                        orgId = orgId,
                        currencyCode = currency,
                        uiState = financeState,
                        onLoadData = { financeViewModel.loadData(orgId) },
                        onRecordPayment = { inst, rNum, amount, date, method, notes, onDone ->
                            financeViewModel.recordPayment(orgId, inst, rNum, amount, date, method, notes, onDone) {
                                dashboardViewModel.loadDashboard(orgId)
                                leaseState.selectedLease?.let { leaseViewModel.loadInstallments(orgId, it.id) }
                            }
                        },
                        onRecordExpense = { propId, unitId, cat, amount, date, desc, onDone ->
                            financeViewModel.recordExpense(orgId, propId, unitId, cat, amount, date, desc, onDone) {
                                dashboardViewModel.loadDashboard(orgId)
                            }
                        },
                        onVoidPayment = { paymentId, reason, onDone ->
                            financeViewModel.voidPayment(orgId, paymentId, reason) {
                                dashboardViewModel.loadDashboard(orgId)
                                leaseState.selectedLease?.let { leaseViewModel.loadInstallments(orgId, it.id) }
                                onDone()
                            }
                        },
                        autoOpenRecordPaymentDialog = shouldOpenRecordPaymentDialog,
                        onRecordPaymentDialogConsumed = { shouldOpenRecordPaymentDialog = false },
                        userRole = userRole,
                        onNavigateToInstallments = {
                            openSubScreen(ProEstateDestinations.INSTALLMENTS_ROUTE)
                        },
                        modifier = Modifier.padding(innerPadding),
                        onClearMessages = { financeViewModel.clearMessages() }
                    )
                    4 -> MoreScreen(
                        userRole = userRole,
                        onOpenOwners = { openSubScreen(ProEstateDestinations.OWNERS_ROUTE) },
                        onOpenTenants = { openSubScreen(ProEstateDestinations.TENANTS_ROUTE) },
                        onOpenMaintenance = { openSubScreen(ProEstateDestinations.MAINTENANCE_ROUTE) },
                        onOpenNotifications = { openSubScreen(ProEstateDestinations.NOTIFICATIONS_ROUTE) },
                        onOpenInstallments = { openSubScreen(ProEstateDestinations.INSTALLMENTS_ROUTE) },
                        onOpenFinancialReport = { openSubScreen(ProEstateDestinations.FINANCIAL_REPORT_ROUTE) },
                        onOpenAuditLogs = { openSubScreen(ProEstateDestinations.AUDIT_LOGS_ROUTE) },
                        onOpenSettings = { openSubScreen(ProEstateDestinations.SETTINGS_ROUTE) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
