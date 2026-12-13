package com.fays.slixer.data.messaging

import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow

sealed interface MessagingConnectionState {
    data object Disconnected : MessagingConnectionState
    data object Connecting : MessagingConnectionState
    data object Connected : MessagingConnectionState
    data class Failed(val reason: String) : MessagingConnectionState
}

sealed interface MessagingEvent {
    data class Received(val message: Message) : MessagingEvent
    data class Updated(val message: Message) : MessagingEvent
    data class Removed(val accountId: String, val conversationId: String, val messageId: String) : MessagingEvent
    data class ReactionChanged(val messageId: String, val reaction: String) : MessagingEvent
}

interface MessagingTransport {
    val connectionState: Flow<MessagingConnectionState>
    val events: Flow<MessagingEvent>
    suspend fun connect(accountId: String)
    suspend fun disconnect()
    suspend fun subscribe(conversationId: String)
    suspend fun unsubscribe(conversationId: String)
    suspend fun send(message: Message): Result<Message>
    suspend fun edit(accountId: String, messageId: String, body: String): Result<Unit>
    suspend fun delete(accountId: String, messageId: String): Result<Unit>
    suspend fun react(accountId: String, messageId: String, reaction: String): Result<Unit>
    suspend fun syncMissed(accountId: String, conversationId: String, afterEpochMillis: Long?): Result<List<Message>>
}
