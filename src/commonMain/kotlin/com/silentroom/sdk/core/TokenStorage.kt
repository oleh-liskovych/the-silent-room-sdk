package com.silentroom.sdk.core

/**
 * Where the access token lives between app launches.
 *
 * Reads and writes are synchronous: every platform implementation is backed by an in-memory cache
 * (localStorage, SharedPreferences) or a fast local lookup (Keychain), so none of them block on
 * network or meaningful disk work.
 */
interface TokenStorage {
    fun read(): String?
    fun write(token: String?)
}

/** Keeps the token for the lifetime of the process only. The default where nothing better exists. */
class InMemoryTokenStorage(initial: String? = null) : TokenStorage {
    private var token: String? = initial
    override fun read(): String? = token
    override fun write(token: String?) {
        this.token = token
    }
}

/** The persistent store for the current platform. */
expect fun defaultTokenStorage(): TokenStorage

/** Key the token is filed under, shared by every platform implementation. */
internal const val TOKEN_KEY: String = "silentroom.access_token"