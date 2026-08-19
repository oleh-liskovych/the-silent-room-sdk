package com.silentroom.sdk.core

/**
 * The browser's `localStorage`, declared directly so the SDK does not depend on the DOM compat
 * library. Only the three methods the SDK needs are described.
 */
private external interface WebStorage {
    fun getItem(key: String): String?
    fun setItem(key: String, value: String)
    fun removeItem(key: String)
}

private external val localStorage: WebStorage

/** Survives reloads and browser restarts, scoped to the origin the host app is served from. */
class LocalStorageTokenStorage : TokenStorage {

    override fun read(): String? = localStorage.getItem(TOKEN_KEY)

    override fun write(token: String?) {
        if (token == null) localStorage.removeItem(TOKEN_KEY) else localStorage.setItem(TOKEN_KEY, token)
    }
}

private fun localStorageAvailable(): Boolean =
    js("typeof localStorage !== 'undefined' && localStorage !== null")

/** Falls back to memory under Node, where there is no `localStorage`. */
actual fun defaultTokenStorage(): TokenStorage =
    if (localStorageAvailable()) LocalStorageTokenStorage() else InMemoryTokenStorage()
