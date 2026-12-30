package com.t420remote.app.model

import kotlin.math.roundToInt

enum class ConnectionStatus {
    CONNECTED,
    CONNECTING,
    DISCONNECTED,
    BLUETOOTH_OFF,
    PERMISSION_REQUIRED,
    UNSUPPORTED
}

data class PairedSoundbar(
    val name: String,
    val address: String,
    val isSamsungSoundbar: Boolean,
    val isConnected: Boolean
)

/**
 * Sound modes inspired by the Samsung HW-T420 remote, applied in real time to the
 * Bluetooth audio output stream via Android's Equalizer, BassBoost, and Virtualizer DSP.
 *
 * [bandCurve] values are normalized multipliers in [-1.0, 1.0] across low -> high bands,
 * interpolated dynamically to match any Android device's EQ band count.
 */
enum class SoundMode(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val bassBoostPercent: Int,
    val virtualizerPercent: Int,
    val loudnessGainMb: Int,
    val bandCurve: List<Float>
) {
    STANDARD(
        displayName = "Standard",
        shortLabel = "STD",
        description = "Balanced flat response",
        bassBoostPercent = 0,
        virtualizerPercent = 0,
        loudnessGainMb = 0,
        bandCurve = listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
    ),
    SURROUND(
        displayName = "Surround",
        shortLabel = "SURR",
        description = "Wider stereo stage & warm lows",
        bassBoostPercent = 45,
        virtualizerPercent = 75,
        loudnessGainMb = 150,
        bandCurve = listOf(0.30f, 0.15f, -0.05f, 0.25f, 0.35f)
    ),
    GAME(
        displayName = "Game",
        shortLabel = "GAME",
        description = "Punchy bass & crisp footsteps",
        bassBoostPercent = 65,
        virtualizerPercent = 55,
        loudnessGainMb = 200,
        bandCurve = listOf(0.45f, 0.10f, -0.10f, 0.35f, 0.45f)
    ),
    SMART_VOCAL(
        displayName = "Smart Vocal",
        shortLabel = "SMART",
        description = "Boosted speech & TV dialogue clarity",
        bassBoostPercent = 15,
        virtualizerPercent = 20,
        loudnessGainMb = 100,
        bandCurve = listOf(-0.20f, 0.15f, 0.45f, 0.40f, 0.10f)
    ),
    NIGHT(
        displayName = "Night Mode",
        shortLabel = "NIGHT",
        description = "Tames subwoofer rumble for late viewing",
        bassBoostPercent = 0,
        virtualizerPercent = 0,
        loudnessGainMb = 0,
        bandCurve = listOf(-0.75f, -0.35f, 0.25f, 0.20f, -0.15f)
    )
}

data class EqBandState(
    val index: Int,
    val centerFreqHz: Int,
    val levelMillibels: Int,
    val minMillibels: Int,
    val maxMillibels: Int
)

data class RemoteUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val selectedDeviceName: String = "[AV] Samsung Soundbar T4-Series",
    val selectedDeviceAddress: String? = null,
    val activeAudioRouteName: String? = null,
    val isAudioRoutedToBluetooth: Boolean = false,
    val pairedDevices: List<PairedSoundbar> = emptyList(),
    val volume: Int = 10,
    val maxVolume: Int = 15,
    val isMuted: Boolean = false,
    val isMusicPlaying: Boolean = false,
    val dspEnabled: Boolean = false,
    val dspAvailable: Boolean = true,
    val dspStatusNote: String? = null,
    val soundMode: SoundMode = SoundMode.STANDARD,
    val bassBoostPercent: Int = 0,
    val virtualizerPercent: Int = 0,
    val eqBands: List<EqBandState> = emptyList(),
    val sleepTimerRemainingSec: Int = 0,
    val isSleepFading: Boolean = false,
    val statusBanner: String? = null
) {
    val volumePercent: Int
        get() = SoundbarMath.volumeToPercent(volume, maxVolume)

    val ledDisplayText: String
        get() = when {
            isSleepFading -> "FADE"
            isMuted -> "MUTE"
            connectionStatus == ConnectionStatus.BLUETOOTH_OFF -> "BT OFF"
            connectionStatus == ConnectionStatus.PERMISSION_REQUIRED -> "PAIR"
            !isAudioRoutedToBluetooth && connectionStatus != ConnectionStatus.CONNECTED -> "NO BT"
            else -> "VOL ${volume.toString().padStart(2, '0')}"
        }
}

object SoundbarMath {
    private val samsungSoundbarKeywords = listOf(
        "t4-series",
        "hw-t420",
        "t420",
        "samsung soundbar",
        "[av] samsung",
        "soundbar"
    )

    fun isLikelySamsungSoundbar(deviceName: String?): Boolean {
        if (deviceName.isNullOrBlank()) return false
        val normalized = deviceName.lowercase()
        return samsungSoundbarKeywords.any { normalized.contains(it) }
    }

    fun volumeToPercent(volume: Int, maxVolume: Int): Int {
        if (maxVolume <= 0) return 0
        return ((volume.coerceIn(0, maxVolume).toFloat() / maxVolume.toFloat()) * 100f).roundToInt()
    }

    fun percentToVolume(percent: Int, maxVolume: Int): Int {
        if (maxVolume <= 0) return 0
        return ((percent.coerceIn(0, 100) / 100f) * maxVolume).roundToInt().coerceIn(0, maxVolume)
    }

    /**
     * Interpolates a preset's normalized curve across an arbitrary number of hardware EQ bands
     * and scales the output to [minMb, maxMb] millibels (capped at +/-60% of hardware extremes
     * to prevent Bluetooth audio clipping).
     */
    fun computeBandLevelsForPreset(
        curve: List<Float>,
        bandCount: Int,
        minMb: Int,
        maxMb: Int
    ): List<Int> {
        if (bandCount <= 0 || curve.isEmpty()) return emptyList()
        val safeMax = (maxMb * 0.65f).roundToInt()
        val safeMin = (minMb * 0.65f).roundToInt()

        return List(bandCount) { bandIdx ->
            val pos = if (bandCount == 1) 0f else bandIdx.toFloat() / (bandCount - 1)
            val scaled = pos * (curve.size - 1)
            val lower = scaled.toInt().coerceIn(0, curve.lastIndex)
            val upper = (lower + 1).coerceIn(0, curve.lastIndex)
            val fraction = scaled - lower
            val normValue = curve[lower] + (curve[upper] - curve[lower]) * fraction
            val mb = if (normValue >= 0f) {
                (normValue * safeMax).roundToInt()
            } else {
                (-normValue * safeMin).roundToInt()
            }
            mb.coerceIn(minMb, maxMb)
        }
    }

    fun formatFrequencyHz(hz: Int): String = when {
        hz >= 1000 -> {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
        }
        else -> "${hz}Hz"
    }

    fun formatMillibels(mb: Int): String {
        val db = mb / 100f
        return if (db > 0f) String.format("+%.1f dB", db) else String.format("%.1f dB", db)
    }

    fun formatCountdown(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val minutes = clamped / 60
        val seconds = clamped % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}
