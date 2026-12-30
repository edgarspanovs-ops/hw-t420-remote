package com.t420remote.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundbarMathTest {

    @Test
    fun detectsSamsungT420BluetoothNames() {
        assertTrue(SoundbarMath.isLikelySamsungSoundbar("[AV] Samsung Soundbar T4-Series"))
        assertTrue(SoundbarMath.isLikelySamsungSoundbar("Samsung HW-T420"))
        assertTrue(SoundbarMath.isLikelySamsungSoundbar("Living Room Soundbar"))
        assertFalse(SoundbarMath.isLikelySamsungSoundbar("Pixel Buds Pro"))
        assertFalse(SoundbarMath.isLikelySamsungSoundbar(null))
        assertFalse(SoundbarMath.isLikelySamsungSoundbar("   "))
    }

    @Test
    fun convertsVolumeAndPercentWithClamping() {
        assertEquals(0, SoundbarMath.volumeToPercent(0, 15))
        assertEquals(100, SoundbarMath.volumeToPercent(15, 15))
        assertEquals(53, SoundbarMath.volumeToPercent(8, 15))
        assertEquals(0, SoundbarMath.volumeToPercent(5, 0))

        assertEquals(0, SoundbarMath.percentToVolume(-10, 15))
        assertEquals(15, SoundbarMath.percentToVolume(120, 15))
        assertEquals(8, SoundbarMath.percentToVolume(50, 15))
    }

    @Test
    fun computesInterpolatedEqBandsSafely() {
        val standard = SoundbarMath.computeBandLevelsForPreset(
            curve = SoundMode.STANDARD.bandCurve,
            bandCount = 5,
            minMb = -1500,
            maxMb = 1500
        )
        assertEquals(listOf(0, 0, 0, 0, 0), standard)

        val nightSevenBands = SoundbarMath.computeBandLevelsForPreset(
            curve = SoundMode.NIGHT.bandCurve,
            bandCount = 7,
            minMb = -1500,
            maxMb = 1500
        )
        assertEquals(7, nightSevenBands.size)
        // Night mode cuts deep bass strongly while slightly lifting mid-range vocals.
        assertTrue(nightSevenBands.first() < -500)
        assertTrue(nightSevenBands[3] > 0)
        assertTrue(nightSevenBands.all { it in -1500..1500 })
    }

    @Test
    fun formatsFrequenciesMillibelsAndCountdowns() {
        assertEquals("60Hz", SoundbarMath.formatFrequencyHz(60))
        assertEquals("1k", SoundbarMath.formatFrequencyHz(1000))
        assertEquals("3.6k", SoundbarMath.formatFrequencyHz(3600))

        assertEquals("+2.5 dB", SoundbarMath.formatMillibels(250))
        assertEquals("-3.0 dB", SoundbarMath.formatMillibels(-300))
        assertEquals("0.0 dB", SoundbarMath.formatMillibels(0))

        assertEquals("05:09", SoundbarMath.formatCountdown(309))
        assertEquals("00:00", SoundbarMath.formatCountdown(-5))
    }

    @Test
    fun rendersExpectedLedDisplayText() {
        val connected = RemoteUiState(
            connectionStatus = ConnectionStatus.CONNECTED,
            isAudioRoutedToBluetooth = true,
            volume = 7,
            maxVolume = 15
        )
        assertEquals("VOL 07", connected.ledDisplayText)

        assertEquals("MUTE", connected.copy(isMuted = true).ledDisplayText)
        assertEquals("FADE", connected.copy(isSleepFading = true).ledDisplayText)
        assertEquals(
            "NO BT",
            RemoteUiState(
                connectionStatus = ConnectionStatus.DISCONNECTED,
                isAudioRoutedToBluetooth = false
            ).ledDisplayText
        )
    }
}
