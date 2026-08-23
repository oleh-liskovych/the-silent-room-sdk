package com.silentroom.sdk.api

import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.core.TokenHolder
import com.silentroom.sdk.core.createHttpClient
import com.silentroom.sdk.model.Contact
import com.silentroom.sdk.model.CreateUserRequest
import com.silentroom.sdk.model.InviteRequest
import com.silentroom.sdk.model.LoginRequest
import com.silentroom.sdk.model.MessagePage
import com.silentroom.sdk.model.RespondInvitationRequest
import com.silentroom.sdk.model.Room
import com.silentroom.sdk.model.TokenResponse
import com.silentroom.sdk.model.UpdateUserRequest
import com.silentroom.sdk.model.User
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

/**
 * A one-to-one mapping of the backend's HTTP routes. Every call either returns the decoded body or
 * throws an [com.silentroom.sdk.core.ApiException] — no nullable "not found" shortcuts; the
 * repositories layer those on where they read better.
 *
 * Paths are relative on purpose: the shared client resolves them against [ClientConfig.httpUrl], so
 * a base URL carrying a path prefix keeps working. Authorization and Content-Type come from the
 * client's default request, not from the call sites.
 *
 * [engine] exists so tests can drive the API through a mock transport; leave it null in production.
 */
class RestApi(
    config: ClientConfig,
    onUnauthorized: () -> Unit = {},
    engine: HttpClientEngine? = null
) {
    private val tokens = TokenHolder(config.tokenStorage)

    private val client = createHttpClient(
        config = config,
        tokenProvider = { tokens.current() },
        onUnauthorized = onUnauthorized,
        engine = engine
    )

    /** The token sent with every authorized request. Setting it writes through to persistent storage. */
    var token: String?
        get() = tokens.current()
        set(value) = tokens.update(value)

    // ---- Auth ----

    suspend fun signUp(request: CreateUserRequest): User =
        client.post("api/users") { setBody(request) }.body()

    suspend fun signIn(request: LoginRequest): TokenResponse =
        client.post("api/token") { setBody(request) }.body()

    suspend fun signOut() {
        client.delete("api/token")
    }

    // ---- Users ----

    suspend fun getMe(): User =
        client.get("api/users/me").body()

    suspend fun getUserByUsername(username: String): User =
        client.get("api/users/username/$username").body()

    suspend fun searchUsers(query: String? = null, page: Int = 1, pageSize: Int = 20): List<User> =
        client.get("api/users") {
            query?.let { parameter("search", it) }
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.body()

    suspend fun updateMe(request: UpdateUserRequest): User =
        client.put("api/users/me") { setBody(request) }.body()

    suspend fun deleteProfilePicture(): User =
        client.delete("api/users/me/profile-picture").body()

    // ---- Contacts ----

    suspend fun getContacts(): List<Contact> =
        client.get("api/contacts").body()

    suspend fun getIncomingInvitations(): List<Contact> =
        client.get("api/contacts/invitations/incoming").body()

    suspend fun getOutgoingInvitations(): List<Contact> =
        client.get("api/contacts/invitations/outgoing").body()

    suspend fun sendInvitation(request: InviteRequest): Contact =
        client.post("api/contacts/invite") { setBody(request) }.body()

    suspend fun respondToInvitation(id: String, request: RespondInvitationRequest): Contact =
        client.post("api/contacts/invitations/$id/respond") { setBody(request) }.body()

    suspend fun removeContact(id: String) {
        client.delete("api/contacts/$id")
    }

    // ---- Rooms ----

    suspend fun getRooms(): List<Room> =
        client.get("api/rooms").body()

    suspend fun getRoom(id: String): Room =
        client.get("api/rooms/$id").body()

    /** Throws [com.silentroom.sdk.core.ApiException.NotFound] when the two users share no room. */
    suspend fun getDirectRoom(userId: String): Room =
        client.get("api/rooms/direct/$userId").body()

    suspend fun getMessages(roomId: String, page: Int = 1, pageSize: Int = 50): MessagePage =
        client.get("api/rooms/$roomId/messages") {
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.body()

    /** Releases the underlying HTTP client. */
    fun close() {
        client.close()
    }
}