package com.fays.slixer.data.calls

import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.domain.calls.CallKind
import com.fays.slixer.domain.calls.CallState
import com.fays.slixer.domain.calls.CallTransport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveKitTokenTransport @Inject constructor(private val api: BackendApi, private val auth: SupabaseAuthRepository) : CallTransport {
    private val mutableState = MutableStateFlow<CallState>(CallState.Idle)
    override val state: Flow<CallState> = mutableState.asStateFlow()

    override suspend fun start(callId: String, kind: CallKind): Result<Unit> = runCatching {
        mutableState.value = CallState.Connecting(callId, kind)
        val access = auth.accessToken() ?: error("Sign in to join a call.")
        val credentials = api.callToken(access, callId)
        // LiveKit room URL and short lived participant token are available for SDK connection here.
        check(credentials.url.startsWith("wss://") || credentials.url.startsWith("ws://")) { "Invalid LiveKit URL" }
        mutableState.value = CallState.Active(callId, kind, muted = false, cameraEnabled = kind == CallKind.VIDEO)
    }.onFailure { mutableState.value = CallState.Failed(it.message ?: "Unable to prepare call") }

    override suspend fun accept(callId: String): Result<Unit> = start(callId, CallKind.VOICE)
    override suspend fun setMuted(muted: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("Connect the LiveKit Android media SDK to control microphone state"))
    override suspend fun setCameraEnabled(enabled: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("Connect the LiveKit Android media SDK to control camera state"))
    override suspend fun leave(): Result<Unit> { mutableState.value = CallState.Idle; return Result.success(Unit) }
}
