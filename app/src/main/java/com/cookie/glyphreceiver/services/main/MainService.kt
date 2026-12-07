package com.cookie.glyphreceiver.services.main

import android.content.Context
import android.util.Log
import com.nothing.ketchum.GlyphMatrixManager
import com.cookie.glyphreceiver.services.GlyphMatrixService
import com.cookie.glyphreceiver.network.UdpReceiver
import com.cookie.glyphreceiver.AppSettings
import com.cookie.glyphreceiver.ErrorMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val SIZE = 25
private const val MAX = 2047
private const val IDLE_MS = 3000L

// Drawn pixel-for-pixel; scaling the 512px preview drawable down is what made it look dotty
private val ICON_ROWS = listOf(
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "         #######         ",
    "        #       #        ",
    "       #         #       ",
    "      #   #####   #      ",
    "         #     #         ",
    "        #       #        ",
    "           ###           ",
    "          #   #          ",
    "            #            ",
    "           ###           ",
    "            #            ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
    "                         ",
)
private val ICON = IntArray(SIZE * SIZE) { i -> if (ICON_ROWS[i / SIZE][i % SIZE] == '#') MAX else 0 }

/** Accepts 625 raw bytes (0-255, fast) or comma-separated text values (0-2047, legacy). */
internal fun decodeFrame(data: ByteArray): IntArray =
    if (data.size == SIZE * SIZE) IntArray(data.size) { (data[it].toInt() and 0xFF) * MAX / 255 }
    else String(data, Charsets.UTF_8).split(",").mapNotNull { it.trim().toIntOrNull() }.toIntArray()

class MainService : GlyphMatrixService("Main-Service") {

    private lateinit var bgScope: CoroutineScope
    private var udpReceiver: UdpReceiver? = null
    private var udpJob: Job? = null
    private var idleJob: Job? = null
    private var matrixManager: GlyphMatrixManager? = null
    @Volatile private var paused = false

    override fun performOnServiceConnected(context: Context, glyphMatrixManager: GlyphMatrixManager) {
        matrixManager = glyphMatrixManager
        showIcon()

        bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        // React to Start/Stop and port changes while the toy is active, not just on connect
        bgScope.launch {
            combine(ErrorMessages.isStarted, AppSettings.udpPort) { started, _ -> started }
                .collect { started -> if (started) startUdpReceiver() else stopUdpReceiver() }
        }
    }

    override fun performOnServiceDisconnected(context: Context) {
        super.performOnServiceDisconnected(context)
        stopUdpReceiver()
        bgScope.cancel()
        matrixManager = null
    }

    private fun showIcon() {
        matrixManager?.setMatrixFrame(ICON)
    }

    private fun onPacket(data: ByteArray) {
        if (paused) return
        val pixels = decodeFrame(data)
        ErrorMessages.pixelArray.value = pixels
        if (pixels.size != SIZE * SIZE) {
            ErrorMessages.error.value = "Invalid frame size: ${pixels.size}"
            return
        }
        ErrorMessages.error.value = "Receiving"
        matrixManager?.setMatrixFrame(pixels)

        // Fall back to the icon if the sender goes quiet, instead of freezing on the last frame
        idleJob?.cancel()
        idleJob = bgScope.launch {
            delay(IDLE_MS)
            if (!paused) {
                showIcon()
                ErrorMessages.error.value = "Waiting for frames"
            }
        }
    }

    private fun startUdpReceiver() {
        stopUdpReceiver()
        val port = AppSettings.udpPort.value
        ErrorMessages.error.value = "Listening on port $port"
        val receiver = UdpReceiver(port) { data ->
            try {
                onPacket(data)
            } catch (e: Exception) {
                ErrorMessages.error.value = "$e"
                Log.e("ERR", "$e")
            }
        }
        udpReceiver = receiver
        udpJob = bgScope.launch {
            delay(200)
            try {
                receiver.start()
            } catch (e: Exception) {
                ErrorMessages.error.value = "UDPJOB: ${e.message}"
            }
        }
    }

    private fun stopUdpReceiver() {
        udpReceiver?.stop()
        udpJob?.cancel()
        idleJob?.cancel()
        udpReceiver = null
        udpJob = null
        showIcon()
    }

    // Long-press the Glyph Button to freeze/unfreeze the current frame
    override fun onTouchPointLongPress() {
        paused = !paused
        ErrorMessages.error.value = if (paused) "Paused (long-press to resume)" else "Resumed"
        if (paused) idleJob?.cancel()
    }
}
