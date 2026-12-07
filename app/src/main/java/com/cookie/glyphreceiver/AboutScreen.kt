package com.cookie.glyphreceiver

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookie.glyphreceiver.services.main.ICON

val NothingFont = FontFamily(
    Font(R.font.ntype82regular, FontWeight.Normal)
)

val NStyleFont = FontFamily(
    Font(R.font.nstyle, FontWeight.Normal)
)

// Shared look, matching the Mirror tab
val CardColor = Color(0xFF1A1A1A)
val LabelColor = Color(0xFF888888)
val NothingRed = Color(0xFFE53935)
val TopCardShape: Shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
val MiddleCardShape: Shape = RoundedCornerShape(4.dp)
val BottomCardShape: Shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)

@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 28.sp,
        fontFamily = NothingFont,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(top = 16.dp)
    )
    Text(
        text = subtitle,
        color = LabelColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
    )
}

@Composable
fun SectionCard(label: String, shape: Shape, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = CardColor)
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(label, color = LabelColor, fontSize = 11.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun BodyText(text: String) {
    Text(text, color = Color.White, fontSize = 14.sp, lineHeight = 21.sp)
}

/** Bottom tab bar in the app's black / white / red style. */
@Composable
fun GlyphTabBar(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.Black).navigationBarsPadding()) {
        HorizontalDivider(color = Color(0xFF222222))
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            tabs.forEachIndexed { i, name ->
                val active = i == selected
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.size(5.dp).background(if (active) NothingRed else Color.Transparent, CircleShape)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        name,
                        color = if (active) Color.White else Color(0xFF555555),
                        fontSize = 12.sp,
                        fontFamily = NothingFont,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        // The toy's own icon, drawn as it appears on the matrix
        Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
            DotMatrix(ICON, Modifier.size(150.dp))
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenTitle("Glyph Receiver", "VERSION 1.2.0 · MIRROR + REMOTE")
        }

        SectionCard("ABOUT", TopCardShape) {
            BodyText("Mirror your PC screen on the Glyph Matrix and use the Glyph Button as a remote.")
        }

        SectionCard("GET STARTED", MiddleCardShape) {
            BodyText(
                "1. Show Glyph Receiver on the Glyph Matrix\n" +
                    "2. Press Start\n" +
                    "3. Run the Glyph Receiver script on your PC"
            )
        }

        SectionCard("DEVELOPER", BottomCardShape) {
            Text(
                "Super Cool Developer (Cookie)",
                color = Color.White,
                fontSize = 18.sp,
                fontFamily = NothingFont,
                textAlign = TextAlign.Start
            )
        }

        Spacer(Modifier.height(20.dp))
    }
}
