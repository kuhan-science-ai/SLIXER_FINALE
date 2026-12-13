package com.fays.slixer.data.messaging

import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseMessagingTransport @Inject constructor(private val api: BackendApi, private val auth: SupabaseAuthRepository) : MessagingTransport {
    private val mutableConnection = MutableStateFlow<MessagingConnectionState>(MessagingConnectionState.Disconnected)
    override val connectionState: Flow<MessagingConnectionState> = mutableConnection.asStateFlow()
    override val events: Flow<MessagingEvent> = kotlinx.coroutines.flow.emptyFlow()

    override suspend fun connect(accountId: String) { mutableConnection.value = MessagingConnectionState.Connected }
    override suspend fun disconnect() { mutableConnection.value = MessagingConnectionState.Disconnected }
    override suspend fun subscribe(conversationId: String) = Unit
    override suspend fun unsubscribe(conversationId: String) = Unit
    override suspend fun send(message: Message): Result<Message> = runCatching {
        val token = auth.accessToken() ?: error("Sign in to send messages.")
        val row = api.send(token, message.conversationId, message.body, message.replyToId)
        message.copy(id = row.id, senderId = row.senderId, senderLabel = row.senderLabel, createdAtEpochMillis = runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(System.currentTimeMillis()), pendingSend = false)
    }
    override suspend fun edit(accountId: String, messageId: String, body: String) = runCatching { api.edit(auth.accessToken() ?: error("Sign in required"), messageId, body) }
    override suspend fun delete(accountId: String, messageId: String) = runCatching { api.delete(auth.accessToken() ?: error("Sign in required"), messageId) }
    override suspend fun react(accountId: String, messageId: String, reaction: String): Result<Unit> = Result.failure(UnsupportedOperationException("Reactions are not available yet"))
    override suspend fun syncMissed(accountId: String, conversationId: String, afterEpochMillis: Long?): Result<List<Message>> = runCatching {
        val token = auth.accessToken() ?: error("Sign in to load messages.")
        api.history(token, conversationId, afterEpochMillis, 100).map { row -> Message(row.id, row.conversationId, accountId, row.senderId, row.senderLabel, row.body, runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(0), row.replyToId, row.editedAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() }) }
    }
}
