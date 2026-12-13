package com.fays.slixer.data.messaging

import com.fays.slixer.domain.model.Message

/** A thin backend boundary; production implementation is intentionally absent until deployment config exists. */
interface MessageRemoteDataSource {
    suspend fun history(accountId: String, conversationId: String, beforeEpochMillis: Long?, limit: Int): Result<List<Message>>
}
