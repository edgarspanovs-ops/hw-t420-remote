package com.t420remote.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t420remote.app.model.ConnectionStatus
import com.t420remote.app.model.PairedSoundbar
import com.t420remote.app.model.RemoteUiState
import com.t420remote.app.model.SoundMode
import com.t420remote.app.model.SoundbarMath
import com.t420remote.app.ui.theme.T420Colors
import kotlin.math.roundToInt

private enum class AppTab(val label: String, val icon: ImageVector) {
    REMOTE("Remote", Icons.Rounded.SettingsRemote),
    SOUND("Sound & EQ", Icons.Rounded.Equalizer),
    GUIDE("T420 Guide", Icons.Rounded.Info)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun T420RemoteApp(
    state: RemoteUiState,
    onRequestBluetoothPermission: () -> Unit,
    onReconnectOrSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onSelectDevice: (PairedSoundbar) -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onSetVolumeStep: (Int) -> Unit,
    onSetVolumePercent: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onStopPlayback: () -> Unit,
    onSetDspEnabled: (Boolean) -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVirtualizer: (Int) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onResetEq: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onDismissBanner: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDeviceSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = T420Colors.ObsidianBg,
        bottomBar = {
            NavigationBar(
                containerColor = T420Colors.CardSurface,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = T420Colors.LedBlue,
                            selectedTextColor = T420Colors.LedBlue,
                            indicatorColor = T420Colors.LedBlueDim.copy(alpha = 0.45f),
                            unselectedIconColor = T420Colors.TextSecondary,
                            unselectedTextColor = T420Colors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (AppTab.entries[selectedTab]) {
                AppTab.REMOTE -> RemoteControlTab(
                    state = state,
                    onRequestBluetoothPermission = onRequestBluetoothPermission,
                    onReconnectOrSettings = onReconnectOrSettings,
                    onOpenDevicePicker = { showDeviceSheet = true },
                    onOpenSleepPicker = { showSleepSheet = true },
                    onVolumeUp = onVolumeUp,
                    onVolumeDown = onVolumeDown,
                    onSetVolumeStep = onSetVolumeStep,
                    onSetVolumePercent = onSetVolumePercent,
                    onToggleMute = onToggleMute,
                    onPlayPause = onPlayPause,
                    onNextTrack = onNextTrack,
                    onPreviousTrack = onPreviousTrack,
                    onStopPlayback = onStopPlayback,
                    onSelectSoundMode = onSelectSoundMode
                )

                AppTab.SOUND -> SoundTuningTab(
                    state = state,
                    onSetDspEnabled = onSetDspEnabled,
                    onSelectSoundMode = onSelectSoundMode,
                    onSetBassBoost = onSetBassBoost,
                    onSetVirtualizer = onSetVirtualizer,
                    onSetEqBand = onSetEqBand,
                    onResetEq = onResetEq
                )

                AppTab.GUIDE -> GuideTab(
                    onOpenBluetoothSettings = onOpenBluetoothSettings
                )
            }

            // Subtle floating toast banner at top
            AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                state.statusBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = T420Colors.ElevatedSurface,
                        border = BorderStroke(1.dp, T420Colors.LedBlue.copy(alpha = 0.45f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.clickable { onDismissBanner() }
                    ) {
                        Text(
                            text = banner,
                            color = T420Colors.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDeviceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDeviceSheet = false },
            sheetState = sheetState,
            containerColor = T420Colors.CardSurface
        ) {
            DevicePickerSheet(
                state = state,
                onRequestPermission = {
                    showDeviceSheet = false
                    onRequestBluetoothPermission()
                },
                onSelectDevice = { device ->
                    onSelectDevice(device)
                    showDeviceSheet = false
                },
                onOpenBluetoothSettings = {
                    showDeviceSheet = false
                    onOpenBluetoothSettings()
                }
            )
        }
    }

    if (showSleepSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            sheetState = sheetState,
            containerColor = T420Colors.CardSurface
        ) {
            SleepTimerSheet(
                remainingSeconds = state.sleepTimerRemainingSec,
                onPickMinutes = { mins ->
                    onStartSleepTimer(mins)
                    showSleepSheet = false
                },
                onCancel = {
                    onCancelSleepTimer()
                    showSleepSheet = false
                }
            )
        }
    }
}

@Composable
private fun RemoteControlTab(
    state: RemoteUiState,
    onRequestBluetoothPermission: () -> Unit,
    onReconnectOrSettings: () -> Unit,
    onOpenDevicePicker: () -> Unit,
    onOpenSleepPicker: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onSetVolumeStep: (Int) -> Unit,
    onSetVolumePercent: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onStopPlayback: () -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SAMSUNG HW-T420",
                    style = MaterialTheme.typography.labelMedium,
                    color = T420Colors.LedBlue,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Bluetooth Remote",
                    style = MaterialTheme.typography.titleLarge,
                    color = T420Colors.TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = T420Colors.ElevatedSurface,
                border = BorderStroke(1.dp, T420Colors.BorderHairline),
                modifier = Modifier.clickable { onOpenDevicePicker() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = "Select Soundbar",
                        tint = T420Colors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Devices",
                        style = MaterialTheme.typography.labelMedium,
                        color = T420Colors.TextPrimary
                    )
                }
            }
        }

        // Soundbar Hardware LED Display Card
        SoundbarLedPanel(
            state = state,
            onPrimaryAction = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (state.connectionStatus == ConnectionStatus.PERMISSION_REQUIRED) {
                    onRequestBluetoothPermission()
                } else {
                    onReconnectOrSettings()
                }
            }
        )

        // Tactile Remote Control Deck (Volume Rocker + Action Buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left: Hardware-style vertical volume rocker
            Surface(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(26.dp),
                color = T420Colors.CardSurface,
                border = BorderStroke(1.dp, T420Colors.BorderHairline)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVolumeUp()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Volume Up",
                                tint = T420Colors.TextPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "VOL +",
                                style = MaterialTheme.typography.labelMedium,
                                color = T420Colors.TextSecondary
                            )
                        }
                    }

                    HorizontalDivider(
                        color = T420Colors.BorderHairline,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVolumeDown()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "VOL −",
                                style = MaterialTheme.typography.labelMedium,
                                color = T420Colors.TextSecondary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Volume Down",
                                tint = T420Colors.TextPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }

            // Right: Mute, Sleep Timer, Connect/Wake buttons
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TactileActionTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    icon = if (state.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    label = if (state.isMuted) "Muted" else "Mute",
                    accentColor = if (state.isMuted) T420Colors.LedAmber else T420Colors.TextPrimary,
                    highlighted = state.isMuted,
                    highlightBorder = T420Colors.LedAmber,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleMute()
                    }
                )

                val timerActive = state.sleepTimerRemainingSec > 0 || state.isSleepFading
                TactileActionTile(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    icon = Icons.Rounded.Bedtime,
                    label = when {
                        state.isSleepFading -> "Fading…"
                        state.sleepTimerRemainingSec > 0 ->
                            "Sleep ${SoundbarMath.formatCountdown(state.sleepTimerRemainingSec)}"
                        else -> "Sleep Timer"
                    },
                    accentColor = if (timerActive) T420Colors.LedBlue else T420Colors.TextPrimary,
                    highlighted = timerActive,
                    highlightBorder = T420Colors.LedBlue,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepPicker()
                    }
                )
            }
        }

        // Precision Volume Slider + Presets Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = T420Colors.CardSurface,
            border = BorderStroke(1.dp, T420Colors.BorderHairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bluetooth Volume",
                        style = MaterialTheme.typography.titleMedium,
                        color = T420Colors.TextPrimary
                    )
                    Text(
                        text = "${state.volumePercent}%  (${state.volume}/${state.maxVolume})",
                        style = MaterialTheme.typography.labelMedium,
                        color = T420Colors.LedBlue,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Slider(
                    value = state.volume.toFloat(),
                    onValueChange = { newVal -> onSetVolumeStep(newVal.roundToInt()) },
                    valueRange = 0f..state.maxVolume.coerceAtLeast(1).toFloat(),
                    steps = (state.maxVolume - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = T420Colors.LedBlue,
                        activeTrackColor = T420Colors.LedBlue,
                        inactiveTrackColor = T420Colors.TactileButton
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Quiet 20%" to 20,
                        "Normal 50%" to 50,
                        "Movie 75%" to 75
                    ).forEach { (label, pct) ->
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetVolumePercent(pct)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, T420Colors.BorderHairline),
                            contentPadding = ButtonDefaults.TextButtonContentPadding
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = T420Colors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Media Playback Deck (AVRCP Controls)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = T420Colors.CardSurface,
            border = BorderStroke(1.dp, T420Colors.BorderHairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Media Playback",
                        style = MaterialTheme.typography.titleMedium,
                        color = T420Colors.TextPrimary
                    )
                    Text(
                        text = if (state.isMusicPlaying) "STREAMING" else "IDLE",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.isMusicPlaying) T420Colors.LedGreen else T420Colors.TextMuted
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundMediaButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Track",
                        sizeDp = 54,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousTrack()
                        }
                    )

                    Surface(
                        shape = CircleShape,
                        color = T420Colors.LedBlue,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPlayPause()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isMusicPlaying) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = "Play or Pause",
                                tint = Color(0xFF06131D),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    RoundMediaButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next Track",
                        sizeDp = 54,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextTrack()
                        }
                    )

                    RoundMediaButton(
                        icon = Icons.Rounded.Stop,
                        contentDescription = "Stop Playback",
                        sizeDp = 48,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStopPlayback()
                        }
                    )
                }
            }
        }

        // Quick Sound Modes Row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Sound Mode (Bluetooth DSP)",
                    style = MaterialTheme.typography.titleMedium,
                    color = T420Colors.TextPrimary
                )
                Text(
                    text = if (state.dspEnabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = if (state.dspEnabled) T420Colors.LedBlue else T420Colors.TextMuted
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoundMode.entries.forEach { mode ->
                    val selected = state.soundMode == mode && state.dspEnabled
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectSoundMode(mode)
                        },
                        label = { Text(mode.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = T420Colors.CardSurface,
                            labelColor = T420Colors.TextSecondary,
                            selectedContainerColor = T420Colors.LedBlueDim,
                            selectedLabelColor = T420Colors.TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = T420Colors.BorderHairline,
                            selectedBorderColor = T420Colors.LedBlue
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SoundbarLedPanel(
    state: RemoteUiState,
    onPrimaryAction: () -> Unit
) {
    val isConnected = state.connectionStatus == ConnectionStatus.CONNECTED ||
        state.isAudioRoutedToBluetooth
    val statusColor = when {
        isConnected -> T420Colors.LedGreen
        state.connectionStatus == ConnectionStatus.CONNECTING -> T420Colors.LedBlue
        state.connectionStatus == ConnectionStatus.PERMISSION_REQUIRED -> T420Colors.LedAmber
        else -> T420Colors.TextMuted
    }
    val statusText = when {
        isConnected -> "BT Connected"
        state.connectionStatus == ConnectionStatus.CONNECTING -> "Connecting…"
        state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF -> "Bluetooth Off"
        state.connectionStatus == ConnectionStatus.PERMISSION_REQUIRED -> "Permission Needed"
        state.connectionStatus == ConnectionStatus.UNSUPPORTED -> "No Bluetooth"
        else -> "Not Connected"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = T420Colors.CardSurface,
        border = BorderStroke(1.dp, T420Colors.BorderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1B222E), T420Colors.CardSurface)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Soundbar status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = state.activeAudioRouteName ?: state.selectedDeviceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = T420Colors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor
                )
            }

            // Recessed front-panel dot-matrix style LED window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF070A0F))
                    .border(1.dp, Color(0xFF1F2A3A), RoundedCornerShape(16.dp))
                    .padding(vertical = 16.dp, horizontal = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.ledDisplayText,
                        style = MaterialTheme.typography.headlineLarge,
                        color = when {
                            state.isMuted -> T420Colors.LedAmber
                            isConnected -> T420Colors.LedBlue
                            else -> T420Colors.TextSecondary
                        }
                    )

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (state.dspEnabled) state.soundMode.shortLabel else "DIRECT",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (state.dspEnabled) T420Colors.LedBlue else T420Colors.TextMuted
                        )
                        Text(
                            text = if (state.isAudioRoutedToBluetooth) "A2DP ACTIVE" else "PHONE SPKR",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (state.isAudioRoutedToBluetooth) {
                                T420Colors.LedGreen
                            } else {
                                T420Colors.TextMuted
                            }
                        )
                    }
                }
            }

            // Connect / Wake / Permission Action Button
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnected) {
                        T420Colors.TactileButton
                    } else {
                        T420Colors.LedBlue
                    },
                    contentColor = if (isConnected) {
                        T420Colors.TextPrimary
                    } else {
                        Color(0xFF06131D)
                    }
                )
            ) {
                Icon(
                    imageVector = when {
                        state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF ->
                            Icons.Rounded.BluetoothDisabled
                        isConnected -> Icons.Rounded.BluetoothConnected
                        else -> Icons.Rounded.Bluetooth
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        state.connectionStatus == ConnectionStatus.PERMISSION_REQUIRED ->
                            "Grant Bluetooth Access"
                        state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF ->
                            "Turn On Bluetooth"
                        isConnected -> "Bluetooth Settings / Switch Output"
                        else -> "Connect & Wake Soundbar"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TactileActionTile(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    accentColor: Color,
    highlighted: Boolean,
    highlightBorder: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = if (highlighted) highlightBorder.copy(alpha = 0.14f) else T420Colors.CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) highlightBorder else T420Colors.BorderHairline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoundMediaButton(
    icon: ImageVector,
    contentDescription: String,
    sizeDp: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = T420Colors.TactileButton,
        border = BorderStroke(1.dp, T420Colors.BorderHairline),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = T420Colors.TextPrimary,
                modifier = Modifier.size((sizeDp * 0.5f).dp)
            )
        }
    }
}

