package com.ascend.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test fun appVersionIsFour() {
        assertEquals("4.0.0", BuildConfig.VERSION_NAME)
    }
}
