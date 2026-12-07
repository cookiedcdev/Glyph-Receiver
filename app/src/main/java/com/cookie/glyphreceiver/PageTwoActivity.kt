package com.cookie.glyphreceiver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookie.glyphreceiver.ui.theme.NothingAndroidSDKDemoTheme
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

val NothingFont = FontFamily(
    Font(R.font.ntype82regular, FontWeight.Normal)
)

val NStyleFont = FontFamily(
    Font(R.font.nstyle, FontWeight.Normal)
)

class PageTwoActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NothingAndroidSDKDemoTheme {
                AboutScreen(
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit = {}) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Back button
            Button(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF0000),  
                    contentColor = Color.White          
                )
            ) {
                Text("← Back")
            }

            Spacer(modifier = Modifier.height(40.dp))

            // App title
            Text(
                text = "Glyph Receiver",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NothingFont,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Version 1.0.0",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(40.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "About",
                        fontSize = 20.sp,
                        fontFamily = NothingFont,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "UDP receiver for streaming screen content to the Nothing Phone Glyph Matrix",
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // New box for developer info
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Developer",
                        fontSize = 20.sp,
                        fontFamily = NothingFont,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Super Cool Developer (Cookie)",
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}