package com.silentroom.sdk.realtime

import com.silentroom.sdk.core.jsonFormat
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Decodes a frame exactly as the socket loop does, then maps it. */
private fun event(frame: String): RealtimeEvent =
    jsonFormat.decodeFromString<SocketMessage>(frame).toEvent()

class SocketMessageTest {

    @Test
    fun mapsNewMessageOntoAMessage() {
        val frame = """
            {"type":"NEW_MESSAGE","roomId":"r1","content":"hi","messageId":"m1","senderId":"u1",
             "senderUsername":"ana","senderDisplayName":"Ana","messageType":"TEXT","status":"SENT",
             "timestamp":"2026-01-01T10:00:00Z"}
        """.trimIndent()

        val received = assertIs<RealtimeEvent.MessageReceived>(event(frame))
        assertEquals("m1", received.message.id)
        assertEquals("r1", received.message.roomId)
        assertEquals("hi", received.message.content)
        assertEquals("Ana", received.message.senderDisplayName)
        assertEquals("2026-01-01T10:00:00Z", received.message.createdAt)
    }

    @Test
    fun treatsAnIncompleteNewMessageAsUnknown() {
        // No messageId: forcing this into a Message would invent an id that no other client shares.
        val frame = """{"type":"NEW_MESSAGE","roomId":"r1","content":"hi","senderId":"u1"}"""

        assertIs<RealtimeEvent.Unknown>(event(frame))
    }

    @Test
    fun mapsRoomJoined() {
        val joined = assertIs<RealtimeEvent.RoomJoined>(event("""{"type":"ROOM_JOINED","roomId":"r1"}"""))
        assertEquals("r1", joined.roomId)
    }

    @Test
    fun mapsTypingWithWhateverIdentityTheServerRelayed() {
        val frame = """{"type":"IS_TYPING","roomId":"r1","senderId":"u2","senderDisplayName":"Bo"}"""

        val typing = assertIs<RealtimeEvent.Typing>(event(frame))
        assertEquals("u2", typing.userId)
        assertEquals("Bo", typing.displayName)
    }

    @Test
    fun mapsMessagesRead() {
        val read = assertIs<RealtimeEvent.MessagesRead>(
            event("""{"type":"MESSAGES_READ","roomId":"r1","senderId":"u2"}""")
        )
        assertEquals("r1", read.roomId)
        assertEquals("u2", read.userId)
    }

    @Test
    fun mapsServerErrors() {
        val error = assertIs<RealtimeEvent.ServerError>(
            event("""{"type":"ERROR","error":"Not a member of this room"}""")
        )
        assertEquals("Not a member of this room", error.message)
    }

    @Test
    fun reportsUnmodelledTypesRatherThanFailing() {
        val unknown = assertIs<RealtimeEvent.Unknown>(event("""{"type":"MESSAGE_STATUS","roomId":"r1"}"""))
        assertEquals("MESSAGE_STATUS", unknown.type)
    }

    @Test
    fun ignoresFieldsAServerMayAddLater() {
        val frame = """{"type":"ROOM_JOINED","roomId":"r1","somethingNew":true}"""

        assertIs<RealtimeEvent.RoomJoined>(event(frame))
    }

    @Test
    fun encodesCommandsWithoutNullFields() {
        val encoded = jsonFormat.encodeToString(
            SocketMessage(type = Outgoing.SEND_MESSAGE, roomId = "r1", content = "hi")
        )

        assertEquals("""{"type":"SEND_MESSAGE","roomId":"r1","content":"hi"}""", encoded)
    }
}

class BackoffTest {

    @Test
    fun growsWithEachAttemptAndStaysWithinJitter() {
        // 1s, 2s, 4s, 8s, 16s, 32s→capped, each ±20%.
        val expected = listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 30_000L)

        expected.forEachIndexed { attempt, base ->
            val delay = exponentialBackoff(attempt)
            val low = base - (base * 0.2).toLong()
            val high = base + (base * 0.2).toLong()
            assertEquals(
                true,
                delay in low..high,
                "attempt $attempt produced $delay, outside $low..$high"
            )
        }
    }

    @Test
    fun capsFarOutAttempts() {
        val delay = exponentialBackoff(50)
        assertEquals(true, delay <= 36_000L, "expected the cap to hold, got $delay")
    }
}