package com.cookie.glyphreceiver

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

object ErrorMessages {

    val error = MutableStateFlow("None")
    val pixels = MutableStateFlow("None")
    val pixelArray = MutableStateFlow<IntArray?>(null)
    val isStarted = MutableStateFlow(false)
    /** True while the toy is the one shown on the matrix; the UDP receiver only runs then. */
    val toyActive = MutableStateFlow(false)

    // Glyph Remote
    /** Mute state as last reported by the PC. */
    val muted = MutableStateFlow(false)
    /** When the PC last sent anything (frame or heartbeat), in ms. */
    val pcLastSeen = MutableStateFlow(0L)
    val lastAction = MutableStateFlow("")
    /** Gestures to send to the PC from the app's Remote tab; the toy service sends them. */
    val outgoing = MutableSharedFlow<String>(extraBufferCapacity = 8)
}