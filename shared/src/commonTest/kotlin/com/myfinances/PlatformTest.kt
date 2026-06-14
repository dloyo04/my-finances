package com.myfinances

import kotlin.test.Test
import kotlin.test.assertTrue

class PlatformTest {

    @Test
    fun platformName_isNotEmpty() {
        val name = platformName()
        assertTrue(name.isNotEmpty(), "platformName() should return a non-empty string")
    }
}
