package com.fays.slixer.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.data.backend.CallCredentials
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CallViewModel @Inject constructor(private val auth: SupabaseAuthRepository, private val api: BackendApi) : ViewModel() {
    private val mutableCredentials = MutableStateFlow<CallCredentials?>(null)
    val credentials = mutableCredentials.asStateFlow()
    private val mutableError = MutableStateFlow<String?>(null)
    val error = mutableError.asStateFlow()
    private val mutableBusy = MutableStateFlow(false)
    val busy = mutableBusy.asStateFlow()

    fun join(conversationId: String) {
        viewModelScope.launch {
            mutableBusy.value = true; mutableError.value = null
            runCatching { api.callToken(auth.accessToken() ?: error("Sign in to call."), conversationId) }
                .onSuccess { mutableCredentials.value = it }
                .onFailure { mutableError.value = it.message ?: "Could not join call." }
            mutableBusy.value = false
        }
    }
    fun leave() { mutableCredentials.value = null; mutableError.value = null }
}
