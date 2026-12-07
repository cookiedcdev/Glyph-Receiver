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
import kotlin.math.pow
import kotlin.math.roundToInt

private const val SIZE = 25
private const val MAX = 2047
private const val IDLE_MS = 3000L
private const val FLASH_MS = 600L
private const val COUNT_WINDOW_MS = 1500L
private const val NO_RELEASE_WINDOW_MS = 4000L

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

/** Centres a small '#' pattern on the 25x25 matrix. */
internal fun glyph(rows: List<String>): IntArray {
    val h = rows.size
    val w = rows.maxOf { it.length }
    val top = (SIZE - h) / 2
    val left = (SIZE - w) / 2
    val out = IntArray(SIZE * SIZE)
    for (r in rows.indices) for (c in rows[r].indices)
        if (rows[r][c] == '#') out[(top + r) * SIZE + left + c] = MAX
    return out
}

internal val ICON = glyph(ICON_ROWS)

internal val PLAY_PAUSE = glyph(listOf(
    "#     ## ##",
    "##    ## ##",
    "###   ## ##",
    "####  ## ##",
    "##### ## ##",
    "####  ## ##",
    "###   ## ##",
    "##    ## ##",
    "#     ## ##",
))

internal val NEXT = glyph(listOf(
    "#    #    #",
    "##   ##   #",
    "###  ###  #",
    "#### #### #",
    "###########",
    "#### #### #",
    "###  ###  #",
    "##   ##   #",
    "#    #    #",
))

private val MIC_ROWS = listOf(
    "      ###      ",
    "     #####     ",
    "     #####     ",
    "     #####     ",
    "     #####     ",
    "     #####     ",
    "   # ##### #   ",
    "   #  ###  #   ",
    "    #     #    ",
    "     #####     ",
    "       #       ",
    "       #       ",
    "     #####     ",
)
internal val MIC = glyph(MIC_ROWS)

// Mic with a diagonal slash; the pixels beside the slash are cleared so it reads at 25x25
internal val MIC_OFF = glyph(MIC_ROWS.mapIndexed { r, row ->
    val slash = r + 1
    String(CharArray(row.length) { c ->
        when (c) {
            slash -> '#'
            slash + 1 -> ' '
            else -> row[c]
        }
    })
})

/** Accepts 625 raw bytes (0-255, fast) or comma-separated text values (0-2047, legacy). */
internal fun decodeFrame(data: ByteArray): IntArray =
    if (data.size == SIZE * SIZE) IntArray(data.size) { (data[it].toInt() and 0xFF) * MAX / 255 }
    else String(data, Charsets.UTF_8).split(",").mapNotNull { it.trim().toIntOrNull() }.toIntArray()

/** Brightness 0..1 and gamma (1 = linear) applied to a 0..2047 frame. */
internal fun applyLevels(frame: IntArray, brightness: Float, gamma: Float): IntArray =
    IntArray(frame.size) { i ->
        val v = frame[i].coerceIn(0, MAX) / MAX.toFloat()
        (v.pow(gamma) * brightness * MAX).roundToInt()
    }

class MainService : GlyphMatrixService("Main-Service") {

    private lateinit var bgScope: CoroutineScope
    private var udpReceiver: UdpReceiver? = null
    private var udpJob: Job? = null
    private var idleJob: Job? = null
    private var matrixManager: GlyphMatrixManager? = null
    @Volatile private var current: IntArray = ICON // last raw frame, before brightness/gamma
    @Volatile private var flashUntil = 0L
    private var flashJob: Job? = null
    @Volatile private var holdStage = 0 // 0 = not holding; 1..3 = which action letting go will send
    private var holdJob: Job? = null
    private var fingerDown = false

    override fun performOnServiceConnected(context: Context, glyphMatrixManager: GlyphMatrixManager) {
        matrixManager = glyphMatrixManager
        ErrorMessages.toyActive.value = true
        showIcon()

        bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        // Redraw when the sliders move, so the change shows even without new frames
        bgScope.launch {
            combine(AppSettings.brightness, AppSettings.gamma) { _, _ -> }.collect { draw(current) }
        }
        // Buttons in the app's Remote tab send through the toy's socket
        bgScope.launch { ErrorMessages.outgoing.collect { sendToPc(it) } }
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
        ErrorMessages.toyActive.value = false
    }

    /** What to show when nothing is streaming: the app icon, or a crossed mic while the PC reports muted. */
    private fun showIcon() = draw(if (ErrorMessages.muted.value) MIC_OFF else ICON)

    /** Shows an action icon briefly, then goes back to what was there. */
    private fun flash(icon: IntArray) {
        val before = current
        flashUntil = System.currentTimeMillis() + FLASH_MS
        draw(icon)
        current = before // keep the real frame so AOD/slider redraws and the restore use it
        flashJob?.cancel()
        flashJob = bgScope.launch {
            delay(FLASH_MS)
            draw(current)
        }
    }

