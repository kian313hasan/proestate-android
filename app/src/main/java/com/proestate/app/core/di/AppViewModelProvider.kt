package com.proestate.app.core.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.proestate.app.ProEstateApplication
import com.proestate.app.ui.screens.auth.AuthViewModel
import com.proestate.app.ui.screens.dashboard.DashboardViewModel
import com.proestate.app.ui.screens.finance.FinanceViewModel
import com.proestate.app.ui.screens.leases.LeaseViewModel
import com.proestate.app.ui.screens.maintenance.MaintenanceViewModel
import com.proestate.app.ui.screens.notifications.NotificationsViewModel
import com.proestate.app.ui.screens.properties.PropertyViewModel
import com.proestate.app.ui.screens.settings.SettingsViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val application = proEstateApplication()
            AuthViewModel(
                authRepository = application.container.authRepository,
                preferencesRepository = application.container.preferencesRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            DashboardViewModel(
                dashboardRepository = application.container.dashboardRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            PropertyViewModel(
                propertyRepository = application.container.propertyRepository,
                operationsRepository = application.container.operationsRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            LeaseViewModel(
                leaseRepository = application.container.leaseRepository,
                propertyRepository = application.container.propertyRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            FinanceViewModel(
                financeRepository = application.container.financeRepository,
                propertyRepository = application.container.propertyRepository,
                leaseRepository = application.container.leaseRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            NotificationsViewModel(
                operationsRepository = application.container.operationsRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            MaintenanceViewModel(
                operationsRepository = application.container.operationsRepository,
                propertyRepository = application.container.propertyRepository
            )
        }
        initializer {
            val application = proEstateApplication()
            SettingsViewModel(
                operationsRepository = application.container.operationsRepository
            )
        }
    }
}

fun CreationExtras.proEstateApplication(): ProEstateApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ProEstateApplication)