package com.fays.slixer.data.messaging

import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.domain.model.Message
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseMessageRemoteDataSource @Inject constructor(
    private val api: BackendApi,
    private val auth: SupabaseAuthRepository,
) : MessageRemoteDataSource {
    override suspend fun history(accountId: String, conversationId: String, beforeEpochMillis: Long?, limit: Int): Result<List<Message>> = runCatching {
        val token = auth.accessToken() ?: error("Sign in to load messages.")
        api.history(token, conversationId, beforeEpochMillis, limit).map { row ->
            Message(row.id, row.conversationId, accountId, row.senderId, row.senderLabel, row.body, runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(0), row.replyToId, row.editedAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() })
        }
    }
}
