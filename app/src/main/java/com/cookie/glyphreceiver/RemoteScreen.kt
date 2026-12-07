package com.cookie.glyphreceiver

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookie.glyphreceiver.services.main.MIC
import com.cookie.glyphreceiver.services.main.MIC_OFF
import com.cookie.glyphreceiver.services.main.NEXT
import com.cookie.glyphreceiver.services.main.PLAY_PAUSE
import kotlinx.coroutines.delay

private const val CONNECTED_WITHIN_MS = 3000L
private val Green = Color(0xFF4CAF50)

@Composable
fun RemoteScreen() {
    val toyActive by ErrorMessages.toyActive.collectAsState()
    val started by ErrorMessages.isStarted.collectAsState()
    val muted by ErrorMessages.muted.collectAsState()
    val lastSeen by ErrorMessages.pcLastSeen.collectAsState()
    val lastAction by ErrorMessages.lastAction.collectAsState()
    val matrix by ErrorMessages.pixelArray.collectAsState()
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    val connected = now - lastSeen < CONNECTED_WITHIN_MS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        ScreenTitle("Glyph Remote", "CONTROL YOUR PC WITH THE GLYPH BUTTON")

        // Live view of the matrix: shows the action icons as you long-press
        Box(Modifier.fillMaxWidth().padding(bottom = 20.dp), contentAlignment = Alignment.Center) {
            DotMatrix(matrix, Modifier.size(190.dp))
        }

        val problem = when {
            !toyActive -> "SHOW GLYPH RECEIVER ON THE GLYPH MATRIX TO USE THE REMOTE"
            !started -> "PRESS START ON THE MIRROR TAB"
            else -> null
        }
        if (problem != null) {
            Text(
                problem,
                color = NothingRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Status as three equal tiles, same card shapes as the Mirror tab
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusTile("PC", if (connected) "ONLINE" else "OFFLINE", if (connected) Green else NothingRed,
                RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            StatusTile("MIC", if (muted) "MUTED" else "LIVE", if (muted) NothingRed else Green, MiddleCardShape)
            StatusTile("LAST", lastLabel(lastAction), Color.White,
                RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
        }

        GestureRow(1, PLAY_PAUSE, "Play / pause", MiddleCardShape) {
            ErrorMessages.outgoing.tryEmit("HOLD_1")
        }
        GestureRow(2, NEXT, "Next track", MiddleCardShape) {
            ErrorMessages.outgoing.tryEmit("HOLD_2")
        }
        GestureRow(3, if (muted) MIC else MIC_OFF, if (muted) "Unmute mic" else "Mute mic", BottomCardShape) {
            ErrorMessages.outgoing.tryEmit("HOLD_3")
        }

        Text(
            "Long-press the Glyph Button, then let go.",
            color = LabelColor,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 16.dp, start = 4.dp)
        )

        Spacer(Modifier.height(20.dp))
    }
}

private fun lastLabel(action: String) = when (action) {
    "HOLD_1" -> "PLAY"
    "HOLD_2" -> "NEXT"
    "HOLD_3" -> "MIC"
    "" -> "—"
    else -> action
}

@Composable
private fun RowScope.StatusTile(label: String, value: String, dot: Color, shape: Shape) {
    Column(
        Modifier.weight(1f).clip(shape).background(CardColor).padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Text(label, color = LabelColor, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(dot, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(value, color = Color.White, fontSize = 15.sp, fontFamily = NothingFont, maxLines = 1)
        }
    }
}

/** One action: its matrix icon, how many long-presses it takes (as dots), and what it does. Tap to test. */
@Composable
private fun GestureRow(presses: Int, icon: IntArray, action: String, shape: Shape, onTest: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .clip(shape)
            .background(CardColor)
            .clickable(onClick = onTest)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DotMatrix(icon, Modifier.size(56.dp), offColor = Color(0xFF262626))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(7.dp)
                            .then(
                                if (i < presses) Modifier.background(Color.White, CircleShape)
                                else Modifier.border(1.dp, Color(0xFF444444), CircleShape)
                            )
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text("LONG-PRESS ×$presses", color = LabelColor, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(action, color = Color.White, fontSize = 18.sp, fontFamily = NothingFont)
        }
        Text("TEST", color = NothingRed, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
    }
}
