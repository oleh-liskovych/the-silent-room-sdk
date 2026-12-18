package com.silentroom.sdk.api

import com.silentroom.sdk.model.Contact
import com.silentroom.sdk.model.CreateUserRequest
import com.silentroom.sdk.model.InvitationResponse
import com.silentroom.sdk.model.InviteRequest
import com.silentroom.sdk.model.LoginRequest
import com.silentroom.sdk.model.MessagePage
import com.silentroom.sdk.model.Room
import com.silentroom.sdk.model.TokenResponse
import com.silentroom.sdk.model.UpdateUserRequest
import com.silentroom.sdk.model.User
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

@Suppress("TooManyFunctions") // flat REST client: one function per endpoint by design
class SilentRoomApi(
    private val baseUrl: String,
    private val httpClient: HttpClient = HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
) {
    private var token: String? = null

    fun setToken(token: String?) {
        this.token = token
    }

    private fun HttpRequestBuilder.authorize() {
        token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    // Auth
    suspend fun signUp(request: CreateUserRequest): User =
        httpClient.post("$baseUrl/api/users") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun signIn(request: LoginRequest): TokenResponse =
        httpClient.post("$baseUrl/api/token") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun signOut() {
        httpClient.delete("$baseUrl/api/token") { authorize() }
    }

    // Users
    suspend fun getMe(): User =
        httpClient.get("$baseUrl/api/users/me") { authorize() }.body()

    suspend fun getUserByUsername(username: String): User =
        httpClient.get("$baseUrl/api/users/username/$username") { authorize() }.body()

    suspend fun updateMe(request: UpdateUserRequest): User =
        httpClient.put("$baseUrl/api/users/me") {
            authorize()
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    // Contacts
    suspend fun getContacts(): List<Contact> =
        httpClient.get("$baseUrl/api/contacts") { authorize() }.body()

    suspend fun getIncomingInvitations(): List<Contact> =
        httpClient.get("$baseUrl/api/contacts/invitations/incoming") { authorize() }.body()

    suspend fun getOutgoingInvitations(): List<Contact> =
        httpClient.get("$baseUrl/api/contacts/invitations/outgoing") { authorize() }.body()

    suspend fun sendInvitation(request: InviteRequest): Contact =
        httpClient.post("$baseUrl/api/contacts/invite") {
            authorize()
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun respondToInvitation(id: String, response: InvitationResponse): Contact =
        httpClient.post("$baseUrl/api/contacts/invitations/$id/respond") {
            authorize()
            contentType(ContentType.Application.Json)
            setBody(response)
        }.body()

    suspend fun removeContact(id: String) {
        httpClient.delete("$baseUrl/api/contacts/$id") { authorize() }
    }

    // Rooms
    suspend fun getRooms(): List<Room> =
        httpClient.get("$baseUrl/api/rooms") { authorize() }.body()

    suspend fun getRoom(id: String): Room =
        httpClient.get("$baseUrl/api/rooms/$id") { authorize() }.body()

    suspend fun getMessages(roomId: String, page: Int = 1, pageSize: Int = 50): MessagePage =
        httpClient.get("$baseUrl/api/rooms/$roomId/messages") {
            authorize()
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.body()
}
