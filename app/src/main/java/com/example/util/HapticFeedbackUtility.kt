package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackUtility(private val context: Context) {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Triggered when a task or chore is completed/updated.
     * Double tactile bump pattern.
     */
    fun playTaskUpdatedHaptic() {
        val pattern = longArrayOf(0, 40, 60, 80)
        vibratePattern(pattern)
    }

    /**
     * Triggered when a scribble or note is received on Pocket Pulse.
     * Triple gentle pulse pattern.
     */
    fun playNoteReceivedHaptic() {
        val pattern = longArrayOf(0, 50, 50, 50, 50, 100)
        vibratePattern(pattern)
    }

    /**
     * Triggered when Kid-Safe mode 'Call Parents' button or emergency alert is pressed.
     * Strong urgent pulse pattern.
     */
    fun playCallParentsHaptic() {
        val pattern = longArrayOf(0, 150, 80, 150, 80, 300)
        vibratePattern(pattern)
    }

    /**
     * Triggered when local P2P sync pulse is exchanged.
     */
    fun playSyncPulseHaptic() {
        val pattern = longArrayOf(0, 30, 40, 30)
        vibratePattern(pattern)
    }

    private fun vibratePattern(pattern: LongArray) {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(pattern, -1)
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        }
    }
}
