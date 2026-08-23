package com.silentroom.sdk.api

import com.silentroom.sdk.core.ApiException
import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.core.InMemoryTokenStorage
import com.silentroom.sdk.model.CreateUserRequest
import com.silentroom.sdk.model.LoginRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val USER_JSON = """
{"id":"u1","username":"ana","displayName":"Ana","email":"ana@x.dev","createdAt":"2026-01-01T00:00:00Z"}
"""

private class Recorder {
    val requests = mutableListOf<HttpRequestData>()
    val last: HttpRequestData get() = requests.last()
}

/** Builds an API whose transport records requests and replies with [body]. */
private fun api(
    recorder: Recorder,
    baseUrl: String = "http://localhost:8080",
    token: String? = null,
    status: HttpStatusCode = HttpStatusCode.OK,
    body: String = USER_JSON,
    onUnauthorized: () -> Unit = {}
): RestApi {
    val engine = MockEngine { request ->
        recorder.requests += request
        respond(
            content = ByteReadChannel(body),
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json")
        )
    }
    val config = ClientConfig(
        baseUrl = baseUrl,
        tokenStorage = InMemoryTokenStorage(token)
    )
    return RestApi(config, onUnauthorized = onUnauthorized, engine = engine)
}

class RestApiTest {

    @Test
    fun resolvesPathsAgainstTheBaseUrl() = runTest {
        val recorder = Recorder()
        api(recorder).getMe()

        assertEquals("http://localhost:8080/api/users/me", recorder.last.url.toString())
        assertEquals(HttpMethod.Get, recorder.last.method)
    }

    @Test
    fun keepsAPathPrefixFromTheBaseUrl() = runTest {
        val recorder = Recorder()
        api(recorder, baseUrl = "https://host.dev/gateway").getMe()

        assertEquals("https://host.dev/gateway/api/users/me", recorder.last.url.toString())
    }

    @Test
    fun sendsTheBearerTokenWhenOneIsStored() = runTest {
        val recorder = Recorder()
        api(recorder, token = "jwt-123").getMe()

        assertEquals("Bearer jwt-123", recorder.last.headers[HttpHeaders.Authorization])
    }

    @Test
    fun omitsAuthorizationWhenThereIsNoToken() = runTest {
        val recorder = Recorder()
        api(recorder).getMe()

        assertNull(recorder.last.headers[HttpHeaders.Authorization])
    }

    @Test
    fun anAssignedTokenIsSentOnTheNextRequest() = runTest {
        val recorder = Recorder()
        val restApi = api(recorder)
        restApi.token = "assigned"
        restApi.getMe()

        assertEquals("Bearer assigned", recorder.last.headers[HttpHeaders.Authorization])
    }

    @Test
    fun signInReturnsTheTokenResponseWithoutStoringIt() = runTest {
        val recorder = Recorder()
        val restApi = api(
            recorder,
            body = """{"accessToken":"fresh","tokenType":"Bearer","expiresIn":86400}"""
        )
        val response = restApi.signIn(LoginRequest("ana@x.dev", "pw"))

        assertEquals("fresh", response.accessToken)
        assertNull(restApi.token)
    }

    @Test
    fun searchUsersSendsEveryQueryParameter() = runTest {
        val recorder = Recorder()
        api(recorder, body = "[]").searchUsers(query = "an", page = 2, pageSize = 5)

        val url = recorder.last.url
        assertEquals("/api/users", url.encodedPath)
        assertEquals("an", url.parameters["search"])
        assertEquals("2", url.parameters["page"])
        assertEquals("5", url.parameters["pageSize"])
    }

    @Test
    fun searchUsersOmitsTheSearchParameterWhenNoQueryIsGiven() = runTest {
        val recorder = Recorder()
        api(recorder, body = "[]").searchUsers()

        assertNull(recorder.last.url.parameters["search"])
    }

    @Test
    fun deleteProfilePictureUsesDeleteOnTheRightPath() = runTest {
        val recorder = Recorder()
        api(recorder).deleteProfilePicture()

        assertEquals(HttpMethod.Delete, recorder.last.method)
        assertEquals("/api/users/me/profile-picture", recorder.last.url.encodedPath)
    }

    @Test
    fun getDirectRoomTargetsTheDirectRoute() = runTest {
        val recorder = Recorder()
        val room = """{"id":"r1","name":null,"isGroup":false,"members":[],"createdAt":"2026-01-01T00:00:00Z"}"""
        api(recorder, body = room).getDirectRoom("u2")

        assertEquals("/api/rooms/direct/u2", recorder.last.url.encodedPath)
    }

    @Test
    fun getMessagesSendsPagination() = runTest {
        val recorder = Recorder()
        val page = """{"messages":[],"page":3,"pageSize":10,"totalPages":5,"totalCount":42}"""
        val result = api(recorder, body = page).getMessages("r1", page = 3, pageSize = 10)

        assertEquals("/api/rooms/r1/messages", recorder.last.url.encodedPath)
        assertEquals("3", recorder.last.url.parameters["page"])
        assertEquals(42L, result.totalCount)
    }

    @Test
    fun sendsJsonBodiesWithAContentType() = runTest {
        val recorder = Recorder()
        api(recorder).signUp(CreateUserRequest("ana", "Ana", "ana@x.dev", "pw"))

        assertEquals(HttpMethod.Post, recorder.last.method)
        assertTrue(recorder.last.body.contentType.toString().startsWith("application/json"))
    }

    @Test
    fun surfacesTheBackendErrorEnvelope() = runTest {
        val recorder = Recorder()
        val restApi = api(
            recorder,
            status = HttpStatusCode.NotFound,
            body = """{"error":"not_found","message":"User not found"}"""
        )

        val failure = assertFailsWith<ApiException.NotFound> { restApi.getMe() }
        assertEquals("User not found", failure.message)
        assertEquals("not_found", failure.code)
        assertEquals(404, failure.httpStatus)
    }

    @Test
    fun reportsUnauthorizedToTheSessionCallback() = runTest {
        val recorder = Recorder()
        var cleared = false
        val restApi = api(
            recorder,
            token = "stale",
            status = HttpStatusCode.Unauthorized,
            body = """{"error":"Token is not valid or has expired"}""",
            onUnauthorized = { cleared = true }
        )

        assertFailsWith<ApiException.Unauthorized> { restApi.getMe() }
        assertTrue(cleared)
    }

    @Test
    fun mapsServerFailures() = runTest {
        val recorder = Recorder()
        val restApi = api(
            recorder,
            status = HttpStatusCode.InternalServerError,
            body = """{"error":"internal_error","message":"An internal error occurred"}"""
        )

        val failure = assertFailsWith<ApiException.Server> { restApi.getMe() }
        assertEquals(500, failure.httpStatus)
    }
}