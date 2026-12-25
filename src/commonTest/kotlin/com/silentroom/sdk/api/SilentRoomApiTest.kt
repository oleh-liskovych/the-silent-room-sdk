package com.silentroom.sdk.api

import com.silentroom.sdk.model.LoginRequest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SilentRoomApiTest {

    private fun apiWith(handler: MockRequestHandler): SilentRoomApi =
        SilentRoomApi(
            baseUrl = "http://test",
            httpClient = HttpClient(MockEngine(handler)) {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
            }
        )

    @Test
    fun signInPostsCredentialsAndParsesToken() = runTest {
        val api = apiWith { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/token", request.url.encodedPath)
            respond(
                content = """{"accessToken":"abc","tokenType":"Bearer","expiresIn":3600}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val token = api.signIn(LoginRequest(email = "john@example.com", password = "secret"))

        assertEquals("abc", token.accessToken)
        assertEquals(3600, token.expiresIn)
    }

    @Test
    fun requestsCarryBearerTokenAfterSetToken() = runTest {
        val api = apiWith { request ->
            assertEquals("Bearer token-123", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                    {"id":"u1","username":"john","displayName":"John",
                     "email":"john@example.com","createdAt":"2026-12-20T10:00:00Z"}
                """.trimIndent(),
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        api.setToken("token-123")

        val me = api.getMe()

        assertEquals("john", me.username)
    }

    @Test
    fun requestsOmitAuthorizationHeaderWithoutToken() = runTest {
        val api = apiWith { request ->
            assertNull(request.headers[HttpHeaders.Authorization])
            respond(
                content = """[]""",
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val contacts = api.getContacts()

        assertEquals(emptyList(), contacts)
    }
}
