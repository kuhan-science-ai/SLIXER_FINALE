package com.fays.slixer.data.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.fays.slixer.domain.auth.AuthRepository
import com.fays.slixer.domain.auth.AuthState
import com.fays.slixer.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

@Serializable private data class AuthRequest(val email: String, val password: String, @SerialName("refresh_token") val refreshToken: String? = null, @SerialName("redirect_to") val redirectTo: String? = null)
@Serializable private data class RecoverRequest(val email: String, @SerialName("redirect_to") val redirectTo: String)
@Serializable private data class OAuthUrlResponse(@SerialName("url") val url: String? = null)
@Serializable private data class AuthUser(val id: String, val email: String? = null)
@Serializable private data class AuthResponse(@SerialName("access_token") val accessToken: String? = null, @SerialName("refresh_token") val refreshToken: String? = null, @SerialName("expires_in") val expiresIn: Long? = null, val user: AuthUser? = null, val msg: String? = null, val message: String? = null, val error_description: String? = null)

@Singleton
class SupabaseAuthRepository @Inject constructor(@ApplicationContext private val context: Context) : AuthRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = OkHttpClient()
    private val oauthClient = OkHttpClient.Builder().followRedirects(false).build()
    private val prefs by lazy {
        val master = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(context, "slixer_auth", master, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    }
    private val mutableState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val state: Flow<AuthState> = mutableState.asStateFlow()
    fun currentAccessToken(): String? = prefs.getString("access_token", null)
    private val base get() = BuildConfig.SLIXER_SUPABASE_URL.trimEnd('/')
    private val key get() = BuildConfig.SLIXER_SUPABASE_ANON_KEY
    private val configured get() = base.isNotBlank() && key.isNotBlank()

    override suspend fun signIn(email: String, password: String) = request("/auth/v1/token?grant_type=password", AuthRequest(email, password))
    suspend fun googleSignInUrl(): Result<String> = runCatching {
        requireConfigured()
        val redirect = "slixer://auth/callback"
        val response = withContext(Dispatchers.IO) {
            val request = Request.Builder().url("$base/auth/v1/authorize?provider=google&redirect_to=${android.net.Uri.encode(redirect)}")
                .header("apikey", key).get().build()
            oauthClient.newCall(request).execute().use { result ->
                val location = result.header("Location")
                if (result.code in 300..399 && !location.isNullOrBlank()) return@use location
                if (!result.isSuccessful) throw IOException("Google sign-in could not start (${result.code})")
                location?.takeIf(String::isNotBlank)
                    ?: json.decodeFromString<OAuthUrlResponse>(result.body?.string().orEmpty()).url
                    ?: throw IOException("Supabase did not return the Google sign-in URL.")
            }
        }
        response
    }
    override suspend fun register(email: String, password: String) = request("/auth/v1/signup?redirect_to=${android.net.Uri.encode("slixer://auth/callback")}", AuthRequest(email, password, redirectTo = "slixer://auth/callback"), allowPendingConfirmation = true)
    override suspend fun requestPasswordReset(email: String): Result<Unit> = runCatching {
        requireConfigured()
        withContext(Dispatchers.IO) { execute("/auth/v1/recover", json.encodeToString(RecoverRequest.serializer(), RecoverRequest(email, "slixer://auth/callback"))) }
    }

    override suspend fun restoreSession(): Result<Unit> = runCatching {
        requireConfigured()
        val refresh = prefs.getString("refresh_token", null) ?: return@runCatching Unit
        val response = withContext(Dispatchers.IO) { execute("/auth/v1/token?grant_type=refresh_token", json.encodeToString(AuthRequest.serializer(), AuthRequest("", "", refresh))) }
        save(response)
    }

    override suspend fun logout() {
        val access = prefs.getString("access_token", null)
        if (access != null && configured) withContext(Dispatchers.IO) { runCatching { execute("/auth/v1/logout", "{}", access) } }
        prefs.edit().clear().apply()
        mutableState.value = AuthState.Unauthenticated
    }

    suspend fun accessToken(): String? {
        val current = prefs.getString("access_token", null)
        val expires = prefs.getLong("expires_at", 0L)
        if (current != null && expires > System.currentTimeMillis() + 30_000) return current
        val refresh = prefs.getString("refresh_token", null) ?: return null
        return runCatching {
            val response = withContext(Dispatchers.IO) { execute("/auth/v1/token?grant_type=refresh_token", json.encodeToString(AuthRequest.serializer(), AuthRequest("", "", refresh))) }
            save(response)
            prefs.getString("access_token", null)
        }.getOrNull()
    }

    suspend fun userId(): String? = accessToken()?.split('.')?.getOrNull(1)?.let { payload ->
        runCatching { org.json.JSONObject(String(android.util.Base64.decode(payload, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)).optString("sub").takeIf(String::isNotBlank) }.getOrNull()
    }

    suspend fun userEmail(): String? = accessToken()?.split('.')?.getOrNull(1)?.let { payload ->
        runCatching { org.json.JSONObject(String(android.util.Base64.decode(payload, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)).optString("email").takeIf(String::isNotBlank) }.getOrNull()
    }

    fun acceptDeepLink(access: String, refresh: String, expiresInSeconds: Long = 3600) {
        val userId = access.split('.').getOrNull(1)?.let { payload -> runCatching { org.json.JSONObject(String(android.util.Base64.decode(payload, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)).optString("sub") }.getOrNull() } ?: return
        val expiresAt = System.currentTimeMillis() + expiresInSeconds * 1000
        prefs.edit().putString("access_token", access).putString("refresh_token", refresh).putLong("expires_at", expiresAt).apply()
        mutableState.value = AuthState.Authenticated(userId, expiresAt)
    }

    private suspend fun request(path: String, body: AuthRequest, allowPendingConfirmation: Boolean = false): Result<Unit> = runCatching {
        requireConfigured()
        val response = withContext(Dispatchers.IO) { execute(path, json.encodeToString(AuthRequest.serializer(), body)) }
        if (allowPendingConfirmation && response.accessToken == null) return@runCatching
        save(response)
    }

    private fun requireConfigured() {
        check(configured) { "Supabase configuration is missing. Set SLIXER_SUPABASE_URL and SLIXER_SUPABASE_ANON_KEY in Gradle properties." }
    }

    private fun execute(path: String, body: String, bearer: String? = null): AuthResponse {
        val request = Request.Builder().url("$base$path").header("apikey", key).header("Content-Type", "application/json").apply { if (bearer != null) header("Authorization", "Bearer $bearer") }.post(body.toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            val decoded = runCatching { json.decodeFromString<AuthResponse>(text) }.getOrNull()
            if (!response.isSuccessful) throw IOException(decoded?.error_description ?: decoded?.msg ?: decoded?.message ?: "Authentication failed (${response.code})")
            return decoded ?: AuthResponse()
        }
    }

    private fun save(response: AuthResponse) {
        val access = response.accessToken ?: error("Supabase did not return a session. Check email confirmation settings.")
        val refresh = response.refreshToken ?: error("Supabase did not return a refresh token.")
        val user = response.user ?: error("Supabase did not return a user.")
        val expiresAt = response.expiresIn?.let { System.currentTimeMillis() + it * 1000 }
        prefs.edit().putString("access_token", access).putString("refresh_token", refresh).putLong("expires_at", expiresAt ?: 0L).apply()
        mutableState.value = AuthState.Authenticated(user.id, expiresAt)
    }
}
