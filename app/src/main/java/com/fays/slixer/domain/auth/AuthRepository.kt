package com.fays.slixer.domain.auth

import kotlinx.coroutines.flow.Flow

sealed interface AuthState {
    data object Unauthenticated : AuthState
    data object Authenticating : AuthState
    data class Authenticated(val accountId: String, val expiresAtEpochMillis: Long?) : AuthState
    data class Error(val message: String) : AuthState
}

interface AuthRepository {
    val state: Flow<AuthState>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun register(email: String, password: String): Result<Unit>
    suspend fun requestPasswordReset(email: String): Result<Unit>
    suspend fun restoreSession(): Result<Unit>
    suspend fun logout()
}
