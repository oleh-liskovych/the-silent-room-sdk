package com.silentroom.sdk.core

import kotlinx.serialization.Serializable

/**
 * The backend's error body. Most routes answer with `{"error": "...", "message": "..."}`, a few
 * older ones with `{"error": "..."}` only, so both fields are optional.
 */
@Serializable
internal data class ErrorEnvelope(
    val error: String? = null,
    val message: String? = null
)

/**
 * Every failure the SDK surfaces. [code] is the backend's machine-readable `error` field when it
 * sent one, [httpStatus] the status code when the failure came from a response at all.
 */
sealed class ApiException(
    message: String,
    val code: String? = null,
    val httpStatus: Int? = null,
    cause: Throwable? = null
) : Exception(message, cause) {

    /** 400 — the request was malformed or failed validation. */
    class BadRequest(message: String, code: String? = null) : ApiException(message, code, 400)

    /** 401 — no token, expired token, or revoked token. The session should be cleared. */
    class Unauthorized(message: String, code: String? = null) : ApiException(message, code, 401)

    /** 403 — authenticated, but not allowed to touch this resource. */
    class Forbidden(message: String, code: String? = null) : ApiException(message, code, 403)

    /** 404 — no such user, contact, room, or message. */
    class NotFound(message: String, code: String? = null) : ApiException(message, code, 404)

    /** 409 — the resource already exists or the state does not allow the change. */
    class Conflict(message: String, code: String? = null) : ApiException(message, code, 409)

    /** 5xx — the backend failed. */
    class Server(message: String, code: String? = null, httpStatus: Int) :
        ApiException(message, code, httpStatus)

    /** The request never produced a response: no connectivity, DNS failure, timeout. */
    class Network(message: String, cause: Throwable? = null) :
        ApiException(message, null, null, cause)

    /** A response arrived but did not match the expected shape. */
    class Serialization(message: String, cause: Throwable? = null) :
        ApiException(message, null, null, cause)

    /** Anything not covered above. */
    class Unknown(
        message: String,
        code: String? = null,
        httpStatus: Int? = null,
        cause: Throwable? = null
    ) : ApiException(message, code, httpStatus, cause)
}

/** Maps an HTTP status plus whatever the backend sent in the body onto the matching [ApiException]. */
internal fun apiExceptionFor(
    status: Int,
    envelope: ErrorEnvelope?,
    rawBody: String?
): ApiException {
    val code = envelope?.error
    val message = envelope?.message
        ?: envelope?.error
        ?: rawBody?.takeIf { it.isNotBlank() && it.length <= 200 }
        ?: "Request failed with status $status"

    return when (status) {
        400 -> ApiException.BadRequest(message, code)
        401 -> ApiException.Unauthorized(message, code)
        403 -> ApiException.Forbidden(message, code)
        404 -> ApiException.NotFound(message, code)
        409 -> ApiException.Conflict(message, code)
        in 500..599 -> ApiException.Server(message, code, status)
        else -> ApiException.Unknown(message, code, status)
    }
}