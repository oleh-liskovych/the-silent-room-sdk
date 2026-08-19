package com.silentroom.sdk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ApiExceptionTest {

    private fun envelope(body: String): ErrorEnvelope? =
        runCatching { jsonFormat.decodeFromString<ErrorEnvelope>(body) }.getOrNull()

    @Test
    fun mapsStatusesToTypedFailures() {
        assertIs<ApiException.BadRequest>(apiExceptionFor(400, null, null))
        assertIs<ApiException.Unauthorized>(apiExceptionFor(401, null, null))
        assertIs<ApiException.Forbidden>(apiExceptionFor(403, null, null))
        assertIs<ApiException.NotFound>(apiExceptionFor(404, null, null))
        assertIs<ApiException.Conflict>(apiExceptionFor(409, null, null))
        assertIs<ApiException.Server>(apiExceptionFor(503, null, null))
        assertIs<ApiException.Unknown>(apiExceptionFor(418, null, null))
    }

    @Test
    fun prefersBackendMessageAndCode() {
        // The shape ContactRoutes and TokenRoutes answer with.
        val body = """{"error":"unauthorized","message":"Invalid email or password"}"""
        val failure = apiExceptionFor(401, envelope(body), body)

        assertEquals("Invalid email or password", failure.message)
        assertEquals("unauthorized", failure.code)
        assertEquals(401, failure.httpStatus)
    }

    @Test
    fun fallsBackToErrorFieldWhenMessageIsAbsent() {
        // The shape UserRoutes and ChatRoutes still answer with.
        val body = """{"error":"User not found"}"""
        val failure = apiExceptionFor(404, envelope(body), body)

        assertEquals("User not found", failure.message)
        assertEquals("User not found", failure.code)
    }

    @Test
    fun survivesABodyThatIsNotTheErrorEnvelope() {
        val body = "<html>502 Bad Gateway</html>"
        val failure = apiExceptionFor(502, envelope(body), body)

        assertIs<ApiException.Server>(failure)
        assertEquals(body, failure.message)
    }

    @Test
    fun ignoresAnOversizedBodyInTheMessage() {
        val body = "x".repeat(5000)
        val failure = apiExceptionFor(500, null, body)

        assertEquals("Request failed with status 500", failure.message)
    }

    @Test
    fun unauthorizedCarriesStatusForSessionHandling() {
        val failure = apiExceptionFor(401, null, null)
        assertTrue(failure is ApiException.Unauthorized && failure.httpStatus == 401)
    }
}