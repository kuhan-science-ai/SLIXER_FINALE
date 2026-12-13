package com.fays.slixer.core.cache

import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MemoryCache(private val clock: () -> Long = System::currentTimeMillis) {
    private data class Entry(val messages: List<Message>, val savedAt: Long)
    private val mutex = Mutex()
    private val entries = LinkedHashMap<CacheKey, Entry>(16, .75f, true)

    suspend fun get(key: CacheKey, policy: CachePolicy): List<Message>? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (clock() - entry.savedAt > policy.memoryTtlMillis) {
            entries.remove(key)
            null
        } else entry.messages
    }

    suspend fun put(key: CacheKey, messages: List<Message>, policy: CachePolicy) = mutex.withLock {
        entries[key] = Entry(messages.sortedBy { it.createdAtEpochMillis }.takeLast(policy.maxMemoryMessages), clock())
        while (entries.size > 10) entries.remove(entries.entries.first().key)
    }

    suspend fun update(key: CacheKey, transform: (List<Message>) -> List<Message>, policy: CachePolicy) = mutex.withLock {
        val current = entries[key]?.messages.orEmpty()
        entries[key] = Entry(transform(current).sortedBy { it.createdAtEpochMillis }.takeLast(policy.maxMemoryMessages), clock())
    }

    suspend fun clearAccount(accountId: String) = mutex.withLock { entries.keys.removeAll { it.accountId == accountId } }
    suspend fun clear() = mutex.withLock { entries.clear() }
}
