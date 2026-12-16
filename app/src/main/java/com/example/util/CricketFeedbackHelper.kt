package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class CricketFeedbackHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            Log.w("CricketFeedback", "Vibrator unavailable: ${e.message}")
            null
        }
    }

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.w("CricketFeedback", "Failed to initialize TTS: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            try {
                val result = tts?.setLanguage(Locale.US)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w("CricketFeedback", "US English TTS not supported, trying default")
                    tts?.language = Locale.getDefault()
                }
                tts?.setSpeechRate(1.05f)
                tts?.setPitch(1.0f)
                isTtsReady = true
            } catch (e: Exception) {
                Log.w("CricketFeedback", "Error configuring TTS: ${e.message}")
            }
        }
    }

    // --- Haptic Feedback Patterns ---

    fun triggerBoundaryFour(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        vibratePattern(longArrayOf(0, 70, 60, 90), intArrayOf(0, 180, 0, 240))
    }

    fun triggerBoundarySix(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        vibratePattern(longArrayOf(0, 90, 50, 110, 50, 160), intArrayOf(0, 200, 0, 230, 0, 255))
    }

    fun triggerWicket(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        vibratePattern(longArrayOf(0, 280, 80, 180), intArrayOf(0, 255, 0, 220))
    }

    fun triggerNoBall(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        vibratePattern(longArrayOf(0, 120, 60, 120), intArrayOf(0, 220, 0, 220))
    }

    fun triggerMilestone(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        vibratePattern(longArrayOf(0, 100, 50, 100, 50, 200), intArrayOf(0, 180, 0, 200, 0, 255))
    }

    fun triggerGenericTap(isHapticEnabled: Boolean = true) {
        if (!isHapticEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(25)
            }
        } catch (_: Exception) {}
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(timings, -1)
            }
        } catch (e: Exception) {
            Log.w("CricketFeedback", "Vibration failed: ${e.message}")
        }
    }

    // --- Audio Voice Commentary ---

    fun speak(phrase: String, isSoundEnabled: Boolean = true) {
        if (!isSoundEnabled || !isTtsReady || phrase.isBlank()) return
        try {
            tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "cricket_call_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w("CricketFeedback", "TTS speak failed: ${e.message}")
        }
    }

    fun announceDelivery(
        runsOffBat: Int,
        extraType: String?,
        isWicket: Boolean,
        wicketTypeLabel: String?,
        batterName: String?,
        isFreeHitNext: Boolean,
        batterScore: Int = 0,
        isSoundEnabled: Boolean = true
    ) {
        if (!isSoundEnabled) return

        val message = when {
            isWicket -> {
                val method = wicketTypeLabel ?: "Out"
                "Out! $method! Wicket down for $batterName."
            }
            extraType == "NO_BALL" -> "No ball! Free hit on the next delivery!"
            extraType == "WIDE" -> "Wide ball called by the umpire."
            runsOffBat == 6 -> "Six runs! Dispatched cleanly over the boundary ropes!"
            runsOffBat == 4 -> "Four runs! Pierces the outfield for four!"
            batterScore in 50..53 -> "Fifty! A wonderful half century for $batterName!"
            batterScore in 100..103 -> "Century! A sensational hundred for $batterName!"
            runsOffBat == 1 -> "Single taken."
            runsOffBat == 2 -> "Two runs taken quickly."
            runsOffBat == 3 -> "Three runs taken."
            runsOffBat == 0 && (extraType == null || extraType == "NONE") -> "Dot ball."
            else -> "$runsOffBat runs."
        }

        speak(message, isSoundEnabled)
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
    }
}
