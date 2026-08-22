package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.example.util.HapticFeedbackUtility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DinnerBellService(
    private val context: Context,
    private val hapticUtility: HapticFeedbackUtility
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val _isDinnerBellActive = MutableStateFlow(false)
    val isDinnerBellActive: StateFlow<Boolean> = _isDinnerBellActive.asStateFlow()

    private val _dinnerBellSender = MutableStateFlow("Kitchen Command")
    val dinnerBellSender: StateFlow<String> = _dinnerBellSender.asStateFlow()

    /**
     * Triggers the Dinner Bell alert:
     * 1. Requests Audio Focus to dim/duck background media playback on Kitchen Tablet / TV
     * 2. Triggers physical haptic vibration pulse
     * 3. Sets state to activate the full-screen overlay
     */
    fun triggerDinnerBell(senderName: String = "Kitchen Command") {
        _dinnerBellSender.value = senderName
        _isDinnerBellActive.value = true

        dimMediaPlayback()
        hapticUtility.playCallParentsHaptic()
        Log.d("DinnerBellService", "Dinner Bell triggered by $senderName. Media playback dimmed.")
    }

    /**
     * Dismisses the Dinner Bell:
     * 1. Restores background media playback volume (abandons audio focus)
     * 2. Clears full-screen overlay state
     */
    fun dismissDinnerBell() {
        _isDinnerBellActive.value = false
        restoreMediaPlayback()
        Log.d("DinnerBellService", "Dinner Bell dismissed. Media volume restored.")
    }

    private fun dimMediaPlayback() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val playbackAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(playbackAttributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { focusChange ->
                        if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                            // Focus lost
                        }
                    }
                    .build()

                focusRequest?.let { audioManager?.requestAudioFocus(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (e: Exception) {
            Log.e("DinnerBellService", "Could not request audio focus for dimming", e)
        }
    }

    private fun restoreMediaPlayback() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            Log.e("DinnerBellService", "Could not abandon audio focus", e)
        }
    }
}
