package com.fays.slixer.data.messaging

import com.fays.slixer.core.cache.CacheKey
import com.fays.slixer.core.cache.CachePolicy
import com.fays.slixer.core.cache.MemoryCache
import com.fays.slixer.domain.messaging.MessagingRepository
import com.fays.slixer.domain.model.Conversation
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessagingRepositoryImpl @Inject constructor(
    private val transport: MessagingTransport,
    private val local: MessageLocalDataSource,
    private val memory: MemoryCache,
) : MessagingRepository {
    override fun observeMessages(accountId: String, conversationId: String): Flow<List<Message>> = local.observe(accountId, conversationId)

    override suspend fun send(message: Message): Result<Message> {
        val pending = message.copy(pendingSend = true)
        local.upsert(listOf(pending))
        val key = CacheKey(message.accountId, message.conversationId)
        memory.update(key, { (it.filterNot { item -> item.id == message.id } + pending) }, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500))
        return transport.send(message).onSuccess { sent ->
            local.upsert(listOf(sent.copy(pendingSend = false)))
            memory.update(key, { rows -> rows.filterNot { it.id == sent.id } + sent.copy(pendingSend = false) }, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500))
        }
    }

    override suspend fun edit(accountId: String, messageId: String, body: String) = transport.edit(accountId, messageId, body)
    override suspend fun delete(accountId: String, messageId: String) = transport.delete(accountId, messageId)
    override suspend fun react(accountId: String, messageId: String, reaction: String) = transport.react(accountId, messageId, reaction)

    override suspend fun open(conversation: Conversation, beforeEpochMillis: Long?, limit: Int): Result<List<Message>> {
        val key = CacheKey(conversation.accountId, conversation.id)
        val policy = CachePolicy.forScope(conversation.scope)
        val cachedMemory = memory.get(key, policy)
        if (cachedMemory != null && cachedMemory.isNotEmpty()) return Result.success(cachedMemory.takeLast(limit))
        val cachedDisk = local.latest(conversation.accountId, conversation.id, limit)
        if (cachedDisk.isNotEmpty()) {
            memory.put(key, cachedDisk, policy)
            return Result.success(cachedDisk)
        }
        return transport.syncMissed(conversation.accountId, conversation.id, beforeEpochMillis).onSuccess { messages ->
            local.upsert(messages)
            memory.put(key, messages, policy)
        }
    }

    override suspend fun preload(accountId: String, conversationIds: List<String>) {
        conversationIds.distinct().take(5).forEach { id ->
            val key = CacheKey(accountId, id)
            val cached = memory.get(key, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500))
                ?: local.latest(accountId, id, 50).also { rows -> if (rows.isNotEmpty()) memory.put(key, rows, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500)) }
            if (cached.isNullOrEmpty()) transport.syncMissed(accountId, id, null).getOrNull()?.let { rows ->
                local.upsert(rows); memory.put(key, rows, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500))
            }
        }
    }
}
