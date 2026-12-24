package com.proestate.app.core.di

import android.content.Context
import com.proestate.app.core.network.SupabaseClientFactory
import com.proestate.app.data.local.PreferencesDataStore
import com.proestate.app.data.repository.AuthRepositoryImpl
import com.proestate.app.data.repository.DashboardRepositoryImpl
import com.proestate.app.data.repository.FinanceRepositoryImpl
import com.proestate.app.data.repository.LeaseRepositoryImpl
import com.proestate.app.data.repository.OperationsRepositoryImpl
import com.proestate.app.data.repository.PreferencesRepositoryImpl
import com.proestate.app.data.repository.PropertyRepositoryImpl
import com.proestate.app.domain.repository.AuthRepository
import com.proestate.app.domain.repository.DashboardRepository
import com.proestate.app.domain.repository.FinanceRepository
import com.proestate.app.domain.repository.LeaseRepository
import com.proestate.app.domain.repository.OperationsRepository
import com.proestate.app.domain.repository.PreferencesRepository
import com.proestate.app.domain.repository.PropertyRepository
import io.github.jan.supabase.SupabaseClient

interface AppContainer {
    val supabaseClient: SupabaseClient
    val preferencesDataStore: PreferencesDataStore
    val preferencesRepository: PreferencesRepository
    val authRepository: AuthRepository
    val dashboardRepository: DashboardRepository
    val propertyRepository: PropertyRepository
    val leaseRepository: LeaseRepository
    val financeRepository: FinanceRepository
    val operationsRepository: OperationsRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    override val supabaseClient: SupabaseClient by lazy {
        SupabaseClientFactory.createClient()
    }

    override val preferencesDataStore: PreferencesDataStore by lazy {
        PreferencesDataStore(context)
    }

    override val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepositoryImpl(preferencesDataStore)
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            supabaseClient = supabaseClient,
            preferencesRepository = preferencesRepository
        )
    }

    override val dashboardRepository: DashboardRepository by lazy {
        DashboardRepositoryImpl(supabaseClient)
    }

    override val propertyRepository: PropertyRepository by lazy {
        PropertyRepositoryImpl(supabaseClient)
    }

    override val leaseRepository: LeaseRepository by lazy {
        LeaseRepositoryImpl(supabaseClient)
    }

    override val financeRepository: FinanceRepository by lazy {
        FinanceRepositoryImpl(supabaseClient)
    }

    override val operationsRepository: OperationsRepository by lazy {
        OperationsRepositoryImpl(supabaseClient)
    }
}