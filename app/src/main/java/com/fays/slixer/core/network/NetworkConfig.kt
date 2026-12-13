package com.fays.slixer.core.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** No URL or credential is bundled: the deployment supplies the backend endpoint at build/runtime. */
data class NetworkConfig(val baseUrl: String?, val connectTimeoutSeconds: Long = 15, val readTimeoutSeconds: Long = 30)

fun createHttpClient(config: NetworkConfig, tokenProvider: suspend () -> String?): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(config.connectTimeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(config.readTimeoutSeconds, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder().apply {
                // Authenticated requests are constructed by the repository with the current Supabase token.
            }.build()
            chain.proceed(request)
        }
        .build()
