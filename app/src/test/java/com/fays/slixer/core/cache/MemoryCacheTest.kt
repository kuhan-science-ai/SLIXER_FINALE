package com.fays.slixer.core.cache

import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoryCacheTest {
    @Test fun accountCleanupRemovesOnlyThatAccountsEntries() = runBlocking {
        var now = 1_000L
        val cache = MemoryCache { now }
        val policy = CachePolicy(100, 1_000, 20)
        val message = Message("m1", "c1", "a1", "u1", "User", "hello", 1_000)
        cache.put(CacheKey("a1", "c1"), listOf(message), policy)
        cache.put(CacheKey("a2", "c1"), listOf(message.copy(accountId = "a2")), policy)
        cache.clearAccount("a1")
        assertNull(cache.get(CacheKey("a1", "c1"), policy))
        assertEquals(1, cache.get(CacheKey("a2", "c1"), policy)?.size)
    }

    @Test fun expiresStaleMemoryEntry() = runBlocking {
        var now = 1_000L
        val cache = MemoryCache { now }
        val key = CacheKey("a", "c")
        val policy = CachePolicy(50, 100, 10)
        cache.put(key, listOf(Message("m", "c", "a", "u", "User", "hello", 1_000)), policy)
        now += 51
        assertNull(cache.get(key, policy))
    }
}
