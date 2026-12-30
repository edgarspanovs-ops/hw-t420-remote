package com.t420remote.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t420remote.app.ui.T420RemoteApp
import com.t420remote.app.ui.theme.T420RemoteTheme
import com.t420remote.app.viewmodel.RemoteViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            T420RemoteTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    viewModel.onPermissionResult()
                }

                // Refresh live Bluetooth and volume state whenever returning from system settings.
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshAll()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                T420RemoteApp(
                    state = state,
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            viewModel.onPermissionResult()
                        }
                    },
                    onReconnectOrSettings = viewModel::reconnectOrOpenBluetoothSettings,
                    onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                    onSelectDevice = viewModel::selectPairedDevice,
                    onVolumeUp = viewModel::volumeUp,
                    onVolumeDown = viewModel::volumeDown,
                    onSetVolumeStep = viewModel::setVolumeStep,
                    onSetVolumePercent = viewModel::setVolumePercent,
                    onToggleMute = viewModel::toggleMute,
                    onPlayPause = viewModel::playPause,
                    onNextTrack = viewModel::nextTrack,
                    onPreviousTrack = viewModel::previousTrack,
                    onStopPlayback = viewModel::stopPlayback,
                    onSetDspEnabled = viewModel::setDspEnabled,
                    onSelectSoundMode = viewModel::selectSoundMode,
                    onSetBassBoost = viewModel::setBassBoostPercent,
                    onSetVirtualizer = viewModel::setVirtualizerPercent,
                    onSetEqBand = viewModel::setEqBandLevel,
                    onResetEq = viewModel::resetEq,
                    onStartSleepTimer = viewModel::startSleepTimer,
                    onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                    onDismissBanner = viewModel::dismissBanner
                )
            }
        }
    }
}
