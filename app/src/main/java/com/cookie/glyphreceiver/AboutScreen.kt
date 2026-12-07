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
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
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

private class Release(val version: String, val url: String)

private fun versionOf(text: String) = Regex("""\d+(\.\d+)+""").find(text)?.value

/** True when [a] is a higher dotted version than [b]. */
internal fun isNewer(a: String, b: String): Boolean {
    val x = a.split('.').map { it.toIntOrNull() ?: 0 }
    val y = b.split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(x.size, y.size)) {
        val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
        if (d != 0) return d > 0
    }
    return false
}

/** Newest GitHub release (pre-releases included); the version comes from the tag, name or APK file name. */
private fun fetchLatestRelease(): Release? {
    val conn = URL("https://api.github.com/repos/cookiedcdev/Glyph-Receiver/releases?per_page=1")
        .openConnection() as HttpURLConnection
    conn.connectTimeout = 8000
    conn.readTimeout = 8000
    conn.setRequestProperty("Accept", "application/vnd.github+json")
    val json = try { conn.inputStream.bufferedReader().readText() } finally { conn.disconnect() }
    val release = JSONArray(json).optJSONObject(0) ?: return null
    val assets = release.getJSONArray("assets")
    val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
        .firstOrNull { it.getString("name").endsWith(".apk") }
    val version = versionOf(release.optString("tag_name")) ?: versionOf(release.optString("name"))
        ?: apk?.let { versionOf(it.getString("name")) } ?: return null
    return Release(version, apk?.getString("browser_download_url") ?: release.getString("html_url"))
}

@Composable
private fun UpdateCheck() {
    val context = LocalContext.current
    val current = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"
    }
    var status by remember { mutableStateOf("Checking for updates…") }
    var release by remember { mutableStateOf<Release?>(null) }
    LaunchedEffect(Unit) {
        val latest = withContext(Dispatchers.IO) { runCatching { fetchLatestRelease() }.getOrNull() }
        status = when {
            latest == null -> "Couldn't check for updates"
            isNewer(latest.version, current) -> { release = latest; "Version ${latest.version} is out" }
            else -> "You're up to date"
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(status, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        release?.let { r ->
            Text(
                "DOWNLOAD",
                color = NothingRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url))) }
                    .padding(8.dp)
            )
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

        SectionCard("UPDATES", MiddleCardShape) { UpdateCheck() }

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
