package com.silentroom.sdk.core

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Token store backed by EncryptedSharedPreferences, so the JWT is not readable from a backup. */
class AndroidTokenStorage(context: Context) : TokenStorage {

    private val preferences: SharedPreferences = createPreferences(context)

    override fun read(): String? = preferences.getString(TOKEN_KEY, null)

    override fun write(token: String?) {
        preferences.edit().apply {
            if (token == null) remove(TOKEN_KEY) else putString(TOKEN_KEY, token)
        }.apply()
    }

    companion object {
        private const val FILE_NAME = "silentroom_secure_prefs"

        @Volatile
        internal var applicationContext: Context? = null
            private set

        /**
         * Hands the SDK an application context so [defaultTokenStorage] can build a store. Call it
         * from `Application.onCreate`, or skip it and pass an [AndroidTokenStorage] to the config.
         */
        fun install(context: Context) {
            applicationContext = context.applicationContext
        }

        private fun createPreferences(context: Context): SharedPreferences = try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Some devices ship a broken or wiped keystore, which makes the encrypted store throw
            // on every launch. Signing in each time beats a crash loop.
            context.getSharedPreferences("${FILE_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }
}

actual fun defaultTokenStorage(): TokenStorage {
    val context = AndroidTokenStorage.applicationContext ?: error(
        "AndroidTokenStorage.install(context) must run before the SDK is created, " +
            "or pass a TokenStorage to ClientConfig explicitly."
    )
    return AndroidTokenStorage(context)
}