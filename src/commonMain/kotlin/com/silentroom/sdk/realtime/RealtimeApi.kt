package com.silentroom.sdk.realtime

import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.core.SdkScope
import com.silentroom.sdk.core.jsonFormat
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlin.math.min
import kotlin.random.Random

/**
 * The realtime half of the API: one WebSocket, reconnected as needed, exposed as a state flow and
 * a stream of [RealtimeEvent].
 *
 * Rooms must be joined before the server broadcasts anything for them, and it forgets every
 * membership when a connection drops — so this client remembers what was joined and replays those
 * joins on every reconnect. Callers join once and stay joined.
 *
 * Commands sent while the socket is down are buffered and flushed once it is back.
 */
class RealtimeApi(
    private val config: ClientConfig,
    private val tokenProvider: () -> String?,
    engine: HttpClientEngine? = null,
    private val reconnectDelayMillis: (attempt: Int) -> Long = ::exponentialBackoff
) {
    private val scope = SdkScope()

    private val client: HttpClient = run {
        val setUp: HttpClientConfig<*>.() -> Unit = { install(WebSockets) }
        if (engine == null) HttpClient(setUp) else HttpClient(engine, setUp)
    }

    private val _connectionState = MutableStateFlow(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    /** Rooms to (re)join on every connection. */
    private val joinedRooms = MutableStateFlow<Set<String>>(emptySet())

    private val outbound = Channel<SocketMessage>(capacity = 64)

    private var connectionJob: Job? = null

    /** Opens the socket and keeps it open. Calling it while already connected does nothing. */
    fun connect() {
        if (connectionJob?.isActive == true) return
        connectionJob = scope.launch { runConnectionLoop() }
    }

    /** Closes the socket and stops reconnecting. Joined rooms are remembered for the next [connect]. */
    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        _connectionState.value = ConnectionState.Disconnected
    }

    /**
     * Subscribes to a room's broadcasts. Re-sent automatically after a reconnect, so callers need
     * to join only once.
     */
    suspend fun joinRoom(roomId: String) {
        joinedRooms.update { it + roomId }
        outbound.send(SocketMessage(type = Outgoing.JOIN_ROOM, roomId = roomId))
    }

    /**
     * Stops replaying a join on reconnect. The server has no leave command, so this takes effect on
     * the next reconnection rather than immediately.
     */
    fun leaveRoom(roomId: String) {
        joinedRooms.update { it - roomId }
    }

    /** Posts a message. It comes back as [RealtimeEvent.MessageReceived], to this sender too. */
    suspend fun sendMessage(roomId: String, content: String, messageType: String = "TEXT") {
        outbound.send(
            SocketMessage(
                type = Outgoing.SEND_MESSAGE,
                roomId = roomId,
                content = content,
                messageType = messageType
            )
        )
    }

    /** Signals that this user is typing. The server does not echo it back here. */
    suspend fun setTyping(roomId: String) {
        outbound.send(SocketMessage(type = Outgoing.IS_TYPING, roomId = roomId))
    }

    /** Marks the room's incoming messages read. */
    suspend fun markRead(roomId: String) {
        outbound.send(SocketMessage(type = Outgoing.MESSAGE_READ, roomId = roomId))
    }

    /** Ends the connection and releases the client. The instance cannot be reused afterwards. */
    fun close() {
        disconnect()
        scope.close()
        client.close()
    }

    private suspend fun runConnectionLoop() {
        var attempt = 0
        while (currentCoroutineContext().isActive) {
            val token = tokenProvider()
            if (token == null) {
                _connectionState.value = ConnectionState.Disconnected
                _events.emit(RealtimeEvent.ConnectionFailed("Not signed in"))
                return
            }

            _connectionState.value =
                if (attempt == 0) ConnectionState.Connecting else ConnectionState.Reconnecting

            try {
                client.webSocket(socketUrl(token)) {
                    attempt = 0
                    _connectionState.value = ConnectionState.Connected
                    runSession()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(RealtimeEvent.ConnectionFailed(e.message ?: "The connection failed"))
            }

            if (!currentCoroutineContext().isActive) break

            _connectionState.value = ConnectionState.Reconnecting
            delay(reconnectDelayMillis(attempt))
            attempt++
        }
    }

    /** Runs one connection until it closes: replay joins, pump commands, read events. */
    private suspend fun WebSocketSession.runSession() {
        // Joins go out before anything buffered, so queued sends land in rooms the server has us in.
        joinedRooms.value.forEach { roomId ->
            send(Frame.Text(jsonFormat.encodeToString(SocketMessage(Outgoing.JOIN_ROOM, roomId))))
        }

        val pump = launch {
            for (message in outbound) {
                send(Frame.Text(jsonFormat.encodeToString(message)))
            }
        }

        try {
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    // A frame this client cannot parse is skipped rather than killing the session.
                    runCatching { jsonFormat.decodeFromString<SocketMessage>(frame.readText()) }
                        .getOrNull()
                        ?.let { _events.emit(it.toEvent()) }
                }
            }
        } finally {
            pump.cancel()
        }
    }

    private fun socketUrl(token: String): String = "${config.webSocketUrl}/ws/$token"
}

/**
 * 1s, 2s, 4s … capped at 30s, with jitter so many clients returning after the same outage do not
 * retry in lockstep.
 */
internal fun exponentialBackoff(attempt: Int): Long {
    val base = min(30_000L, 1_000L shl attempt.coerceIn(0, 5))
    val jitter = (base * 0.2).toLong()
    return base - jitter + Random.nextLong(0, 2 * jitter + 1)
}