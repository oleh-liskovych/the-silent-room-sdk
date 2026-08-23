package com.silentroom.sdk.core

import kotlin.concurrent.Volatile

/**
 * The access token, cached in memory over its persistent store.
 *
 * The HTTP client asks for the token on every request; without the cache that would mean a Keychain
 * lookup or an EncryptedSharedPreferences read per call. The store is written through on change, so
 * the token still survives a restart.
 */
internal class TokenHolder(private val storage: TokenStorage) {

    @Volatile
    private var cached: String? = storage.read()

    fun current(): String? = cached

    fun update(token: String?) {
        cached = token
        storage.write(token)
    }
}