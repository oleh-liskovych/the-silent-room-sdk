package com.silentroom.sdk.repository

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.core.ApiException
import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.core.InMemoryTokenStorage
import com.silentroom.sdk.core.TokenStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private fun restApi(
    storage: TokenStorage,
    status: HttpStatusCode = HttpStatusCode.OK,
    body: String = "{}"
): RestApi {
    val engine = MockEngine {
        respond(
            content = ByteReadChannel(body),
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json")
        )
    }
    return RestApi(
        ClientConfig(baseUrl = "http://localhost:8080", tokenStorage = storage),
        engine = engine
    )
}

class UserRepositoryTest {

    @Test
    fun signInPersistsTheToken() = runTest {
        val storage = InMemoryTokenStorage()
        val repository = UserRepository(
            restApi(storage, body = """{"accessToken":"fresh","tokenType":"Bearer","expiresIn":86400}""")
        )

        repository.signIn("ana@x.dev", "pw")

        assertEquals("fresh", storage.read())
    }

    @Test
    fun signOutClearsTheTokenEvenWhenTheBackendCallFails() = runTest {
        val storage = InMemoryTokenStorage("stale")
        val repository = UserRepository(
            restApi(
                storage,
                status = HttpStatusCode.InternalServerError,
                body = """{"error":"internal_error","message":"An internal error occurred"}"""
            )
        )

        assertFailsWith<ApiException.Server> { repository.signOut() }
        assertNull(storage.read())
    }

    @Test
    fun hasTokenReflectsStoredState() = runTest {
        val storage = InMemoryTokenStorage("stored")
        assertEquals(true, UserRepository(restApi(storage)).hasToken())
        assertEquals(false, UserRepository(restApi(InMemoryTokenStorage())).hasToken())
    }
}

class ChatRepositoryTest {

    private val roomJson =
        """{"id":"r1","name":null,"isGroup":false,"members":[],"createdAt":"2026-01-01T00:00:00Z"}"""

    @Test
    fun getDirectRoomReturnsTheRoomWhenOneExists() = runTest {
        val repository = ChatRepository(restApi(InMemoryTokenStorage(), body = roomJson))

        assertNotNull(repository.getDirectRoom("u2"))
    }

    @Test
    fun getDirectRoomReturnsNullWhenTheBackendReports404() = runTest {
        val repository = ChatRepository(
            restApi(
                InMemoryTokenStorage(),
                status = HttpStatusCode.NotFound,
                body = """{"error":"No direct room found with this user"}"""
            )
        )

        assertNull(repository.getDirectRoom("u2"))
    }

    @Test
    fun getDirectRoomStillPropagatesOtherFailures() = runTest {
        val repository = ChatRepository(
            restApi(
                InMemoryTokenStorage(),
                status = HttpStatusCode.Forbidden,
                body = """{"error":"forbidden","message":"Not a member of this room"}"""
            )
        )

        assertFailsWith<ApiException.Forbidden> { repository.getDirectRoom("u2") }
    }
}