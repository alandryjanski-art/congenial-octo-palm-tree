package com.ascend.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test fun appVersionIsThree() {
        assertEquals("3.0.0", BuildConfig.VERSION_NAME)
    }
}
