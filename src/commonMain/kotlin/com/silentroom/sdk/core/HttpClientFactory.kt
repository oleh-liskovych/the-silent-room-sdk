package com.silentroom.sdk.core

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.bearerAuth
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

/**
 * Shared JSON configuration. [ignoreUnknownKeys] lets the SDK keep working when the backend adds
 * fields; [explicitNulls] off keeps optional request fields (`UpdateUserRequest`) out of the body
 * entirely instead of sending them as `null`.
 */
internal val jsonFormat: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
    isLenient = true
}

/**
 * Builds the one HTTP client the SDK uses. The engine comes from whichever ktor-client artifact the
 * platform source set brought in.
 *
 * [tokenProvider] is read per request, so a token acquired after construction is picked up without
 * rebuilding the client. [onUnauthorized] fires on every 401 — the session layer uses it to drop a
 * token the backend no longer accepts.
 */
internal fun createHttpClient(
    config: ClientConfig,
    tokenProvider: () -> String?,
    onUnauthorized: () -> Unit = {},
    engine: HttpClientEngine? = null
): HttpClient {
    val setUp: HttpClientConfig<*>.() -> Unit = { configure(config, tokenProvider, onUnauthorized) }
    return if (engine == null) HttpClient(setUp) else HttpClient(engine, setUp)
}

private fun HttpClientConfig<*>.configure(
    config: ClientConfig,
    tokenProvider: () -> String?,
    onUnauthorized: () -> Unit
) {
    expectSuccess = true

    install(ContentNegotiation) {
        json(jsonFormat)
    }

    install(HttpTimeout) {
        requestTimeoutMillis = config.requestTimeoutMillis
    }

    if (config.logging) {
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    println("[SilentRoom] $message")
                }
            }
            level = LogLevel.INFO
        }
    }

    defaultRequest {
        url(config.httpUrl)
        contentType(ContentType.Application.Json)
        tokenProvider()?.let { bearerAuth(it) }
    }

    // Turns Ktor's status exceptions into the SDK's error model, reading the backend's error body.
    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, _ ->
            if (cause is CancellationException) throw cause

            val response = (cause as? ResponseException)?.response
                ?: throw ApiException.Network(cause.message ?: "Network request failed", cause)

            val body = runCatching { response.bodyAsText() }.getOrNull()
            val envelope = body
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { jsonFormat.decodeFromString<ErrorEnvelope>(it) }.getOrNull() }

            if (response.status == HttpStatusCode.Unauthorized) onUnauthorized()

            throw apiExceptionFor(response.status.value, envelope, body)
        }
    }
}