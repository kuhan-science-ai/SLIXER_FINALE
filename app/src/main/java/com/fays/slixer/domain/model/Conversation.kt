package com.fays.slixer.domain.model

enum class ConversationScope { GENERAL_DM, GENERAL_GROUP, SERVER_CHANNEL, GLOBAL_CHAT, ANONYMOUS }

data class Conversation(
    val id: String,
    val accountId: String,
    val scope: ConversationScope,
    val title: String,
    val lastActivityEpochMillis: Long,
    val unreadCount: Int = 0,
)

data class Message(
    val id: String,
    val conversationId: String,
    val accountId: String,
    val senderId: String,
    val senderLabel: String,
    val body: String,
    val createdAtEpochMillis: Long,
    val replyToId: String? = null,
    val editedAtEpochMillis: Long? = null,
    val pendingSend: Boolean = false,
)
