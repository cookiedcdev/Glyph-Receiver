package com.cookie.glyphreceiver

import kotlinx.coroutines.flow.MutableStateFlow

object ErrorMessages {

    val error = MutableStateFlow("None")
    val pixels = MutableStateFlow("None")
    val pixelArray = MutableStateFlow<IntArray?>(null)
    val isStarted = MutableStateFlow(false)
    /** True while the toy is the one shown on the matrix; the UDP receiver only runs then. */
    val toyActive = MutableStateFlow(false)
}