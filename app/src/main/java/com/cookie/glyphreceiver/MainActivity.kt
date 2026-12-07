package com.cookie.glyphreceiver

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.DesktopAccessDisabled
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookie.glyphreceiver.network.UdpReceiver
import com.cookie.glyphreceiver.ui.theme.NothingAndroidSDKDemoTheme
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NothingAndroidSDKDemoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    UdpScreen(
                        onNavigateToAbout = {
                            startActivity(Intent(this, PageTwoActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UdpScreen(onNavigateToAbout: () -> Unit = {}) {
    val error by ErrorMessages.error.collectAsState()
    val pixelArray by ErrorMessages.pixelArray.collectAsState()
    val frameData = remember { mutableStateOf<IntArray?>(null) }
    val scope = rememberCoroutineScope()
    var portText by remember { mutableStateOf(AppSettings.udpPort.value.toString()) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(pixelArray) {
        if (pixelArray != null && pixelArray!!.size == 625) {
            frameData.value = pixelArray
        } else if (pixelArray != null) {
            ErrorMessages.error.value = "Invalid pixel array size: ${pixelArray!!.size}"
        }
    }

    val context = LocalContext.current
    val battery by produceState(initialValue = getBatteryLevel(context)) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                value = getBatteryLevel(ctx)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        awaitDispose { context.unregisterReceiver(receiver) }
    }
    val uptimeSeconds by produceState(initialValue = 0, key1 = isRunning) {
        while (true) {
            if (isRunning) value++ else value = 0
            kotlinx.coroutines.delay(1000)
        }
    }
    val isCharging by produceState(initialValue = false) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                value = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        awaitDispose { context.unregisterReceiver(receiver) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Glyph Receiver",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NothingFont,
                    letterSpacing = 0.5.sp
                )
                IconButton(onClick = onNavigateToAbout) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "About",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            //GLYPH PREVIEW
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                GlyphMatrixPreview(frameData.value)
            }

            Text(
                text = "Glyph Matrix",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = NothingFont,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "PREVIEWING THE DISPLAY",
                color = Color(0xFF888888),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NothingFont,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            val toyActive by ErrorMessages.toyActive.collectAsState()
            if (!toyActive) {
                Text(
                    text = "TOY NOT ACTIVE · SHORT-PRESS THE GLYPH BUTTON\nUNTIL GLYPH RECEIVER IS SHOWING",
                    color = Color(0xFFE53935),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Battery divider label
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 14.dp, bottom = 14.dp)
            ) {
                Text(
                    text = "BATTERY",
                    color = Color(0xFF666666),
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .height(2.dp)
                        .background(Color(0xFF333333))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(battery / 100f)
                            .background(Color.White)
                    )
                }
            }

            //LEVELS
            val brightness by AppSettings.brightness.collectAsState()
            val gamma by AppSettings.gamma.collectAsState()
            LevelSlider("BRIGHTNESS", "${(brightness * 100).toInt()}%", brightness, 0.05f..1f) {
                AppSettings.brightness.value = it
            }
            LevelSlider("GAMMA", "%.1f".format(gamma), gamma, 0.5f..3f) {
                AppSettings.gamma.value = it
            }
            Spacer(modifier = Modifier.height(8.dp))

            //PORT
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "UDP PORT",
                                color = Color(0xFF888888),
                                fontSize = 11.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit port",
                                tint = Color(0xFF888888),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        BasicTextField(
                            value = portText,
                            onValueChange = { text ->
                                if (text.length <= 5) {
                                    portText = text

                                    text.toIntOrNull()?.let {
                                        AppSettings.udpPort.value = it
                                    }
                                }
                            },
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NStyleFont,
                                letterSpacing = 4.sp,
                                lineHeight = 44.sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(210.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DesktopAccessDisabled,
                            contentDescription = "Receiver status",
                            tint = if (isRunning) Color(0xFF4CAF50) else Color(0xFFCC3333),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isRunning) "Receiver\nRunning" else "Receiver\nhas Stopped",
                            color = Color(0xFF888888),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            //STATS

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp, top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(label = "BATTERY", value = battery.toString())
                    StatBadge(label = "UPTIME", value = "${uptimeSeconds / 60}m ${uptimeSeconds % 60}s")
                    StatBadge(label = "CHARGING", isIcon = true, isActive = isCharging)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                isRunning = !isRunning
                                ErrorMessages.isStarted.value = isRunning
                            }
                        },
                        modifier = Modifier
                            .width(140.dp)
                            .height(46.dp)
                            .padding(bottom = 6.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935),
                            contentColor = Color.White
                        )

                    ) {
                        Text(
                            text = if (isRunning) "Stop" else "Start",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.1f))
            }
        }
    }
}

@Composable
fun LevelSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color(0xFF888888), fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.width(100.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(36.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0xFF333333)
            )
        )
        Text(valueText, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String = "",
    isIcon: Boolean = false,
    isActive: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .border(1.5.dp, Color(0xFF333333), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isIcon) {
                Icon(
                    imageVector = if (isActive) Icons.Filled.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = "Charging",
                    tint = if (isActive) Color(0xFF4CAF50) else Color(0xFFCC3333),
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NothingFont,
                    textAlign = TextAlign.Left
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color(0xFF888888),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp
        )
    }
}

fun getBatteryLevel(context: Context): Int {
    val intent = context.registerReceiver(
        null,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    )

    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1

    return if (level != -1 && scale != -1) {
        (level / scale.toFloat() * 100).toInt()
    } else {
        -1
    }
}
@Composable
fun GlyphMatrixPreview(frameData: IntArray?) {
    if (frameData == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Waiting...",
                color = Color(0xFF444444),
                fontSize = 14.sp
            )
        }
        return
    }

    val size = 25
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (y in 0 until size) {
            Row {
                for (x in 0 until size) {
                    val index = y * size + x
                    val brightness = if (index < frameData.size) frameData[index] else 0
                    val colorValue = (brightness.toFloat() / 2047f).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .size(10.dp)
                            .padding(0.5.dp)
                            .background(
                                if (colorValue > 0f)
                                    Color(colorValue, colorValue, colorValue)
                                else
                                    Color(0xFF1A1A1A)
                            )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun UdpScreenPreview() {
    NothingAndroidSDKDemoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            UdpScreen()
        }
    }
}