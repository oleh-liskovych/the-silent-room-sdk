package com.silentroom.sdk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ClientConfigTest {

    private fun config(baseUrl: String) =
        ClientConfig(baseUrl = baseUrl, tokenStorage = InMemoryTokenStorage())

    @Test
    fun addsTrailingSlashToHttpUrl() {
        assertEquals("http://localhost:8080/", config("http://localhost:8080").httpUrl)
    }

    @Test
    fun collapsesRepeatedTrailingSlashes() {
        assertEquals("http://localhost:8080/", config("http://localhost:8080///").httpUrl)
    }

    @Test
    fun derivesWebSocketUrlFromScheme() {
        assertEquals("ws://localhost:8080", config("http://localhost:8080").webSocketUrl)
        assertEquals("wss://api.silentroom.app", config("https://api.silentroom.app/").webSocketUrl)
    }

    @Test
    fun keepsPathPrefixInBothUrls() {
        val c = config("https://host.dev/gateway")
        assertEquals("https://host.dev/gateway/", c.httpUrl)
        assertEquals("wss://host.dev/gateway", c.webSocketUrl)
    }

    @Test
    fun rejectsBlankBaseUrl() {
        assertFailsWith<IllegalArgumentException> { config("   ") }
    }

    @Test
    fun inMemoryStorageRoundTrips() {
        val storage = InMemoryTokenStorage()
        assertNull(storage.read())
        storage.write("jwt")
        assertEquals("jwt", storage.read())
        storage.write(null)
        assertNull(storage.read())
    }
}