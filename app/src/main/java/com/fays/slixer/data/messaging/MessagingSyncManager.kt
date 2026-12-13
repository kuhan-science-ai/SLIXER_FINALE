package com.fays.slixer.data.messaging

import com.fays.slixer.core.cache.CacheKey
import com.fays.slixer.core.cache.CachePolicy
import com.fays.slixer.core.cache.MemoryCache
import com.fays.slixer.data.messaging.MessageLocalDataSource
import com.fays.slixer.domain.model.Conversation
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MessagingSyncManager(
    private val transport: MessagingTransport,
    private val local: MessageLocalDataSource,
    private val memory: MemoryCache,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start(accountId: String) {
        scope.launch {
            transport.connect(accountId)
            transport.events.collect { event ->
                when (event) {
                    is MessagingEvent.Received -> cache(event.message)
                    is MessagingEvent.Updated -> cache(event.message)
                    is MessagingEvent.Removed -> {
                        val key = CacheKey(event.accountId, event.conversationId)
                        val existing = memory.get(key, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500)).orEmpty()
                        val updated = existing.filterNot { it.id == event.messageId }
                        memory.put(key, updated, CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500))
                        local.upsert(updated)
                    }
                    is MessagingEvent.ReactionChanged -> Unit // reactions persisted when their backend model is introduced
                }
            }
        }
    }

    suspend fun preload(accountId: String, conversations: List<Conversation>) {
        conversations.take(5).forEach { conversation ->
            val key = CacheKey(accountId, conversation.id)
            transport.syncMissed(accountId, conversation.id, null).getOrNull()?.let { messages ->
                local.upsert(messages); memory.put(key, messages, CachePolicy.forScope(conversation.scope))
            }
        }
    }

    private suspend fun cache(message: Message) {
        if (message.accountId.isBlank() || message.id.isBlank()) return
        val key = CacheKey(message.accountId, message.conversationId)
        val policy = CachePolicy(30 * 60_000L, 30 * 86_400_000L, 500)
        local.upsert(listOf(message))
        memory.update(key, { rows -> (rows.filterNot { it.id == message.id } + message) }, policy)
    }
}