    /** Shows an icon until told otherwise (used while the button is held), keeping the real frame underneath. */
    private fun showOver(icon: IntArray) {
        flashJob?.cancel()
        flashUntil = Long.MAX_VALUE
        val before = current
        draw(icon)
        current = before
    }

    private fun draw(raw: IntArray) {
        current = raw
        val out = applyLevels(raw, AppSettings.brightness.value, AppSettings.gamma.value)
        ErrorMessages.pixelArray.value = out
        matrixManager?.setMatrixFrame(out)
    }

    private fun onPacket(data: ByteArray) {
        if (data.size < 32) { // control messages are short text; frames are 625+ bytes
            val msg = String(data, Charsets.UTF_8)
            if (msg.startsWith("GLYPH_")) {
                onControl(msg)
                return
            }
        }
        ErrorMessages.pcLastSeen.value = System.currentTimeMillis()
        val pixels = decodeFrame(data)
        if (pixels.size != SIZE * SIZE) {
            ErrorMessages.error.value = "Invalid frame size: ${pixels.size}"
            return
        }
        ErrorMessages.error.value = "Receiving"
        if (System.currentTimeMillis() < flashUntil) current = pixels else draw(pixels)

        // Fall back to the icon if the sender goes quiet, instead of freezing on the last frame
        idleJob?.cancel()
        idleJob = bgScope.launch {
            delay(IDLE_MS)
            showIcon()
            ErrorMessages.error.value = "Waiting for frames"
        }
    }

    private fun onControl(msg: String) {
        ErrorMessages.pcLastSeen.value = System.currentTimeMillis()
        when {
            // Quick pair: the PC broadcasts this to find the phone; answering tells it our IP
            msg == "GLYPH_DISCOVER" -> {
                udpReceiver?.reply("GLYPH_HERE".toByteArray())
                ErrorMessages.error.value = "Paired with PC"
            }
            // Remote mode: the PC sends this instead of frames so it can still hear gestures
            msg == "GLYPH_HELLO" -> ErrorMessages.error.value = "Remote connected"
            msg.startsWith("GLYPH_MUTE ") -> {
                val muted = msg.endsWith("1")
                val changed = muted != ErrorMessages.muted.value
                ErrorMessages.muted.value = muted
                if (changed) {
                    if (current === ICON || current === MIC_OFF) showIcon() // update the resting screen
                    flash(if (muted) MIC_OFF else MIC)
                }
            }
        }
    }

    private fun sendToPc(gesture: String) {
        val sent = try {
            udpReceiver?.reply(gesture.toByteArray()) == true
        } catch (e: Exception) {
            false
        }
        ErrorMessages.lastAction.value = gesture
        ErrorMessages.error.value = if (sent) "$gesture sent to PC" else "$gesture: no PC connected"
        when (gesture) {
            "HOLD_1" -> flash(PLAY_PAUSE)
            "HOLD_2" -> flash(NEXT)
            else -> { flashUntil = 0; draw(current) } // HOLD_3 (mute) flashes when the PC confirms the new state
        }
    }

    private fun sendGesture(gesture: String) {
        bgScope.launch { sendToPc(gesture) } // network can't run on the main thread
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

    // A quick press always switches toys (the system unbinds us ~150ms in), and press/release events
    // often don't arrive at all, so actions are picked by counting long-presses: each one steps the
    // matrix to the next action, and after COUNT_WINDOW_MS with no more the one shown is sent.
    private fun holdIcon(stage: Int) = when (stage) {
        1 -> PLAY_PAUSE
        2 -> NEXT
        else -> if (ErrorMessages.muted.value) MIC else MIC_OFF // what the matrix will look like after
    }

    override fun onTouchPointLongPress() {
        holdStage = holdStage % 3 + 1 // 1, 2, 3, then wraps back to 1
        showOver(holdIcon(holdStage))
        // Normally the count window starts on release; if this press never reported going down
        // (it often doesn't), no release will come either, so fall back to a longer timer
        if (fingerDown) holdJob?.cancel() else sendAfter(NO_RELEASE_WINDOW_MS)
    }

    // Finger down again: hold off sending so a long hold can't run out the no-release timer mid-press
    override fun onTouchPointPressed() {
        fingerDown = true
        holdJob?.cancel()
    }

    override fun onTouchPointReleased() {
        fingerDown = false
        if (holdStage > 0) sendAfter(COUNT_WINDOW_MS) // window starts when the finger lifts, not mid-hold
    }

    private fun sendAfter(ms: Long) {
        holdJob?.cancel()
        holdJob = bgScope.launch {
            delay(ms)
            val stage = holdStage
            holdStage = 0
            sendToPc("HOLD_$stage")
        }
    }

    // Always-On Display asks the toy to refresh; redraw whatever is current
    override fun onAod() = draw(current)
}
