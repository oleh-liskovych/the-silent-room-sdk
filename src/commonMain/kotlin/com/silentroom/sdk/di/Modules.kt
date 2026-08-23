package com.silentroom.sdk.di

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.core.ClientConfig
import com.silentroom.sdk.repository.ChatRepository
import com.silentroom.sdk.repository.ContactRepository
import com.silentroom.sdk.repository.UserRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

fun apiModule(config: ClientConfig) = module {
    single { RestApi(config) }
    singleOf(::UserRepository)
    singleOf(::ContactRepository)
    singleOf(::ChatRepository)
}