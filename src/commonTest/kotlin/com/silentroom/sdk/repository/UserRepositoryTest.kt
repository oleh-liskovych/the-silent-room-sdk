package com.silentroom.sdk.repository

import com.silentroom.sdk.testutil.TOKEN_JSON
import com.silentroom.sdk.testutil.USER_JSON
import com.silentroom.sdk.testutil.apiWith
import com.silentroom.sdk.testutil.requestBodyText
import com.silentroom.sdk.testutil.respondJson
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserRepositoryTest {

    @Test
    fun signUpPostsNewUser() = runTest {
        val repository = UserRepository(apiWith { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/users", request.url.encodedPath)
            assertTrue(requestBodyText(request).contains(""""username":"john""""))
            respondJson(USER_JSON)
        })

        val user = repository.signUp("john", "John", "john@example.com", "secret")

        assertEquals("john", user.username)
        assertEquals("John", user.displayName)
    }

    @Test
    fun signInStoresTokenForSubsequentRequests() = runTest {
        val repository = UserRepository(apiWith { request ->
            when (request.url.encodedPath) {
                "/api/token" -> respondJson(TOKEN_JSON)
                else -> {
                    assertEquals("Bearer abc", request.headers[HttpHeaders.Authorization])
                    respondJson(USER_JSON)
                }
            }
        })

        val token = repository.signIn("john@example.com", "secret")
        val me = repository.getMe()

        assertEquals("abc", token.accessToken)
        assertEquals("u1", me.id)
    }

    @Test
    fun signOutClearsStoredToken() = runTest {
        var signOutCalled = false
        val repository = UserRepository(apiWith { request ->
            if (request.method == HttpMethod.Delete) {
                signOutCalled = true
                respondJson("")
            } else {
                assertNull(request.headers[HttpHeaders.Authorization])
                respondJson(USER_JSON)
            }
        })
        repository.setToken("abc")

        repository.signOut()
        repository.getMe()

        assertTrue(signOutCalled)
    }

    @Test
    fun getUserByUsernameTargetsUsernamePath() = runTest {
        val repository = UserRepository(apiWith { request ->
            assertEquals("/api/users/username/friend", request.url.encodedPath)
            respondJson(USER_JSON)
        })

        val user = repository.getUserByUsername("friend")

        assertEquals("u1", user.id)
    }

    @Test
    fun updateMePutsChangedFields() = runTest {
        val repository = UserRepository(apiWith { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/users/me", request.url.encodedPath)
            assertTrue(requestBodyText(request).contains(""""displayName":"New Name""""))
            respondJson(USER_JSON)
        })

        val user = repository.updateMe(displayName = "New Name")

        assertEquals("john", user.username)
    }
}
