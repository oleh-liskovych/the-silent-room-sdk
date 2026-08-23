package com.silentroom.sdk.repository

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.model.CreateUserRequest
import com.silentroom.sdk.model.LoginRequest
import com.silentroom.sdk.model.TokenResponse
import com.silentroom.sdk.model.UpdateUserRequest
import com.silentroom.sdk.model.User

class UserRepository(private val api: RestApi) {

    suspend fun signUp(username: String, displayName: String, email: String, password: String): User =
        api.signUp(CreateUserRequest(username, displayName, email, password))

    /** On success the token is stored, so later calls — and the next app launch — are authorized. */
    suspend fun signIn(email: String, password: String): TokenResponse {
        val response = api.signIn(LoginRequest(email, password))
        api.token = response.accessToken
        return response
    }

    /**
     * Clears the token even when the backend call fails. A revoke that never landed still leaves a
     * token this device should stop using.
     */
    suspend fun signOut() {
        try {
            api.signOut()
        } finally {
            api.token = null
        }
    }

    suspend fun getMe(): User = api.getMe()

    suspend fun getUserByUsername(username: String): User = api.getUserByUsername(username)

    suspend fun searchUsers(query: String? = null, page: Int = 1, pageSize: Int = 20): List<User> =
        api.searchUsers(query, page, pageSize)

    suspend fun updateMe(
        displayName: String? = null,
        email: String? = null,
        password: String? = null
    ): User = api.updateMe(UpdateUserRequest(displayName, email, password))

    suspend fun deleteProfilePicture(): User = api.deleteProfilePicture()

    /** True when a token is on hand — not proof the backend still accepts it. */
    fun hasToken(): Boolean = api.token != null
}