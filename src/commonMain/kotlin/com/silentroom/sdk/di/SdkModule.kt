package com.silentroom.sdk.di

import com.silentroom.sdk.api.SilentRoomApi
import com.silentroom.sdk.repository.ChatRepository
import com.silentroom.sdk.repository.ContactRepository
import com.silentroom.sdk.repository.UserRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

fun silentRoomSdkModule(baseUrl: String) = module {
    single { SilentRoomApi(baseUrl) }
    singleOf(::UserRepository)
    singleOf(::ContactRepository)
    singleOf(::ChatRepository)
}
