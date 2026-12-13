package com.magdytawfik.sabahmasa

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal enum class Pulse { TAP, TEN, COMPLETE }
internal fun pulseFor(counted: Int, target: Int) = when {
    counted >= target -> Pulse.COMPLETE
    counted % 10 == 0 -> Pulse.TEN
    else -> Pulse.TAP
}

class CountFeedback @Inject constructor(@ApplicationContext private val context: Context) {
    @Suppress("DEPRECATION")
    internal fun play(pulse: Pulse) {
        val v = if(Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator else context.getSystemService(Vibrator::class.java)
        if(v == null || !v.hasVibrator()) return
        val timings = when(pulse) {
            Pulse.TAP -> longArrayOf(0, 22)
            Pulse.TEN -> longArrayOf(0, 30, 65, 30)
            Pulse.COMPLETE -> longArrayOf(0, 45, 55, 45, 65, 115)
        }
        val strengths = when(pulse) {
            Pulse.TAP -> intArrayOf(0, 58)
            Pulse.TEN -> intArrayOf(0, 115, 0, 115)
            Pulse.COMPLETE -> intArrayOf(0, 135, 0, 135, 0, 185)
        }
        v.vibrate(if(v.hasAmplitudeControl()) VibrationEffect.createWaveform(timings,strengths,-1) else VibrationEffect.createWaveform(timings,-1))
    }
}
