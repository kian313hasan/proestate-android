package com.proestate.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.proestate.app.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "proestate_prefs")

class PreferencesDataStore(private val context: Context) {

    companion object {
        private val KEY_ACTIVE_ORG_ID = stringPreferencesKey("active_org_id")
        private val KEY_ACTIVE_ORG_NAME = stringPreferencesKey("active_org_name")
        private val KEY_ACTIVE_ORG_ROLE = stringPreferencesKey("active_org_role")
        private val KEY_ACTIVE_ORG_CURRENCY = stringPreferencesKey("active_org_currency")
    }

    val activeOrganizationId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ORG_ID]
    }

    val activeOrganizationName: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ORG_NAME]
    }

    val activeUserRole: Flow<UserRole?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ORG_ROLE]?.let {
            runCatching { UserRole.valueOf(it) }.getOrNull()
        }
    }

    val activeCurrency: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ORG_CURRENCY] ?: "USD"
    }

    suspend fun saveActiveOrganization(
        orgId: String,
        orgName: String,
        role: UserRole,
        currency: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_ORG_ID] = orgId
            prefs[KEY_ACTIVE_ORG_NAME] = orgName
            prefs[KEY_ACTIVE_ORG_ROLE] = role.name
            prefs[KEY_ACTIVE_ORG_CURRENCY] = currency
        }
    }

    suspend fun clearActiveSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_ACTIVE_ORG_ID)
            prefs.remove(KEY_ACTIVE_ORG_NAME)
            prefs.remove(KEY_ACTIVE_ORG_ROLE)
            prefs.remove(KEY_ACTIVE_ORG_CURRENCY)
        }
    }
}