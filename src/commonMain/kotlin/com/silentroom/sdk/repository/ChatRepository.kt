package com.silentroom.sdk.repository

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.core.ApiException
import com.silentroom.sdk.model.MessagePage
import com.silentroom.sdk.model.Room

class ChatRepository(private val api: RestApi) {

    suspend fun getRooms(): List<Room> = api.getRooms()

    suspend fun getRoom(id: String): Room = api.getRoom(id)

    /**
     * The direct room shared with [userId], or null when there is none. The backend answers 404 for
     * "no shared room", which is an ordinary outcome here rather than a failure.
     */
    suspend fun getDirectRoom(userId: String): Room? = try {
        api.getDirectRoom(userId)
    } catch (e: ApiException.NotFound) {
        null
    }

    suspend fun getMessages(roomId: String, page: Int = 1, pageSize: Int = 50): MessagePage =
        api.getMessages(roomId, page, pageSize)
}