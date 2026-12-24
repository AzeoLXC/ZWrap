package com.azeolxc.zwrap

import org.junit.Assert.assertEquals
import org.junit.Test

class ScaffoldTest {
    @Test
    fun packageNameIsStable() {
        assertEquals("com.azeolxc.zwrap", BuildConfig.APPLICATION_ID)
    }
}
