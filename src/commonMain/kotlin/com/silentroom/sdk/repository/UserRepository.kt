package com.silentroom.sdk.repository

import com.silentroom.sdk.api.SilentRoomApi
import com.silentroom.sdk.model.CreateUserRequest
import com.silentroom.sdk.model.LoginRequest
import com.silentroom.sdk.model.TokenResponse
import com.silentroom.sdk.model.UpdateUserRequest
import com.silentroom.sdk.model.User

class UserRepository(private val api: SilentRoomApi) {

    suspend fun signUp(username: String, displayName: String, email: String, password: String): User =
        api.signUp(CreateUserRequest(username, displayName, email, password))

    suspend fun signIn(email: String, password: String): TokenResponse {
        val response = api.signIn(LoginRequest(email, password))
        api.setToken(response.accessToken)
        return response
    }

    suspend fun signOut() {
        api.signOut()
        api.setToken(null)
    }

    suspend fun getMe(): User = api.getMe()

    suspend fun getUserByUsername(username: String): User = api.getUserByUsername(username)

    suspend fun updateMe(displayName: String? = null, email: String? = null, password: String? = null): User =
        api.updateMe(UpdateUserRequest(displayName, email, password))

    fun setToken(token: String?) = api.setToken(token)
}
