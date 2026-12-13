package com.fays.slixer.domain.messaging

import com.fays.slixer.domain.model.Conversation
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface MessagingRepository {
    fun observeMessages(accountId: String, conversationId: String): Flow<List<Message>>
    suspend fun send(message: Message): Result<Message>
    suspend fun edit(accountId: String, messageId: String, body: String): Result<Unit>
    suspend fun delete(accountId: String, messageId: String): Result<Unit>
    suspend fun react(accountId: String, messageId: String, reaction: String): Result<Unit>
    suspend fun open(conversation: Conversation, beforeEpochMillis: Long? = null, limit: Int = 50): Result<List<Message>>
    suspend fun preload(accountId: String, conversationIds: List<String>)
}
