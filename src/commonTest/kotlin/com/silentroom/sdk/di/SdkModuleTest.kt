package com.silentroom.sdk.di

import com.silentroom.sdk.api.SilentRoomApi
import com.silentroom.sdk.repository.ChatRepository
import com.silentroom.sdk.repository.ContactRepository
import com.silentroom.sdk.repository.UserRepository
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class SdkModuleTest {

    private fun withKoin(block: (Koin) -> Unit) {
        val application = koinApplication {
            modules(silentRoomSdkModule("http://localhost"))
        }
        try {
            block(application.koin)
        } finally {
            application.close()
        }
    }

    @Test
    fun moduleProvidesApiAndAllRepositories() = withKoin { koin ->
        assertNotNull(koin.get<SilentRoomApi>())
        assertNotNull(koin.get<UserRepository>())
        assertNotNull(koin.get<ContactRepository>())
        assertNotNull(koin.get<ChatRepository>())
    }

    @Test
    fun repositoriesAreSingletons() = withKoin { koin ->
        assertSame(koin.get<UserRepository>(), koin.get<UserRepository>())
        assertSame(koin.get<ChatRepository>(), koin.get<ChatRepository>())
    }
}
