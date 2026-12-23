package com.nomoney.android.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import com.nomoney.feature.settings.FeedbackSoundStyle
import com.nomoney.ui.feedback.NoMoneyFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class FeedbackKind { SUCCESS, DELETE, ERROR }

data class FeedbackBannerMessage(
    val id: Long,
    val text: String,
    val kind: FeedbackKind,
)

/**
 * Android implementation of [NoMoneyFeedback]:
 * - Crisp, full-strength haptic waveforms using [VibrationAttributes.USAGE_NOTIFICATION] so
 *   Nothing OS does not attenuate them.
 * - Soft, musical sine-wave micro-chimes synthesized via [AudioTrack] (no harsh ToneGenerator beeps).
 * - In-app top Nothing OS banner via [banner] (never overlaps the bottom dock); optional system
 *   [Toast] only for widget popups that immediately call `finish()`.
 */
class AndroidNoMoneyFeedback(
    context: Context,
    private val useSystemToast: Boolean = false,
    private val soundStyleProvider: () -> FeedbackSoundStyle = { FeedbackSoundStyle.NOTHING_CHIME },
    private val systemToneUriProvider: () -> String? = { null },
) : NoMoneyFeedback {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeToast: Toast? = null
    private var dismissJob: Job? = null

    private val _banner = MutableStateFlow<FeedbackBannerMessage?>(null)
    val banner: StateFlow<FeedbackBannerMessage?> = _banner.asStateFlow()

    override fun success(message: String) {
        vibrateEffect(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 65L, 55L, 85L),
                intArrayOf(0, 255, 0, 255),
                -1,
            ),
        )
        playStyledSound(FeedbackKind.SUCCESS)
        publishVisual(message, FeedbackKind.SUCCESS)
    }

    override fun delete(message: String) {
        vibrateEffect(VibrationEffect.createOneShot(110L, 255))
        playStyledSound(FeedbackKind.DELETE)
        publishVisual(message, FeedbackKind.DELETE)
    }

    override fun error(message: String) {
        vibrateEffect(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 80L, 55L, 80L, 55L, 100L),
                intArrayOf(0, 255, 0, 255, 0, 255),
                -1,
            ),
        )
        playStyledSound(FeedbackKind.ERROR)
        publishVisual(message, FeedbackKind.ERROR)
    }

    fun previewSoundStyle(style: FeedbackSoundStyle) {
        vibrateEffect(VibrationEffect.createOneShot(45L, 220))
        playStyledSound(FeedbackKind.SUCCESS, overrideStyle = style)
    }

    private fun playStyledSound(kind: FeedbackKind, overrideStyle: FeedbackSoundStyle? = null) {
        val style = overrideStyle ?: soundStyleProvider()
        if (style == FeedbackSoundStyle.SILENT) return
        when (style) {
            FeedbackSoundStyle.NOTHING_CHIME -> when (kind) {
                FeedbackKind.SUCCESS -> playChime(784.0, 1175.0, 110, harmonic = false)
                FeedbackKind.DELETE -> playChime(523.0, 349.0, 100, harmonic = false)
                FeedbackKind.ERROR -> playChime(280.0, 220.0, 140, harmonic = false)
            }
            FeedbackSoundStyle.DOT_POP -> when (kind) {
                FeedbackKind.SUCCESS -> playChime(920.0, 1120.0, 50, harmonic = false)
                FeedbackKind.DELETE -> playChime(440.0, 300.0, 50, harmonic = false)
                FeedbackKind.ERROR -> playChime(240.0, 190.0, 75, harmonic = false)
            }
            FeedbackSoundStyle.COIN_BELL -> when (kind) {
                FeedbackKind.SUCCESS -> playChime(1046.5, 1568.0, 150, harmonic = true)
                FeedbackKind.DELETE -> playChime(659.0, 440.0, 120, harmonic = true)
                FeedbackKind.ERROR -> playChime(311.0, 233.0, 150, harmonic = true)
            }
            FeedbackSoundStyle.SYSTEM_TONE -> playSystemTone()
            FeedbackSoundStyle.SILENT -> Unit
        }
    }

    private fun playSystemTone() {
        val uriString = systemToneUriProvider() ?: return
        scope.launch {
            runCatching {
                val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (audioManager?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@launch
                val uri = Uri.parse(uriString)
                val ringtone = RingtoneManager.getRingtone(appContext, uri) ?: return@launch
                ringtone.play()
                delay(1_800L)
                if (ringtone.isPlaying) {
                    ringtone.stop()
                }
            }
        }
    }

    fun dismissBanner() {
        dismissJob?.cancel()
        _banner.value = null
    }

    private fun publishVisual(message: String, kind: FeedbackKind) {
        if (message.isBlank()) return
        if (useSystemToast) {
            mainHandler.post {
                activeToast?.cancel()
                activeToast = Toast.makeText(appContext, message, Toast.LENGTH_SHORT).also { it.show() }
            }
        } else {
            val id = System.nanoTime()
            _banner.value = FeedbackBannerMessage(id = id, text = message, kind = kind)
            dismissJob?.cancel()
            dismissJob = scope.launch {
                delay(2_200L)
                if (_banner.value?.id == id) {
                    _banner.value = null
                }
            }
        }
    }

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun vibrateEffect(effect: VibrationEffect) {
        runCatching {
            val vibrator = resolveVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_NOTIFICATION)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }
        }
    }

    /**
     * Synthesizes a short, soft, musical two-step sine chime with smooth attack/decay
     * envelope so it sounds crisp and modern (never like a harsh dial-tone).
     */
    private fun playChime(freqStartHz: Double, freqEndHz: Double, durationMs: Int, harmonic: Boolean = false) {
        scope.launch {
            runCatching {
                val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (audioManager?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@launch

                val sampleRate = 24_000
                val totalSamples = (sampleRate * durationMs) / 1000
                val half = totalSamples / 2
                val pcm = ShortArray(totalSamples)
                var phase = 0.0
                var harmonicPhase = 0.0
                for (i in 0 until totalSamples) {
                    val freq = if (i < half) freqStartHz else freqEndHz
                    phase += 2.0 * PI * freq / sampleRate
                    harmonicPhase += 2.0 * PI * (freq * 2.0) / sampleRate
                    val env = when {
                        i < 120 -> i / 120.0
                        i > totalSamples - 600 -> ((totalSamples - i).coerceAtLeast(0)) / 600.0
                        else -> 1.0
                    }
                    val wave = if (harmonic) (sin(phase) * 0.72 + sin(harmonicPhase) * 0.28) else sin(phase)
                    val sample = wave * env * 0.45 * Short.MAX_VALUE
                    pcm[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(durationMs + 80L)
                track.stop()
                track.release()
            }
        }
    }
}
