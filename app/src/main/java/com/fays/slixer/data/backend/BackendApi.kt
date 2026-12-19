package com.fays.slixer.data.backend

import com.fays.slixer.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Serializable data class BackendMessage(@SerialName("id") val id: String, @SerialName("conversation_id") val conversationId: String, @SerialName("sender_id") val senderId: String, @SerialName("sender_label") val senderLabel: String, val body: String, @SerialName("created_at") val createdAt: String, @SerialName("reply_to_id") val replyToId: String? = null, @SerialName("edited_at") val editedAt: String? = null)
@Serializable private data class MessageList(val messages: List<BackendMessage>)
@Serializable private data class SingleMessage(val message: BackendMessage)
@Serializable private data class SendMessage(@SerialName("conversation_id") val conversationId: String, val body: String, @SerialName("reply_to_id") val replyToId: String? = null)
@Serializable private data class EditMessage(val body: String)
@Serializable data class CallCredentials(val url: String, val token: String, val room: String)
@Serializable private data class CallRequest(@SerialName("conversation_id") val conversationId: String)
@Serializable private data class ConversationResponse(@SerialName("conversation_id") val conversationId: String)
@Serializable data class UserProfile(val username: String, @SerialName("display_name") val displayName: String)
@Serializable private data class ProfileResponse(val profile: UserProfile? = null)
@Serializable private data class SaveProfileRequest(val username: String, @SerialName("display_name") val displayName: String)
@Serializable private data class ApiError(val error: String)

@Singleton
class BackendApi @Inject constructor() {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val base = BuildConfig.SLIXER_API_URL.trimEnd('/')
    val available get() = base.isNotBlank()

    suspend fun history(accessToken: String, conversationId: String, before: Long? = null, limit: Int = 50): List<BackendMessage> =
        decode("/v1/messages?conversation_id=$conversationId&limit=$limit${before?.let { "&before=$it" } ?: ""}", accessToken, method = "GET")

    suspend fun send(accessToken: String, conversationId: String, body: String, replyToId: String? = null): BackendMessage =
        decode("/v1/messages", accessToken, json.encodeToString(SendMessage.serializer(), SendMessage(conversationId, body, replyToId)), "POST")

    suspend fun edit(accessToken: String, messageId: String, body: String) { request("/v1/messages/$messageId", accessToken, json.encodeToString(EditMessage.serializer(), EditMessage(body)), "PUT") }
    suspend fun delete(accessToken: String, messageId: String) { request("/v1/messages/$messageId", accessToken, "{}", "DELETE") }
    suspend fun callToken(accessToken: String, conversationId: String): CallCredentials = decode("/v1/calls/token", accessToken, json.encodeToString(CallRequest.serializer(), CallRequest(conversationId)), "POST")
    suspend fun globalConversation(accessToken: String): String = decode<ConversationResponse>("/v1/conversations/global", accessToken, "{}", "POST").conversationId

    suspend fun profile(accessToken: String): UserProfile? = decode<ProfileResponse>("/v1/profile", accessToken, method = "GET").profile

    suspend fun saveProfile(accessToken: String, username: String, displayName: String): UserProfile =
        decode<ProfileResponse>("/v1/profile", accessToken, json.encodeToString(SaveProfileRequest.serializer(), SaveProfileRequest(username, displayName)), "PUT").profile
            ?: error("Profile was not returned after saving.")

    private suspend inline fun <reified T> decode(path: String, token: String, body: String? = null, method: String = "POST"): T {
        val text = request(path, token, body, method)
        return json.decodeFromString<T>(text)
    }

    fun realtimeUrl(): String = BuildConfig.SLIXER_SUPABASE_URL.trimEnd('/').replaceFirst("https://", "wss://").replaceFirst("http://", "ws://") + "/realtime/v1/websocket?apikey=${BuildConfig.SLIXER_SUPABASE_ANON_KEY}&vsn=1.0.0"

    private suspend fun request(path: String, token: String, body: String?, method: String): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        check(available) { "SLIXER_API_URL is not configured." }
        val builder = Request.Builder().url("$base$path").header("Authorization", "Bearer $token").header("Content-Type", "application/json")
        if (method == "GET") builder.get() else if (method == "DELETE") builder.delete() else builder.method(method, (body ?: "{}").toRequestBody("application/json".toMediaType()))
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(runCatching { json.decodeFromString<ApiError>(text).error }.getOrElse { "Backend request failed (${response.code})" })
            text
        }
    }
}
