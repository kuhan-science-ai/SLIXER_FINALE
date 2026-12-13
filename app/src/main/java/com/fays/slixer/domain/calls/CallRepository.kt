package com.fays.slixer.domain.calls

import kotlinx.coroutines.flow.Flow

enum class CallKind { VOICE, VIDEO }
sealed interface CallState {
    data object Idle : CallState
    data class Connecting(val callId: String, val kind: CallKind) : CallState
    data class Active(val callId: String, val kind: CallKind, val muted: Boolean, val cameraEnabled: Boolean) : CallState
    data class Failed(val reason: String) : CallState
}

interface CallTransport {
    val state: Flow<CallState>
    suspend fun start(callId: String, kind: CallKind): Result<Unit>
    suspend fun accept(callId: String): Result<Unit>
    suspend fun setMuted(muted: Boolean): Result<Unit>
    suspend fun setCameraEnabled(enabled: Boolean): Result<Unit>
    suspend fun leave(): Result<Unit>
}

interface CallRepository { val state: Flow<CallState>; suspend fun start(callId: String, kind: CallKind): Result<Unit>; suspend fun leave(): Result<Unit> }
