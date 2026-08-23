package com.silentroom.sdk.realtime

import com.silentroom.sdk.model.Message

/** What the socket is doing right now. */
enum class ConnectionState {
    Disconnected,
    Connecting,
    Connected,
    /** The connection dropped and a retry is pending. */
    Reconnecting
}

/** Everything the backend pushes over the socket, in the SDK's own vocabulary. */
sealed class RealtimeEvent {

    /** A message was posted to a room this client has joined — including messages it sent itself. */
    data class MessageReceived(val message: Message) : RealtimeEvent()

    /** The server confirmed a JOIN_ROOM. Until this arrives, the room broadcasts nothing here. */
    data class RoomJoined(val roomId: String) : RealtimeEvent()

    /** Someone else is typing. The server never echoes this back to its sender. */
    data class Typing(
        val roomId: String,
        val userId: String?,
        val username: String? = null,
        val displayName: String? = null
    ) : RealtimeEvent()

    /** Someone else read the room's messages. */
    data class MessagesRead(val roomId: String, val userId: String?) : RealtimeEvent()

    /** The server rejected something — an unknown command, or a room this user cannot join. */
    data class ServerError(val message: String) : RealtimeEvent()

    /** The connection itself failed. A retry follows unless the client was disconnected on purpose. */
    data class ConnectionFailed(val message: String) : RealtimeEvent()

    /** A frame this SDK version does not model. Kept so newer servers do not break older clients. */
    data class Unknown(val type: String) : RealtimeEvent()
}