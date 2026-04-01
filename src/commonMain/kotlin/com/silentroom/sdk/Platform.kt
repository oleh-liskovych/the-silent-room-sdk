package com.silentroom.sdk

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
