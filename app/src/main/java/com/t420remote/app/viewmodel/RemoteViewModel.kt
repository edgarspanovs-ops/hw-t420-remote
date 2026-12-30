package com.t420remote.app.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.t420remote.app.controller.AudioController
import com.t420remote.app.controller.BluetoothController
import com.t420remote.app.controller.SoundEffectsController
import com.t420remote.app.model.PairedSoundbar
import com.t420remote.app.model.RemoteUiState
import com.t420remote.app.model.SoundMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(RemoteUiState())
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private val bluetoothController = BluetoothController(application) { snapshot ->
        _uiState.update { state ->
            state.copy(
                connectionStatus = snapshot.status,
                selectedDeviceName = snapshot.selectedDeviceName,
                selectedDeviceAddress = snapshot.selectedDeviceAddress,
                activeAudioRouteName = snapshot.activeAudioRouteName,
                isAudioRoutedToBluetooth = snapshot.isAudioRoutedToBluetooth,
                pairedDevices = snapshot.pairedDevices
            )
        }
    }

    private val audioController = AudioController(application) { snapshot ->
        _uiState.update { state ->
            state.copy(
                volume = snapshot.volume,
                maxVolume = snapshot.maxVolume,
                isMuted = snapshot.isMuted,
                isMusicPlaying = snapshot.isMusicPlaying
            )
        }
    }

    private val soundEffectsController = SoundEffectsController(application) { snapshot ->
        _uiState.update { state ->
            state.copy(
                dspEnabled = snapshot.enabled,
                dspAvailable = snapshot.available,
                dspStatusNote = snapshot.statusNote,
                soundMode = snapshot.soundMode,
                bassBoostPercent = snapshot.bassBoostPercent,
                virtualizerPercent = snapshot.virtualizerPercent,
                eqBands = snapshot.bands
            )
        }
    }

    private var sleepTimerJob: Job? = null
    private var bannerJob: Job? = null
    private var playbackPollJob: Job? = null

    init {
        bluetoothController.start()
        audioController.start()
        soundEffectsController.init()
        startPlaybackStatePoller()
    }

    private fun startPlaybackStatePoller() {
        playbackPollJob?.cancel()
        playbackPollJob = viewModelScope.launch {
            while (isActive) {
                delay(2000L)
                audioController.refresh()
            }
        }
    }

    fun onPermissionResult() {
        bluetoothController.bindA2dpProxyIfPermitted()
        bluetoothController.refresh()
    }

    fun refreshAll() {
        bluetoothController.refresh()
        audioController.refresh()
    }

    fun reconnectOrOpenBluetoothSettings() {
        val message = bluetoothController.attemptReconnectOrOpenSettings()
        showBanner(message)
    }

    fun openBluetoothSettings() {
        bluetoothController.openBluetoothSettings()
    }

    fun selectPairedDevice(device: PairedSoundbar) {
        bluetoothController.selectDevice(device.address, device.name)
        showBanner("Selected ${device.name}")
    }

    fun volumeUp() = audioController.volumeUp()

    fun volumeDown() = audioController.volumeDown()

    fun setVolumeStep(step: Int) = audioController.setVolume(step)

    fun setVolumePercent(percent: Int) {
        audioController.setVolumePercent(percent)
        showBanner("Volume set to $percent%")
    }

    fun toggleMute() = audioController.toggleMute()

    fun playPause() {
        audioController.playPause()
        viewModelScope.launch {
            delay(250L)
            audioController.refresh()
        }
    }

    fun nextTrack() = audioController.nextTrack()

    fun previousTrack() = audioController.previousTrack()

    fun stopPlayback() {
        audioController.stopPlayback()
        showBanner("Playback stopped — HW-T420 auto-powers off after 18 min idle")
    }

    fun setDspEnabled(enabled: Boolean) {
        soundEffectsController.setDspEnabled(enabled)
        showBanner(if (enabled) "Bluetooth Sound Tuning ON" else "Bluetooth Sound Tuning bypassed")
    }

    fun selectSoundMode(mode: SoundMode) {
        soundEffectsController.selectSoundMode(mode)
        showBanner("Sound Mode: ${mode.displayName}")
    }

    fun setBassBoostPercent(percent: Int) = soundEffectsController.setBassBoostPercent(percent)

    fun setVirtualizerPercent(percent: Int) = soundEffectsController.setVirtualizerPercent(percent)

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) =
        soundEffectsController.setBandLevel(bandIndex, levelMb)

    fun resetEq() {
        soundEffectsController.resetFlat()
        showBanner("EQ reset to Standard")
    }

    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer(showMessage = false)
        if (minutes <= 0) return

        val totalSeconds = minutes * 60
        val deadlineElapsedMs = SystemClock.elapsedRealtime() + totalSeconds * 1000L
        _uiState.update { it.copy(sleepTimerRemainingSec = totalSeconds, isSleepFading = false) }
        showBanner("Sleep timer set for $minutes min (auto-fades & pauses)")

        sleepTimerJob = viewModelScope.launch {
            while (isActive) {
                val remainingMs = deadlineElapsedMs - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) break
                val remainingSec = ((remainingMs + 999L) / 1000L).toInt()
                _uiState.update { it.copy(sleepTimerRemainingSec = remainingSec) }
                delay(500L)
            }

            // Gentle 5-second fade-out before pausing media so HW-T420 enters idle auto-off.
            _uiState.update { it.copy(sleepTimerRemainingSec = 0, isSleepFading = true) }
            val originalVol = audioController.currentSnapshot().volume
            if (originalVol > 0) {
                val steps = 5
                for (i in steps - 1 downTo 0) {
                    val target = (originalVol * i) / steps
                    audioController.setVolume(target)
                    delay(900L)
                }
            }

            audioController.pause()
            delay(200L)
            audioController.stopPlayback()
            if (originalVol > 0) {
                audioController.setVolume(originalVol)
            }

            _uiState.update { it.copy(sleepTimerRemainingSec = 0, isSleepFading = false) }
            showBanner("Sleep timer finished — playback paused (bar auto-off in 18 min)")
        }
    }

    fun cancelSleepTimer(showMessage: Boolean = true) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _uiState.update { it.copy(sleepTimerRemainingSec = 0, isSleepFading = false) }
        if (showMessage) {
            showBanner("Sleep timer canceled")
        }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(3500L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        bannerJob?.cancel()
        playbackPollJob?.cancel()
        bluetoothController.stop()
        audioController.stop()
        soundEffectsController.release()
    }
}
