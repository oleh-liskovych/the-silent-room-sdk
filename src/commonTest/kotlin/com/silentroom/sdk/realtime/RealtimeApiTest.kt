package com.silentroom.sdk.realtime

import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.core.InMemoryTokenStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Covers what can be checked without a live server: the state a caller observes before a socket
 * exists, and the "not signed in" path. The connect/reconnect loop itself is exercised against a
 * real backend in the Phase 9 smoke run — no multiplatform mock transport speaks WebSocket.
 */
class RealtimeApiTest {

    private var api: RealtimeApi? = null

    private fun realtime(token: String?): RealtimeApi = RealtimeApi(
        config = ClientConfig(
            baseUrl = "http://localhost:8080",
            tokenStorage = InMemoryTokenStorage(token)
        ),
        tokenProvider = { token }
    ).also { api = it }

    @AfterTest
    fun tearDown() {
        api?.close()
        api = null
    }

    @Test
    fun startsDisconnected() = runTest {
        assertEquals(ConnectionState.Disconnected, realtime("jwt").connectionState.value)
    }

    @Test
    fun reportsThatItCannotConnectWithoutAToken() = runTest {
        val realtime = realtime(token = null)

        realtime.connect()
        val event = realtime.events.first()

        assertEquals(RealtimeEvent.ConnectionFailed("Not signed in"), event)
        assertEquals(ConnectionState.Disconnected, realtime.connectionState.value)
    }

    @Test
    fun disconnectReturnsToTheDisconnectedState() = runTest {
        val realtime = realtime("jwt")

        realtime.connect()
        realtime.disconnect()

        assertEquals(ConnectionState.Disconnected, realtime.connectionState.value)
    }

    @Test
    fun commandsIssuedWhileOfflineAreBufferedRatherThanFailing() = runTest {
        val realtime = realtime("jwt")

        // Nothing is connected; these must queue for the next session instead of throwing.
        realtime.joinRoom("r1")
        realtime.sendMessage("r1", "hi")
        realtime.setTyping("r1")
        realtime.markRead("r1")
    }
}