package com.t420remote.app.controller

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.t420remote.app.model.EqBandState
import com.t420remote.app.model.SoundMode
import com.t420remote.app.model.SoundbarMath
import kotlin.math.roundToInt

data class DspSnapshot(
    val enabled: Boolean,
    val available: Boolean,
    val statusNote: String?,
    val soundMode: SoundMode,
    val bassBoostPercent: Int,
    val virtualizerPercent: Int,
    val bands: List<EqBandState>
)

/**
 * Applies real-time Bluetooth output DSP (Equalizer, BassBoost, Virtualizer, LoudnessEnhancer)
 * on global audio session 0. Gracefully degrades if an Android OEM restricts session 0 effects.
 */
class SoundEffectsController(
    context: Context,
    private val onSnapshotChanged: (DspSnapshot) -> Unit
) {
    private val prefs = context.getSharedPreferences("t420_remote_prefs", Context.MODE_PRIVATE)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var enabled: Boolean = prefs.getBoolean(KEY_DSP_ENABLED, false)
    private var available: Boolean = false
    private var statusNote: String? = null
    private var currentMode: SoundMode = SoundMode.entries.firstOrNull {
        it.name == prefs.getString(KEY_SOUND_MODE, SoundMode.STANDARD.name)
    } ?: SoundMode.STANDARD

    private var bassPercent: Int = prefs.getInt(KEY_BASS_PERCENT, currentMode.bassBoostPercent)
    private var virtualizerPercent: Int =
        prefs.getInt(KEY_VIRTUALIZER_PERCENT, currentMode.virtualizerPercent)
    private var bandLevels: MutableList<Int> = mutableListOf()

    fun init() {
        release()
        var eqOk = false

        runCatching {
            equalizer = Equalizer(0, 0).apply {
                enabled = this@SoundEffectsController.enabled
            }
            eqOk = true
        }

        runCatching {
            bassBoost = BassBoost(0, 0).apply {
                enabled = this@SoundEffectsController.enabled
            }
        }

        @Suppress("DEPRECATION")
        runCatching {
            virtualizer = Virtualizer(0, 0).apply {
                enabled = this@SoundEffectsController.enabled
            }
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(0).apply {
                enabled = this@SoundEffectsController.enabled
            }
        }

        available = eqOk || bassBoost != null
        statusNote = if (!available) {
            "This phone restricts global Bluetooth DSP effects. Volume, playback, and sleep timer still work normally."
        } else {
            null
        }

        val eq = equalizer
        if (eq != null) {
            val count = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            bandLevels = MutableList(count) { idx ->
                val saved = prefs.getInt("$KEY_BAND_PREFIX$idx", Int.MIN_VALUE)
                if (saved != Int.MIN_VALUE) {
                    saved.coerceIn(minMb, maxMb)
                } else {
                    eq.getBandLevel(idx.toShort()).toInt().coerceIn(minMb, maxMb)
                }
            }
        } else {
            bandLevels = MutableList(5) { 0 }
        }

        applyAllToHardware()
        emitSnapshot()
    }

    fun setDspEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        prefs.edit().putBoolean(KEY_DSP_ENABLED, isEnabled).apply()
        applyAllToHardware()
        emitSnapshot()
    }

    fun selectSoundMode(mode: SoundMode) {
        currentMode = mode
        bassPercent = mode.bassBoostPercent
        virtualizerPercent = mode.virtualizerPercent
        if (!enabled && mode != SoundMode.STANDARD) {
            enabled = true
        }

        val eq = equalizer
        if (eq != null) {
            val range = eq.bandLevelRange
            val computed = SoundbarMath.computeBandLevelsForPreset(
                curve = mode.bandCurve,
                bandCount = eq.numberOfBands.toInt(),
                minMb = range[0].toInt(),
                maxMb = range[1].toInt()
            )
            bandLevels = computed.toMutableList()
        } else {
            bandLevels = SoundbarMath.computeBandLevelsForPreset(
                curve = mode.bandCurve,
                bandCount = 5,
                minMb = -1500,
                maxMb = 1500
            ).toMutableList()
        }

        persistSettings()
        applyAllToHardware()
        emitSnapshot()
    }

    fun setBassBoostPercent(percent: Int) {
        bassPercent = percent.coerceIn(0, 100)
        if (!enabled && bassPercent > 0) enabled = true
        persistSettings()
        applyAllToHardware()
        emitSnapshot()
    }

    fun setVirtualizerPercent(percent: Int) {
        virtualizerPercent = percent.coerceIn(0, 100)
        if (!enabled && virtualizerPercent > 0) enabled = true
        persistSettings()
        applyAllToHardware()
        emitSnapshot()
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        if (bandIndex !in bandLevels.indices) return
        val range = equalizer?.bandLevelRange
        val minMb = range?.get(0)?.toInt() ?: -1500
        val maxMb = range?.get(1)?.toInt() ?: 1500
        bandLevels[bandIndex] = levelMb.coerceIn(minMb, maxMb)
        if (!enabled) enabled = true
        persistSettings()
        applyAllToHardware()
        emitSnapshot()
    }

    fun resetFlat() {
        selectSoundMode(SoundMode.STANDARD)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }

    private fun persistSettings() {
        prefs.edit().apply {
            putBoolean(KEY_DSP_ENABLED, enabled)
            putString(KEY_SOUND_MODE, currentMode.name)
            putInt(KEY_BASS_PERCENT, bassPercent)
            putInt(KEY_VIRTUALIZER_PERCENT, virtualizerPercent)
            bandLevels.forEachIndexed { idx, mb ->
                putInt("$KEY_BAND_PREFIX$idx", mb)
            }
            apply()
        }
    }

    private fun applyAllToHardware() {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = enabled
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                bandLevels.forEachIndexed { idx, mb ->
                    if (idx < eq.numberOfBands) {
                        eq.setBandLevel(idx.toShort(), mb.coerceIn(minMb, maxMb).toShort())
                    }
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = enabled && bassPercent > 0
                if (bb.strengthSupported) {
                    val strength = ((bassPercent / 100f) * 1000f).roundToInt().coerceIn(0, 1000)
                    bb.setStrength(strength.toShort())
                }
            }
        }

        @Suppress("DEPRECATION")
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = enabled && virtualizerPercent > 0
                if (virt.strengthSupported) {
                    val strength =
                        ((virtualizerPercent / 100f) * 1000f).roundToInt().coerceIn(0, 1000)
                    virt.setStrength(strength.toShort())
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { le ->
                val gain = currentMode.loudnessGainMb
                le.enabled = enabled && gain > 0
                if (gain > 0) {
                    le.setTargetGain(gain)
                }
            }
        }
    }

    private fun emitSnapshot() {
        val eq = equalizer
        val bands = if (eq != null) {
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            List(eq.numberOfBands.toInt()) { idx ->
                val centerHz = (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(30)
                EqBandState(
                    index = idx,
                    centerFreqHz = centerHz,
                    levelMillibels = bandLevels.getOrElse(idx) { 0 },
                    minMillibels = minMb,
                    maxMillibels = maxMb
                )
            }
        } else {
            val fallbackFreqs = listOf(60, 230, 910, 3600, 14000)
            fallbackFreqs.mapIndexed { idx, hz ->
                EqBandState(
                    index = idx,
                    centerFreqHz = hz,
                    levelMillibels = bandLevels.getOrElse(idx) { 0 },
                    minMillibels = -1500,
                    maxMillibels = 1500
                )
            }
        }

        onSnapshotChanged(
            DspSnapshot(
                enabled = enabled,
                available = available,
                statusNote = statusNote,
                soundMode = currentMode,
                bassBoostPercent = bassPercent,
                virtualizerPercent = virtualizerPercent,
                bands = bands
            )
        )
    }

    companion object {
        private const val KEY_DSP_ENABLED = "dsp_enabled"
        private const val KEY_SOUND_MODE = "sound_mode"
        private const val KEY_BASS_PERCENT = "bass_percent"
        private const val KEY_VIRTUALIZER_PERCENT = "virtualizer_percent"
        private const val KEY_BAND_PREFIX = "eq_band_"
    }
}
