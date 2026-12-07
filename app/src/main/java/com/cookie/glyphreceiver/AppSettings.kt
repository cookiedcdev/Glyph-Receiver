package com.cookie.glyphreceiver

import kotlinx.coroutines.flow.MutableStateFlow

object AppSettings {

    val udpPort = MutableStateFlow(54231)

    /** 0..1, scales every pixel. */
    val brightness = MutableStateFlow(1f)

    /** 1 = linear; higher darkens mid-tones so images read better on the LEDs. */
    val gamma = MutableStateFlow(1f)
}