@Composable
private fun DevicePickerSheet(
    state: RemoteUiState,
    onRequestPermission: () -> Unit,
    onSelectDevice: (PairedSoundbar) -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Paired Bluetooth Devices",
            style = MaterialTheme.typography.titleLarge,
            color = T420Colors.TextPrimary
        )
        Text(
            text = "Pick your Samsung HW-T420 (usually named '[AV] Samsung Soundbar T4-Series').",
            style = MaterialTheme.typography.bodyMedium,
            color = T420Colors.TextSecondary
        )

        if (state.connectionStatus == ConnectionStatus.PERMISSION_REQUIRED) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Grant Bluetooth Permission")
            }
        } else if (state.pairedDevices.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = T420Colors.ElevatedSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No paired Bluetooth devices found yet. Pair your HW-T420 in Android Bluetooth Settings first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = T420Colors.TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            state.pairedDevices.forEach { device ->
                val isSelected = device.address == state.selectedDeviceAddress
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        T420Colors.LedBlueDim.copy(alpha = 0.4f)
                    } else {
                        T420Colors.ElevatedSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) T420Colors.LedBlue else T420Colors.BorderHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDevice(device) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (device.isSamsungSoundbar) {
                                    Icons.Rounded.Speaker
                                } else {
                                    Icons.Rounded.Bluetooth
                                },
                                contentDescription = null,
                                tint = if (device.isConnected) {
                                    T420Colors.LedGreen
                                } else if (device.isSamsungSoundbar) {
                                    T420Colors.LedBlue
                                } else {
                                    T420Colors.TextSecondary
                                }
                            )
                            Column {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = T420Colors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(device.address)
                                        if (device.isConnected) append(" • Connected")
                                        else if (device.isSamsungSoundbar) append(" • Samsung Soundbar")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (device.isConnected) {
                                        T420Colors.LedGreen
                                    } else {
                                        T420Colors.TextSecondary
                                    }
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = T420Colors.LedBlue
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenBluetoothSettings,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Open Android Bluetooth Settings")
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun SleepTimerSheet(
    remainingSeconds: Int,
    onPickMinutes: (Int) -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sleep Timer (Auto-Standby)",
            style = MaterialTheme.typography.titleLarge,
            color = T420Colors.TextPrimary
        )
        Text(
            text = "Smoothly fades audio down and pauses playback when the timer ends. With no audio playing, the HW-T420 automatically powers off after 18 minutes.",
            style = MaterialTheme.typography.bodyMedium,
            color = T420Colors.TextSecondary
        )

        if (remainingSeconds > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = T420Colors.LedBlueDim.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, T420Colors.LedBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Remaining: ${SoundbarMath.formatCountdown(remainingSeconds)}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = T420Colors.TextPrimary
                    )
                    TextButton(onClick = onCancel) {
                        Text("Cancel", color = T420Colors.LedAmber)
                    }
                }
            }
        }

        val presets = listOf(15, 30, 45, 60, 90)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { mins ->
                Button(
                    onClick = { onPickMinutes(mins) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = T420Colors.TactileButton,
                        contentColor = T420Colors.TextPrimary
                    )
                ) {
                    Text("${mins}m", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}
