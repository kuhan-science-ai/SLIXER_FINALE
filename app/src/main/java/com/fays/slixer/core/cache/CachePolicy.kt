package com.fays.slixer.core.cache

import com.fays.slixer.domain.model.ConversationScope
import java.util.concurrent.TimeUnit

data class CachePolicy(val memoryTtlMillis: Long, val diskTtlMillis: Long, val maxMemoryMessages: Int) {
    companion object {
        fun forScope(scope: ConversationScope) = when (scope) {
            ConversationScope.ANONYMOUS -> CachePolicy(TimeUnit.MINUTES.toMillis(10), TimeUnit.DAYS.toMillis(3), 250)
            else -> CachePolicy(TimeUnit.MINUTES.toMillis(30), TimeUnit.DAYS.toMillis(30), 500)
        }
    }
}

data class CacheKey(val accountId: String, val conversationId: String) {
    init { require(accountId.isNotBlank() && conversationId.isNotBlank()) }
}

data class CacheMetadata(val fetchedAtEpochMillis: Long, val lastMessageEpochMillis: Long?, val completeHistory: Boolean)

interface CacheInvalidationManager {
    suspend fun clearAccount(accountId: String)
    suspend fun invalidate(key: CacheKey)
}
