package com.silentroom.sdk.repository

import com.silentroom.sdk.testutil.apiWith
import com.silentroom.sdk.testutil.messagePageJson
import com.silentroom.sdk.testutil.respondJson
import com.silentroom.sdk.testutil.roomJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class ChatRepositoryTest {

    @Test
    fun getRoomsParsesRoomsWithMembersAndLastMessage() = runTest {
        val repository = ChatRepository(apiWith { request ->
            assertEquals("/api/rooms", request.url.encodedPath)
            respondJson("[${roomJson()}]")
        })

        val rooms = repository.getRooms()

        val room = rooms.single()
        assertFalse(room.isGroup)
        assertEquals("john", room.members.single().username)
        assertEquals("hi", assertNotNull(room.lastMessage).content)
    }

    @Test
    fun getRoomTargetsRoomPath() = runTest {
        val repository = ChatRepository(apiWith { request ->
            assertEquals("/api/rooms/r1", request.url.encodedPath)
            respondJson(roomJson())
        })

        val room = repository.getRoom("r1")

        assertEquals("r1", room.id)
    }

    @Test
    fun getMessagesPassesPagingParameters() = runTest {
        val repository = ChatRepository(apiWith { request ->
            assertEquals("/api/rooms/r1/messages", request.url.encodedPath)
            assertEquals("2", request.url.parameters["page"])
            assertEquals("10", request.url.parameters["pageSize"])
            respondJson(messagePageJson())
        })

        val page = repository.getMessages("r1", page = 2, pageSize = 10)

        assertEquals(2, page.page)
        assertEquals(42, page.totalCount)
        assertEquals("m1", page.messages.single().id)
    }

    @Test
    fun getMessagesUsesDefaultPaging() = runTest {
        val repository = ChatRepository(apiWith { request ->
            assertEquals("1", request.url.parameters["page"])
            assertEquals("50", request.url.parameters["pageSize"])
            respondJson(messagePageJson())
        })

        val page = repository.getMessages("r1")

        assertEquals(5, page.totalPages)
    }
}
