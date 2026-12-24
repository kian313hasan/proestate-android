package com.proestate.app.core.network

import com.proestate.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import kotlin.time.Duration.Companion.seconds

object SupabaseClientFactory {

    fun createClient(): SupabaseClient {
        val url = BuildConfig.SUPABASE_URL
        val key = BuildConfig.SUPABASE_ANON_KEY
        require(url.isNotBlank()) { "SUPABASE_URL not set. Add it to local.properties" }
        require(key.isNotBlank()) { "SUPABASE_ANON_KEY not set. Add it to local.properties" }

        return createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key
        ) {
            defaultLogLevel = if (BuildConfig.DEBUG) LogLevel.WARNING else LogLevel.NONE
            requestTimeout = 30.seconds
            install(Auth)
            install(Postgrest)
        }
    }
}
