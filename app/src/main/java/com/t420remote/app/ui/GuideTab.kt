package com.t420remote.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t420remote.app.ui.theme.T420Colors

@Composable
fun GuideTab(
    onOpenBluetoothSettings: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "HARDWARE REFERENCE",
                style = MaterialTheme.typography.labelMedium,
                color = T420Colors.LedBlue,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "Samsung HW-T420/XU Guide",
                style = MaterialTheme.typography.titleLarge,
                color = T420Colors.TextPrimary
            )
        }

        GuideCard(
            title = "1. Pair via Bluetooth (No IR Remote Needed)",
            body = """
                • Tap the top O (Source) button on your HW-T420 until the front LED shows "BT".
                • If it shows "BT READY", press and hold the top O (Source) button for 5+ seconds until it changes to "BT PAIRING".
                • Open Android Bluetooth Settings and select "[AV] Samsung Soundbar T4-Series" (PIN 0000 if asked).
            """.trimIndent()
        )

        Button(
            onClick = onOpenBluetoothSettings,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = T420Colors.LedBlue,
                contentColor = Color(0xFF06131D)
            )
        ) {
            Text("Open Android Bluetooth Settings", fontWeight = FontWeight.SemiBold)
        }

        GuideCard(
            title = "2. HW-T420 Top-Panel Physical Shortcuts",
            body = """
                • Switch Input: Tap the O (Source) button to cycle D.IN (Optical) → BT (Bluetooth) → USB.
                • Volume: Tap + or − on the top panel.
                • Power On / Off: Tap the Power button on top of the bar.
                • Auto Power-Off: The HW-T420 automatically enters standby after 18 minutes of silence — use the Sleep Timer in this app to fade out & pause automatically.
                • Factory Reset: While powered ON, press and hold both + and − on the soundbar for 5 seconds until "INIT" appears.
            """.trimIndent()
        )

        GuideCard(
            title = "3. Bluetooth vs. Infrared Capabilities",
            body = """
                Works over Bluetooth (this app):
                • Volume +, Volume −, Mute, quick volume presets
                • Media Play / Pause, Next, Previous, Stop
                • Real-time Sound Modes (Surround, Game, Smart Vocal, Night Mode), Bass Boost, and 5-band EQ on streamed audio
                • Gentle fade-out Sleep Timer
                • Wake soundbar on reconnect (when BT Power On is enabled)

                Requires Infrared (HW-T420 has no Wi-Fi):
                • Switching inputs remotely (Optical / USB / BT)
                • Adjusting volume while playing from Optical TV input
                • Instant Power Off button

                If you ever want full IR control too, compatible replacement remotes are AH59-02767A, AH81-09773A, or AH81-11678A (or a Wi-Fi IR hub like BroadLink RM Mini).
            """.trimIndent()
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = T420Colors.CardSurface,
        border = BorderStroke(1.dp, T420Colors.BorderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = T420Colors.TextPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = T420Colors.TextSecondary
            )
        }
    }
}
