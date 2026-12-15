package com.nomoney.android.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import com.nomoney.ui.feedback.NoMoneyFeedback

/**
 * Android implementation of [NoMoneyFeedback]:
 * - Crisp haptic pulse tailored to success, delete/archive, or error.
 * - Subtle system acknowledgement tone (only when ringer is in normal mode).
 * - Short system toast confirming the action.
 */
class AndroidNoMoneyFeedback(
    private val context: Context,
) : NoMoneyFeedback {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun success(message: String) {
        vibrateSuccess()
        playTone(ToneGenerator.TONE_PROP_ACK, durationMs = 120, volume = 55)
        showToast(message)
    }

    override fun delete(message: String) {
        vibrateDelete()
        playTone(ToneGenerator.TONE_PROP_BEEP, durationMs = 90, volume = 48)
        showToast(message)
    }

    override fun error(message: String) {
        vibrateError()
        playTone(ToneGenerator.TONE_PROP_NACK, durationMs = 150, volume = 55)
        showToast(message)
    }

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun vibrateSuccess() {
        runCatching {
            val vibrator = resolveVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            } else {
                VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }

    private fun vibrateDelete() {
        runCatching {
            val vibrator = resolveVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            } else {
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }

    private fun vibrateError() {
        runCatching {
            val vibrator = resolveVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            val effect = VibrationEffect.createWaveform(longArrayOf(0L, 45L, 60L, 70L), -1)
            vibrator.vibrate(effect)
        }
    }

    private fun playTone(toneType: Int, durationMs: Int, volume: Int) {
        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
                tone.startTone(toneType, durationMs)
                mainHandler.postDelayed({ runCatching { tone.release() } }, durationMs + 150L)
            }
        }
    }

    private fun showToast(message: String) {
        if (message.isBlank()) return
        mainHandler.post {
            Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
        }
    }
}
