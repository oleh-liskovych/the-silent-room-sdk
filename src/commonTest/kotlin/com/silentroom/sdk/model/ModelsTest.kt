package com.silentroom.sdk.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun userSurvivesSerializationRoundTrip() {
        val user = User(
            id = "u1",
            username = "john",
            displayName = "John",
            email = "john@example.com",
            profilePictureUrl = null,
            createdAt = "2026-12-20T10:00:00Z"
        )

        val restored = json.decodeFromString<User>(json.encodeToString(User.serializer(), user))

        assertEquals(user, restored)
        assertNull(restored.profilePictureUrl)
    }

    @Test
    fun tokenResponseAppliesDefaultTokenType() {
        val restored = json.decodeFromString<TokenResponse>(
            """{"accessToken":"abc","expiresIn":3600}"""
        )

        assertEquals("Bearer", restored.tokenType)
        assertEquals("abc", restored.accessToken)
    }

    @Test
    fun unknownServerFieldsAreIgnored() {
        val restored = json.decodeFromString<Message>(
            """
            {
              "id": "m1",
              "roomId": "r1",
              "senderId": "u1",
              "senderUsername": "john",
              "senderDisplayName": "John",
              "content": "hi",
              "status": "SENT",
              "createdAt": "2026-12-20T10:00:00Z",
              "someFutureField": true
            }
            """.trimIndent()
        )

        assertEquals("TEXT", restored.messageType)
        assertEquals("hi", restored.content)
    }
}
