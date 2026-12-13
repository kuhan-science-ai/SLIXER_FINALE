package com.fays.slixer.data.messaging

import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.data.backend.BackendApi
import com.fays.slixer.data.backend.BackendMessage
import com.fays.slixer.domain.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.decodeFromString
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseMessagingTransport @Inject constructor(private val api: BackendApi, private val auth: SupabaseAuthRepository) : MessagingTransport {
    private val mutableConnection = MutableStateFlow<MessagingConnectionState>(MessagingConnectionState.Disconnected)
    override val connectionState: Flow<MessagingConnectionState> = mutableConnection.asStateFlow()
    private val mutableEvents = MutableSharedFlow<MessagingEvent>(extraBufferCapacity = 128)
    override val events: Flow<MessagingEvent> = mutableEvents.asSharedFlow()
    private val json = Json { ignoreUnknownKeys = true }
    private val socketClient = OkHttpClient.Builder().pingInterval(25, TimeUnit.SECONDS).build()
    private val heartbeatExecutor = Executors.newSingleThreadScheduledExecutor()
    @Volatile private var heartbeat: ScheduledFuture<*>? = null
    private val subscriptions = linkedSetOf<String>()
    @Volatile private var socket: WebSocket? = null
    @Volatile private var accountId: String? = null
    @Volatile private var accessToken: String? = null
    @Volatile private var joinRef = 0

    override suspend fun connect(accountId: String) {
        this.accountId = accountId
        this.accessToken = auth.accessToken() ?: error("Sign in to connect to realtime.")
        if (socket != null) return
        mutableConnection.value = MessagingConnectionState.Connecting
        val request = Request.Builder().url(api.realtimeUrl()).build()
        socket = socketClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                mutableConnection.value = MessagingConnectionState.Connected
                synchronized(subscriptions) { subscriptions.forEach { join(webSocket, it) } }
                heartbeat?.cancel(false)
                heartbeat = heartbeatExecutor.scheduleAtFixedRate({ webSocket.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${++joinRef}"}""") }, 25, 25, TimeUnit.SECONDS)
            }
            override fun onMessage(webSocket: WebSocket, text: String) { handleRealtime(text) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeat?.cancel(false); heartbeat = null
                socket = null
                mutableConnection.value = MessagingConnectionState.Failed(t.message ?: "Realtime connection failed")
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                heartbeat?.cancel(false); heartbeat = null
                socket = null
                mutableConnection.value = MessagingConnectionState.Disconnected
            }
        })
    }
    override suspend fun disconnect() {
        heartbeat?.cancel(false); heartbeat = null
        socket?.close(1000, "logout")
        socket = null; synchronized(subscriptions) { subscriptions.clear() }
        accountId = null; accessToken = null
        mutableConnection.value = MessagingConnectionState.Disconnected
    }
    override suspend fun subscribe(conversationId: String) {
        synchronized(subscriptions) { subscriptions.add(conversationId) }
        socket?.let { join(it, conversationId) }
    }
    override suspend fun unsubscribe(conversationId: String) {
        synchronized(subscriptions) { subscriptions.remove(conversationId) }
        socket?.send("""{"topic":"realtime:$conversationId","event":"phx_leave","payload":{},"ref":"${++joinRef}"}""")
    }

    private fun join(ws: WebSocket, conversationId: String) {
        val ref = (++joinRef).toString()
        val payload = """{"config":{"broadcast":{"ack":false,"self":false},"presence":{"key":""},"postgres_changes":[{"event":"*","schema":"public","table":"messages","filter":"conversation_id=eq.$conversationId"}]},"access_token":"${accessToken.orEmpty()}"}"""
        ws.send("""{"topic":"realtime:$conversationId","event":"phx_join","payload":$payload,"ref":"$ref","join_ref":"$ref"}""")
    }

    private fun handleRealtime(raw: String) {
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val topic = root["topic"]?.jsonPrimitive?.contentOrNull ?: return
            val payload = root["payload"]?.jsonObject ?: return
            val data = payload["data"]?.jsonObject ?: return
            val operation = data["type"]?.jsonPrimitive?.contentOrNull ?: root["event"]?.jsonPrimitive?.contentOrNull ?: return
            val tableRow = (if (operation == "DELETE") data["old_record"] else data["record"])?.jsonObject ?: return
            if (tableRow.isEmpty()) return
            val row = json.decodeFromJsonElement(BackendMessage.serializer(), tableRow)
            val owner = accountId ?: return
            val message = Message(row.id, row.conversationId, owner, row.senderId, row.senderLabel, row.body, runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(0), row.replyToId, row.editedAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() })
            when (operation) {
                "INSERT" -> mutableEvents.tryEmit(MessagingEvent.Received(message))
                "UPDATE" -> mutableEvents.tryEmit(MessagingEvent.Updated(message))
                "DELETE" -> mutableEvents.tryEmit(MessagingEvent.Removed(owner, topic.removePrefix("realtime:"), row.id))
            }
        }
    }
    override suspend fun send(message: Message): Result<Message> = runCatching {
        val token = auth.accessToken() ?: error("Sign in to send messages.")
        val row = api.send(token, message.conversationId, message.body, message.replyToId)
        message.copy(id = row.id, senderId = row.senderId, senderLabel = row.senderLabel, createdAtEpochMillis = runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(System.currentTimeMillis()), pendingSend = false)
    }
    override suspend fun edit(accountId: String, messageId: String, body: String) = runCatching { api.edit(auth.accessToken() ?: error("Sign in required"), messageId, body) }
    override suspend fun delete(accountId: String, messageId: String) = runCatching { api.delete(auth.accessToken() ?: error("Sign in required"), messageId) }
    override suspend fun react(accountId: String, messageId: String, reaction: String): Result<Unit> = Result.failure(UnsupportedOperationException("Reactions are not available yet"))
    override suspend fun syncMissed(accountId: String, conversationId: String, afterEpochMillis: Long?): Result<List<Message>> = runCatching {
        val token = auth.accessToken() ?: error("Sign in to load messages.")
        api.history(token, conversationId, afterEpochMillis, 100).map { row -> Message(row.id, row.conversationId, accountId, row.senderId, row.senderLabel, row.body, runCatching { java.time.Instant.parse(row.createdAt).toEpochMilli() }.getOrDefault(0), row.replyToId, row.editedAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() }) }
    }
}
