package com.cookie.glyphreceiver

import com.cookie.glyphreceiver.services.main.decodeFrame
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class DecodeFrameTest {
    @Test fun binaryFrameScalesTo2047() {
        val f = decodeFrame(ByteArray(625) { if (it == 0) 255.toByte() else 0 })
        assertEquals(625, f.size)
        assertEquals(2047, f[0])
        assertEquals(0, f[1])
    }

    @Test fun textFrameStillWorks() {
        assertArrayEquals(intArrayOf(1, 2047, 0), decodeFrame("1, 2047,0".toByteArray()))
    }
}
