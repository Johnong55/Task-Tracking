package com.kinetic.app.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.roundToInt

/**
 * Tactile haptic engine wrapping Android [Vibrator] / [VibratorManager] APIs
 * for mechanical rotary detents, escalating hold-to-ignite ramps, and circuit completion bursts.
 */
class KineticHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val supportsAmplitude: Boolean
        get() = vibrator?.hasAmplitudeControl() == true

    /**
     * Mechanical click emitted on each rotary dial step.
     * Major detents (25m, 45m, 60m, 90m) emit a firmer metallic snap.
     */
    fun rotaryTick(isMajorDetent: Boolean) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !isMajorDetent) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            return
        }

        val durationMs = if (isMajorDetent) 16L else 8L
        val amplitude = if (supportsAmplitude) {
            if (isMajorDetent) 165 else 75
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    /**
     * Escalating kinetic pulse while the user holds the 1.5-second ignition ring.
     * @param progress normalized hold progress in [0f, 1f].
     */
    fun ignitionRampTick(progress: Float) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        val clamped = progress.coerceIn(0f, 1f)
        val durationMs = (8L + (14f * clamped).toLong())
        val amplitude = if (supportsAmplitude) {
            (45 + (clamped * 185f)).roundToInt().coerceIn(30, 235)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    }

    /**
     * Heavy mechanical engagement thump when Focus Mode locks in.
     */
    fun ignitionCommit() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        val timings = longArrayOf(0L, 28L, 38L, 65L)
        val amplitudes = if (supportsAmplitude) {
            intArrayOf(0, 140, 0, 255)
        } else {
            intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    }

    /**
     * Crisp three-pulse harmonic pattern when completing a constellation node or forging a Relic.
     */
    fun milestoneComplete() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        val timings = longArrayOf(0L, 18L, 55L, 24L, 65L, 48L)
        val amplitudes = if (supportsAmplitude) {
            intArrayOf(0, 110, 0, 175, 0, 245)
        } else {
            intArrayOf(
                0,
                VibrationEffect.DEFAULT_AMPLITUDE,
                0,
                VibrationEffect.DEFAULT_AMPLITUDE,
                0,
                VibrationEffect.DEFAULT_AMPLITUDE
            )
        }
        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    }
}
