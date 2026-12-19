package com.fays.slixer.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.data.backend.UserProfile
import com.fays.slixer.data.messaging.MessagingEvent
import com.fays.slixer.data.messaging.SupabaseMessagingTransport
import com.fays.slixer.domain.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

data class HomeMessagesState(val loading: Boolean = true, val conversationId: String? = null, val accountId: String? = null, val email: String? = null, val profile: UserProfile? = null, val profileSaving: Boolean = false, val profileError: String? = null, val messages: List<Message> = emptyList(), val error: String? = null)

@HiltViewModel
class HomeViewModel @Inject constructor(private val auth: SupabaseAuthRepository, private val api: BackendApi, private val realtime: SupabaseMessagingTransport) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeMessagesState())
    val state = mutableState.asStateFlow()
    private var token: String? = null

    init { viewModelScope.launch { initialize() } }

    fun retry() {
        viewModelScope.launch { initialize() }
    }

    private suspend fun initialize() {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        runCatching {
            val access = auth.accessToken() ?: error("Sign in to open Global Chat.")
            val account = auth.userId() ?: error("Session user is missing.")
            val email = auth.userEmail()
            token = access
            val profile = api.profile(access)
            mutableState.value = HomeMessagesState(loading = profile != null, accountId = account, email = email, profile = profile)
            if (profile == null) return@runCatching
            val id = api.globalConversation(access)
            mutableState.value = HomeMessagesState(loading = true, conversationId = id, accountId = account, email = email, profile = profile)
            viewModelScope.launch { realtime.events.collect { event ->
                val message = when (event) { is MessagingEvent.Received -> event.message; is MessagingEvent.Updated -> event.message; else -> null }
                if (message != null && message.conversationId == id) mutableState.value = mutableState.value.copy(messages = (mutableState.value.messages.filterNot { it.id == message.id } + message).sortedBy { it.createdAtEpochMillis })
                if (event is MessagingEvent.Removed && event.conversationId == id) mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.filterNot { it.id == event.messageId })
            } }
            realtime.connect(account)
            realtime.subscribe(id)
            val rows = api.history(access, id, limit = 100).map { row -> Message(row.id, row.conversationId, account, row.senderId, row.senderLabel, row.body, Instant.parse(row.createdAt).toEpochMilli(), row.replyToId, row.editedAt?.let { Instant.parse(it).toEpochMilli() }) }
            mutableState.value = mutableState.value.copy(loading = false, messages = (mutableState.value.messages + rows).distinctBy { it.id }.sortedBy { it.createdAtEpochMillis })
        }.onFailure { mutableState.value = HomeMessagesState(loading = false, error = it.message ?: "Could not load Global Chat") }
    }

    fun saveProfile(username: String, displayName: String) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(profileSaving = true, profileError = null)
            runCatching { api.saveProfile(token ?: error("Your session expired. Please sign in again."), username, displayName) }
                .onSuccess { profile ->
                    mutableState.value = mutableState.value.copy(profile = profile, profileSaving = false)
                    initialize()
                }
                .onFailure { error -> mutableState.value = mutableState.value.copy(profileSaving = false, profileError = error.message ?: "Could not save your profile.") }
        }
    }

    fun send(body: String) {
        val snapshot = mutableState.value
        val id = snapshot.conversationId ?: return
        val account = snapshot.accountId ?: return
        val access = token ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            val pending = Message(UUID.randomUUID().toString(), id, account, account, "You", body.trim(), System.currentTimeMillis(), pendingSend = true)
            mutableState.value = mutableState.value.copy(messages = mutableState.value.messages + pending)
            runCatching { api.send(access, id, body.trim()) }.onSuccess { row ->
                val sent = pending.copy(id = row.id, senderId = row.senderId, senderLabel = row.senderLabel, createdAtEpochMillis = Instant.parse(row.createdAt).toEpochMilli(), pendingSend = false)
                mutableState.value = mutableState.value.copy(messages = (mutableState.value.messages.filterNot { it.id == pending.id || it.id == sent.id } + sent).sortedBy { it.createdAtEpochMillis })
            }.onFailure { error -> mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.filterNot { it.id == pending.id }, error = error.message) }
        }
    }

    fun signOut(onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { realtime.disconnect(); auth.logout() }
            onComplete(result)
        }
    }

    override fun onCleared() { viewModelScope.launch { realtime.disconnect() }; super.onCleared() }
}
