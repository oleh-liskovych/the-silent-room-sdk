package com.silentroom.sdk.realtime

import com.silentroom.sdk.model.Message
import kotlinx.serialization.Serializable

/**
 * The wire frame, matching the backend's `WsMessage` exactly. Every field past [type] is optional
 * because one shape carries every command and every event.
 */
@Serializable
internal data class SocketMessage(
    val type: String,
    val roomId: String? = null,
    val content: String? = null,
    val messageId: String? = null,
    val senderId: String? = null,
    val senderUsername: String? = null,
    val senderDisplayName: String? = null,
    val messageType: String? = null,
    val status: String? = null,
    val timestamp: String? = null,
    val error: String? = null
)

/** Commands this client sends. */
internal object Outgoing {
    const val JOIN_ROOM = "JOIN_ROOM"
    const val SEND_MESSAGE = "SEND_MESSAGE"
    const val IS_TYPING = "IS_TYPING"
    const val MESSAGE_READ = "MESSAGE_READ"
}

/** Events the server pushes. */
internal object Incoming {
    const val NEW_MESSAGE = "NEW_MESSAGE"
    const val ROOM_JOINED = "ROOM_JOINED"
    const val IS_TYPING = "IS_TYPING"
    const val MESSAGES_READ = "MESSAGES_READ"
    const val ERROR = "ERROR"
}

/**
 * Maps a wire frame onto a [RealtimeEvent]. A NEW_MESSAGE missing the fields a [Message] needs is
 * reported as [RealtimeEvent.Unknown] rather than being forced into a half-built message.
 */
internal fun SocketMessage.toEvent(): RealtimeEvent = when (type) {
    Incoming.NEW_MESSAGE -> {
        val id = messageId
        val room = roomId
        val sender = senderId
        val text = content
        if (id == null || room == null || sender == null || text == null) {
            RealtimeEvent.Unknown(type)
        } else {
            RealtimeEvent.MessageReceived(
                Message(
                    id = id,
                    roomId = room,
                    senderId = sender,
                    senderUsername = senderUsername.orEmpty(),
                    senderDisplayName = senderDisplayName.orEmpty(),
                    content = text,
                    messageType = messageType ?: "TEXT",
                    status = status ?: "SENT",
                    createdAt = timestamp.orEmpty()
                )
            )
        }
    }

    Incoming.ROOM_JOINED ->
        roomId?.let { RealtimeEvent.RoomJoined(it) } ?: RealtimeEvent.Unknown(type)

    Incoming.IS_TYPING ->
        roomId?.let {
            RealtimeEvent.Typing(it, senderId, senderUsername, senderDisplayName)
        } ?: RealtimeEvent.Unknown(type)

    Incoming.MESSAGES_READ ->
        roomId?.let { RealtimeEvent.MessagesRead(it, senderId) } ?: RealtimeEvent.Unknown(type)

    Incoming.ERROR ->
        RealtimeEvent.ServerError(error ?: "The server reported an error")

    else -> RealtimeEvent.Unknown(type)
}