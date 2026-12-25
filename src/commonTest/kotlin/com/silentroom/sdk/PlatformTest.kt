package com.silentroom.sdk

import kotlin.test.Test
import kotlin.test.assertTrue

class PlatformTest {

    @Test
    fun platformExposesNonBlankName() {
        assertTrue(getPlatform().name.isNotBlank())
    }
}
