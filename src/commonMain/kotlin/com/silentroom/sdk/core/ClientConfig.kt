package com.silentroom.sdk.core

/**
 * Everything the SDK needs to reach a backend.
 *
 * [tokenStorage] defaults to the platform's persistent store — localStorage on the web, the
 * Keychain on iOS, EncryptedSharedPreferences on Android. The Android default requires
 * `AndroidTokenStorage.install(context)` to have run first; pass a storage explicitly to avoid that.
 */
data class ClientConfig(
    val baseUrl: String,
    val tokenStorage: TokenStorage = defaultTokenStorage(),
    val logging: Boolean = false,
    /**
     * Applies to the request as a whole. Connect and socket timeouts are deliberately absent:
     * the JS engine does not support them.
     */
    val requestTimeoutMillis: Long = 30_000
) {
    init {
        require(baseUrl.isNotBlank()) { "baseUrl must not be blank" }
    }

    /** [baseUrl] with exactly one trailing slash, so relative request paths resolve predictably. */
    val httpUrl: String = baseUrl.trim().trimEnd('/') + "/"

    /** ws(s):// origin derived from [baseUrl], with no trailing slash. Used by the realtime client. */
    val webSocketUrl: String = httpUrl.trimEnd('/')
        .replaceFirst("https://", "wss://")
        .replaceFirst("http://", "ws://")
}