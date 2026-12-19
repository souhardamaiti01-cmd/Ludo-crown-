package com.example.game

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight procedural sound effects & haptic feedback controller with zero external audio assets.
 */
class SoundHaptics(private val context: Context) {
    var soundEnabled: Boolean = true
    var vibrationEnabled: Boolean = true

    private val scope = CoroutineScope(Dispatchers.Default)
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!soundEnabled) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun vibrateMs(ms: Long) {
        if (!vibrationEnabled) return
        try {
            val v = vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    fun tap() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
        vibrateMs(18)
    }

    fun diceRoll() {
        vibrateMs(35)
        if (!soundEnabled) return
        scope.launch {
            repeat(3) {
                playTone(ToneGenerator.TONE_PROP_BEEP2, 40)
                delay(55)
            }
        }
    }

    fun tokenHop() {
        playTone(ToneGenerator.TONE_PROP_ACK, 45)
        vibrateMs(20)
    }

    fun capture() {
        vibrateMs(90)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 90)
            delay(80)
            playTone(ToneGenerator.TONE_SUP_ERROR, 110)
        }
    }

    fun homeGoal() {
        vibrateMs(70)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_PROP_BEEP, 80)
            delay(90)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        }
    }

    fun ladderClimb() {
        vibrateMs(50)
        if (!soundEnabled) return
        scope.launch {
            playTone(ToneGenerator.TONE_PROP_ACK, 70)
            delay(80)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        }
    }

    fun snakeBite() {
        vibrateMs(110)
        playTone(ToneGenerator.TONE_SUP_BUSY, 180)
    }

    fun winFanfare() {
        vibrateMs(140)
        if (!soundEnabled) return
        scope.launch {
            listOf(
                ToneGenerator.TONE_PROP_BEEP to 110,
                ToneGenerator.TONE_PROP_BEEP2 to 110,
                ToneGenerator.TONE_PROP_ACK to 220
            ).forEach { (tone, dur) ->
                playTone(tone, dur)
                delay(dur + 30L)
            }
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {
        }
    }
}
