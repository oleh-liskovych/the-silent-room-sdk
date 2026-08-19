package com.silentroom.sdk.repository

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.model.*

class ChatRepository(private val api: RestApi) {

    suspend fun getRooms(): List<Room> = api.getRooms()

    suspend fun getRoom(id: String): Room = api.getRoom(id)

    suspend fun getMessages(roomId: String, page: Int = 1, pageSize: Int = 50): MessagePage =
        api.getMessages(roomId, page, pageSize)
}
