package com.fays.slixer.data.messaging

import com.fays.slixer.core.database.CachedMessageDao
import com.fays.slixer.core.database.CachedMessageEntity
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MessageLocalDataSource(private val dao: CachedMessageDao) {
    fun observe(accountId: String, conversationId: String): Flow<List<Message>> =
        dao.observe(accountId, conversationId).map { rows -> rows.map { it.toDomain(accountId) } }

    suspend fun latest(accountId: String, conversationId: String, limit: Int): List<Message> =
        dao.latest(accountId, conversationId, limit).asReversed().map { it.toDomain(accountId) }

    suspend fun upsert(messages: List<Message>) = dao.upsert(messages.map(Message::toEntity))
    suspend fun clearAccount(accountId: String) = dao.clearAccount(accountId)
    suspend fun clearConversation(accountId: String, conversationId: String) = dao.clearConversation(accountId, conversationId)
}

private fun Message.toEntity() = CachedMessageEntity(
    storageKey = "$accountId:$conversationId:$id", accountId, conversationId, id, senderId, senderLabel,
    body, createdAtEpochMillis, replyToId, editedAtEpochMillis, pendingSend,
)

private fun CachedMessageEntity.toDomain(accountId: String) = Message(
    id = messageId, conversationId = conversationId, accountId = accountId, senderId = senderId,
    senderLabel = senderLabel, body = body, createdAtEpochMillis = createdAtEpochMillis,
    replyToId = replyToId, editedAtEpochMillis = editedAtEpochMillis, pendingSend = pendingSend,
)
