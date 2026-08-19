package com.silentroom.sdk.di

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.repository.ChatRepository
import com.silentroom.sdk.repository.ContactRepository
import com.silentroom.sdk.repository.UserRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

fun apiModule(baseUrl: String) = module {
    single { RestApi(baseUrl) }
    singleOf(::UserRepository)
    singleOf(::ContactRepository)
    singleOf(::ChatRepository)
}
