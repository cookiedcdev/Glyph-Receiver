package com.cookie.glyphreceiver

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IsNewerTest {
    @Test fun compares() {
        assertTrue(isNewer("1.3.0", "1.2.0"))
        assertTrue(isNewer("1.10", "1.9.9"))
        assertFalse(isNewer("1.2.0", "1.2"))
        assertFalse(isNewer("1.1.9", "1.2.0"))
    }
}
