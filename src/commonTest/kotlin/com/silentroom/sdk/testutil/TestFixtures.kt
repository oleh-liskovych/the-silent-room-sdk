package com.silentroom.sdk.testutil

import com.silentroom.sdk.api.SilentRoomApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal fun apiWith(handler: MockRequestHandler): SilentRoomApi =
    SilentRoomApi(
        baseUrl = "http://test",
        httpClient = HttpClient(MockEngine(handler)) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    )

internal fun MockRequestHandleScope.respondJson(body: String): HttpResponseData =
    respond(
        content = body,
        headers = headersOf(HttpHeaders.ContentType, "application/json")
    )

internal fun requestBodyText(request: HttpRequestData): String =
    (request.body as TextContent).text

internal val USER_JSON = """
    {"id":"u1","username":"john","displayName":"John",
     "email":"john@example.com","createdAt":"2026-12-20T10:00:00Z"}
""".trimIndent()

internal const val TOKEN_JSON =
    """{"accessToken":"abc","tokenType":"Bearer","expiresIn":3600}"""

internal fun contactJson(id: String = "c1", status: String = "ACCEPTED") = """
    {"id":"$id","userId":"u1","contactId":"u2","contactUsername":"friend",
     "contactDisplayName":"Friend","status":"$status",
     "createdAt":"2026-12-20T10:00:00Z"}
""".trimIndent()

internal fun messageJson(id: String = "m1") = """
    {"id":"$id","roomId":"r1","senderId":"u1","senderUsername":"john",
     "senderDisplayName":"John","content":"hi","status":"SENT",
     "createdAt":"2026-12-20T10:00:00Z"}
""".trimIndent()

internal fun roomJson(id: String = "r1") = """
    {"id":"$id","isGroup":false,
     "members":[{"userId":"u1","username":"john","displayName":"John"}],
     "lastMessage":${messageJson()},
     "createdAt":"2026-12-20T10:00:00Z"}
""".trimIndent()

internal fun messagePageJson() = """
    {"messages":[${messageJson()}],
     "page":2,"pageSize":10,"totalPages":5,"totalCount":42}
""".trimIndent()
