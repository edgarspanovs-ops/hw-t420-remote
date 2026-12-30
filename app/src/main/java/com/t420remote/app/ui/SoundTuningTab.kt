package com.t420remote.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t420remote.app.model.RemoteUiState
import com.t420remote.app.model.SoundMode
import com.t420remote.app.model.SoundbarMath
import com.t420remote.app.ui.theme.T420Colors
import kotlin.math.roundToInt

@Composable
fun SoundTuningTab(
    state: RemoteUiState,
    onSetDspEnabled: (Boolean) -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVirtualizer: (Int) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onResetEq: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "BLUETOOTH AUDIO DSP",
                style = MaterialTheme.typography.labelMedium,
                color = T420Colors.LedBlue,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "Sound Modes & Equalizer",
                style = MaterialTheme.typography.titleLarge,
                color = T420Colors.TextPrimary
            )
        }

        // Master DSP toggle card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = T420Colors.CardSurface,
            border = BorderStroke(
                1.dp,
                if (state.dspEnabled) T420Colors.LedBlue else T420Colors.BorderHairline
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bluetooth Sound Tuning",
                        style = MaterialTheme.typography.titleMedium,
                        color = T420Colors.TextPrimary
                    )
                    Text(
                        text = "Shapes bass, dialogue, and surround width on audio streamed from this phone to your HW-T420.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = T420Colors.TextSecondary
                    )
                }
                Switch(
                    checked = state.dspEnabled,
                    onCheckedChange = onSetDspEnabled,
                    enabled = state.dspAvailable,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = T420Colors.ObsidianBg,
                        checkedTrackColor = T420Colors.LedBlue
                    )
                )
            }
        }

        state.dspStatusNote?.let { note ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = T420Colors.LedAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, T420Colors.LedAmber)
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = T420Colors.TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Sound Mode Presets
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Sound Modes",
                style = MaterialTheme.typography.titleMedium,
                color = T420Colors.TextPrimary
            )

            SoundMode.entries.forEach { mode ->
                val isSelected = state.soundMode == mode && state.dspEnabled
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        T420Colors.LedBlueDim.copy(alpha = 0.4f)
                    } else {
                        T420Colors.CardSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) T420Colors.LedBlue else T420Colors.BorderHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = state.dspAvailable) { onSelectSoundMode(mode) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = T420Colors.TextPrimary
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = T420Colors.TextSecondary
                            )
                        }
                        Text(
                            text = mode.shortLabel,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) T420Colors.LedBlue else T420Colors.TextMuted
                        )
                    }
                }
            }
        }

        // Subwoofer Bass Boost & Surround Width Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = T420Colors.CardSurface,
            border = BorderStroke(1.dp, T420Colors.BorderHairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Subwoofer & Spatial Expansion",
                    style = MaterialTheme.typography.titleMedium,
                    color = T420Colors.TextPrimary
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Subwoofer / Bass Boost",
                            style = MaterialTheme.typography.bodyMedium,
                            color = T420Colors.TextSecondary
                        )
                        Text(
                            text = "${state.bassBoostPercent}%",
                            fontFamily = FontFamily.Monospace,
                            color = T420Colors.LedBlue
                        )
                    }
                    Slider(
                        value = state.bassBoostPercent.toFloat(),
                        onValueChange = { onSetBassBoost(it.roundToInt()) },
                        valueRange = 0f..100f,
                        enabled = state.dspAvailable,
                        colors = SliderDefaults.colors(
                            thumbColor = T420Colors.LedBlue,
                            activeTrackColor = T420Colors.LedBlue,
                            inactiveTrackColor = T420Colors.TactileButton
                        )
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Surround Width",
                            style = MaterialTheme.typography.bodyMedium,
                            color = T420Colors.TextSecondary
                        )
                        Text(
                            text = "${state.virtualizerPercent}%",
                            fontFamily = FontFamily.Monospace,
                            color = T420Colors.LedBlue
                        )
                    }
                    Slider(
                        value = state.virtualizerPercent.toFloat(),
                        onValueChange = { onSetVirtualizer(it.roundToInt()) },
                        valueRange = 0f..100f,
                        enabled = state.dspAvailable,
                        colors = SliderDefaults.colors(
                            thumbColor = T420Colors.LedBlue,
                            activeTrackColor = T420Colors.LedBlue,
                            inactiveTrackColor = T420Colors.TactileButton
                        )
                    )
                }
            }
        }

        // Graphic Equalizer Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = T420Colors.CardSurface,
            border = BorderStroke(1.dp, T420Colors.BorderHairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Graphic Equalizer",
                        style = MaterialTheme.typography.titleMedium,
                        color = T420Colors.TextPrimary
                    )
                    OutlinedButton(
                        onClick = onResetEq,
                        enabled = state.dspAvailable,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset Flat", style = MaterialTheme.typography.labelMedium)
                    }
                }

                state.eqBands.forEach { band ->
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = SoundbarMath.formatFrequencyHz(band.centerFreqHz),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                color = T420Colors.TextSecondary
                            )
                            Text(
                                text = SoundbarMath.formatMillibels(band.levelMillibels),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                color = T420Colors.LedBlue
                            )
                        }
                        Slider(
                            value = band.levelMillibels.toFloat(),
                            onValueChange = { onSetEqBand(band.index, it.roundToInt()) },
                            valueRange = band.minMillibels.toFloat()..band.maxMillibels.toFloat(),
                            enabled = state.dspAvailable,
                            colors = SliderDefaults.colors(
                                thumbColor = T420Colors.LedBlue,
                                activeTrackColor = T420Colors.LedBlue,
                                inactiveTrackColor = T420Colors.TactileButton
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
