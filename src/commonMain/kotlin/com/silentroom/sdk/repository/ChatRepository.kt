package com.silentroom.sdk.repository

import com.silentroom.sdk.api.SilentRoomApi
import com.silentroom.sdk.model.MessagePage
import com.silentroom.sdk.model.Room

class ChatRepository(private val api: SilentRoomApi) {

    suspend fun getRooms(): List<Room> = api.getRooms()

    suspend fun getRoom(id: String): Room = api.getRoom(id)

    suspend fun getMessages(roomId: String, page: Int = 1, pageSize: Int = 50): MessagePage =
        api.getMessages(roomId, page, pageSize)
}
