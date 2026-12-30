package com.t420remote.app.controller

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.t420remote.app.model.SoundbarMath

data class AudioSnapshot(
    val volume: Int,
    val maxVolume: Int,
    val isMuted: Boolean,
    val isMusicPlaying: Boolean
)

class AudioController(
    private val context: Context,
    private val onSnapshotChanged: (AudioSnapshot) -> Unit
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var receiverRegistered = false
    private var lastNonZeroVolume: Int = 8

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
            ContextCompat.registerReceiver(
                context,
                volumeReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stop() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(volumeReceiver) }
            receiverRegistered = false
        }
    }

    fun currentSnapshot(): AudioSnapshot {
        val manager = audioManager ?: return AudioSnapshot(0, 15, false, false)
        val vol = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val muted = manager.isStreamMute(AudioManager.STREAM_MUSIC) || vol == 0
        if (vol > 0) {
            lastNonZeroVolume = vol
        }
        return AudioSnapshot(
            volume = vol,
            maxVolume = max,
            isMuted = muted,
            isMusicPlaying = manager.isMusicActive
        )
    }

    fun refresh() {
        onSnapshotChanged(currentSnapshot())
    }

    fun volumeUp() {
        audioManager?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            0
        )
        refresh()
    }

    fun volumeDown() {
        audioManager?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            0
        )
        refresh()
    }

    fun setVolume(step: Int) {
        val manager = audioManager ?: return
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = step.coerceIn(0, max)
        if (target > 0) {
            lastNonZeroVolume = target
        }
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        refresh()
    }

    fun setVolumePercent(percent: Int) {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        setVolume(SoundbarMath.percentToVolume(percent, max))
    }

    fun toggleMute() {
        val manager = audioManager ?: return
        val currentVol = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val isCurrentlyMuted = manager.isStreamMute(AudioManager.STREAM_MUSIC) || currentVol == 0

        if (isCurrentlyMuted) {
            manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            if (manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                val restoreTarget = lastNonZeroVolume.coerceAtLeast(2)
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, restoreTarget, 0)
            }
        } else {
            lastNonZeroVolume = currentVol
            manager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
            if (!manager.isStreamMute(AudioManager.STREAM_MUSIC) &&
                manager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
            ) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            }
        }
        refresh()
    }

    fun playPause() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun pause() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)

    fun stopPlayback() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_STOP)

    fun nextTrack() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)

    fun previousTrack() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    private fun dispatchMediaKey(keyCode: Int) {
        val manager = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        manager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        manager.dispatchMediaKeyEvent(KeyEvent(now, now + 20, KeyEvent.ACTION_UP, keyCode, 0))
        refresh()
    }
}
