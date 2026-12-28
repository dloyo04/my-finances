package com.nomoney.android.glyph

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.nomoney.android.notifications.BankDraftNotifier
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy
import kotlinx.coroutines.CoroutineScope
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.feature.quickentry.quickEntryDraftContext
import com.nomoney.ingestion.domain.LocalFinancialModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

internal fun selectSpanishVoiceLocale(installed: List<String>, online: List<String>): String? =
    (installed + online).firstOrNull { Locale.forLanguageTag(it).language == "es" }

internal fun fallbackVoiceLocale(deviceLocale: Locale): String? =
    if (deviceLocale.language == "es") "es-ES" else null

/**
 * Official Nothing Phone (3) Glyph Toy Service for NoMoney.
 *
 * - Default: MINT or the corresponding active Retro Hardware alert; AOD is static and dim.
 * - Hold Glyph Button continuously for three seconds: REC listens, PRINT processes,
 *   then CLIP shows an accepted draft or JAM shows an error. A draft never produces the VAULT saved animation.
 * - Shorter system long press (`EVENT_CHANGE`): cycles through active notifications on release.
 */
private const val VOICE_FGS_NOTIFICATION_ID = 4209

class NoMoneyGlyphToyService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var glyphManager: GlyphMatrixManager? = null
    private val connectionCoordinator = GlyphConnectionCoordinator(
        postToMain = { mainHandler.post(it) },
        onRegister = {
            val gm = glyphManager ?: return@GlyphConnectionCoordinator false
            runCatching { gm.register(Glyph.DEVICE_23112) }.isSuccess
        },
        onReady = ::startRenderLoop,
        onDisconnected = {
            renderJob?.cancel()
            renderJob = null
        },
        onCancelVoice = ::cancelVoiceLifecycle,
    )
    private val glyphConnected: Boolean
        get() = connectionCoordinator.isConnected
    private var toyBound = false
    private var renderJob: Job? = null
    private var voiceInterpretationJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var voiceSession = 0L
    private var voiceActive = false
    private var voiceReleased = false
    private var voiceTimeout: Runnable? = null
    private var supportTimeout: Runnable? = null
    private var listeningStarted = false

    @Volatile
    private var isRecordingVoice = false

    @Volatile
    private var liveVoiceRms = 0.25f

    @Volatile
    private var voiceProfileId: String? = null

    @Volatile
    private var voiceHandled = false

    @Volatile
    private var isProcessingVoice = false

    private data class VoiceFeedback(val state: GlyphVisualState, val untilMs: Long)

    @Volatile
    private var voiceFeedback: VoiceFeedback? = null

    @Volatile
    private var manualAlertIndex = 0

    private val voiceHold = GlyphVoiceHold(
        schedule = { task, delayMs -> mainHandler.postDelayed(task, delayMs) },
        unschedule = mainHandler::removeCallbacks,
        onStart = { if (toyBound && glyphConnected) startVoiceHold() },
        onFinish = ::finishVoiceHold,
        onCycle = ::cycleActiveAlert,
        onCancel = ::clearVoiceSession,
    )

    private val toyHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY) {
                if (!toyBound) return
                val event = msg.data?.getString(GlyphToy.MSG_GLYPH_TOY_DATA)
                when (event) {
                    GlyphToy.EVENT_ACTION_DOWN -> { Log.d("NoMoneyGlyphVoice", "toy down"); if (glyphConnected) voiceHold.down() }
                    GlyphToy.EVENT_ACTION_UP -> { Log.d("NoMoneyGlyphVoice", "toy up"); voiceHold.up() }
                    GlyphToy.EVENT_CHANGE -> { Log.d("NoMoneyGlyphVoice", "toy change"); voiceHold.change() }
                    GlyphToy.EVENT_AOD -> {
                        Log.d("NoMoneyGlyphVoice", "toy aod")
                        cancelVoiceLifecycle()
                        voiceFeedback = null
                        renderSingleAodFrame()
                    }
                }
            } else {
                super.handleMessage(msg)
            }
        }
    }

    private val serviceMessenger = Messenger(toyHandler)

    override fun onBind(intent: Intent?): IBinder {
        toyBound = true
        ActiveGlyphAlertTracker.reconcileWithSystemShade(applicationContext)
        initGlyphManager()
        return serviceMessenger.binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return false
    }

    override fun onDestroy() {
        teardown()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun initGlyphManager() {
        val gm = runCatching { GlyphMatrixManager.getInstance(applicationContext) }.getOrNull() ?: return
        glyphManager = gm
        val binding = Any()
        connectionCoordinator.attach(binding)
        runCatching {
            gm.init(object : GlyphMatrixManager.Callback {
                override fun onServiceConnected(name: ComponentName?) {
                    connectionCoordinator.handleServiceConnected(binding)
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    connectionCoordinator.handleServiceDisconnected(binding)
                }
            })
        }
    }

    private fun startRenderLoop() {
        renderJob?.cancel()
        val startedMs = SystemClock.elapsedRealtime()
        renderJob = serviceScope.launch {
            var ticks = 0
            var lastState: GlyphVisualState? = null
            var stateStartedMs = startedMs
            while (isActive && glyphConnected) {
                val now = SystemClock.elapsedRealtime()
                if (ticks % 40 == 0 && !isRecordingVoice) {
                    ActiveGlyphAlertTracker.reconcileWithSystemShade(applicationContext)
                }
                ticks++

                val state = resolveCurrentVisualState(now)
                if (lastState != state) {
                    lastState = state
                    stateStartedMs = now
                }
                val temporary = NoMoneyAppGlyphController.activeTemporaryAnimation(now)
                    ?.takeIf { it.state == state }
                val tSec = (now - (temporary?.startedMs ?: stateStartedMs)) / 1000f

                val frame = GlyphMatrixShaderRenderer.renderFrame(
                    state = state,
                    timeSec = tSec,
                    voiceRms = liveVoiceRms,
                    budgetPercent = temporary?.budgetPercent ?: ActiveGlyphAlertTracker.budgetPercent,
                )
                runCatching { glyphManager?.setMatrixFrame(frame) }
                delay(50L) // 20 fps
            }
        }
    }

    private fun renderSingleAodFrame() {
        if (!toyBound || !glyphConnected) return
        ActiveGlyphAlertTracker.reconcileWithSystemShade(applicationContext)
        val frame = GlyphMatrixShaderRenderer.renderFrame(
            state = resolveAlertVisualState(),
            timeSec = 0f,
            budgetPercent = ActiveGlyphAlertTracker.budgetPercent,
            aod = true,
        )
        runCatching { glyphManager?.setMatrixFrame(frame) }
    }

    private fun resolveCurrentVisualState(nowMs: Long): GlyphVisualState {
        if (isRecordingVoice) return GlyphVisualState.VOICE_RECORDING
        if (isProcessingVoice) return GlyphVisualState.VOICE_PROCESSING
        voiceFeedback?.takeIf { nowMs < it.untilMs }?.let { return it.state }
        NoMoneyAppGlyphController.activeTemporaryAnimation(nowMs)?.let { return it.state }
        return resolveAlertVisualState()
    }

    private fun resolveAlertVisualState(): GlyphVisualState {
        val alerts = ActiveGlyphAlertTracker.activeAlerts.value.sortedByDescending { it.priority }
        if (alerts.isNotEmpty()) {
            return alerts[manualAlertIndex % alerts.size].visualState
        }
        return GlyphVisualState.IDLE
    }

    private fun cycleActiveAlert() {
        val count = ActiveGlyphAlertTracker.activeAlerts.value.size
        if (count > 1) {
            manualAlertIndex = (manualAlertIndex + 1) % count
        }
    }

    private fun startVoiceHold() {
        val hasMic = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic || Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(applicationContext)) {
            Log.w("NoMoneyGlyphVoice", "speech unavailable: micGranted=$hasMic")
            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
            return
        }
        if (voiceActive && !voiceReleased) return
        clearVoiceSession()
        voiceFeedback = null
        val session = ++voiceSession
        voiceActive = true
        voiceReleased = false
        voiceHandled = false
        voiceProfileId = GlobalContext.getOrNull()?.get<ActiveProfileConfig>()?.activeProfileId
        if (voiceProfileId == null) { clearVoiceSession(); return }
        liveVoiceRms = 0.30f
        promoteVoiceForeground()
        startRecognition(session)
    }

    private fun promoteVoiceForeground() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channelId = "nomoney_glyph_voice"
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Dictado por voz Glyph", NotificationManager.IMPORTANCE_LOW).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("NoMoney · Escuchando")
            .setContentText("Mantén pulsado para dictar tu movimiento")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(VOICE_FGS_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(VOICE_FGS_NOTIFICATION_ID, notification)
            }
        } catch (e: RuntimeException) {
            // Android 14+ may reject background microphone FGS; let SpeechRecognizer attempt fallback.
            Log.w("NoMoneyGlyphVoice", "foreground microphone promotion rejected: ${e.javaClass.simpleName}")
        }
    }

    private fun playRecReadyTone() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
            mainHandler.postDelayed({ runCatching { tone.release() } }, 200L)
        }
    }

    private fun startRecognition(session: Long) {
        if (Build.VERSION.SDK_INT < 31) return
        if (!voiceActive || voiceReleased || voiceSession != session) return
        try {
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(applicationContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                private fun current() = voiceActive && voiceSession == session
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!current()) return
                    Log.d("NoMoneyGlyphVoice", "speech ready")
                    if (!voiceReleased) {
                        isRecordingVoice = true
                        playRecReadyTone()
                    }
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    if (current()) liveVoiceRms = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    if (!current()) return
                    Log.w("NoMoneyGlyphVoice", "speech error=$error")
                    handleSpokenTranscript(null)
                }
                override fun onResults(results: Bundle?) {
                    if (!current()) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val finalResult = matches?.firstOrNull()
                    Log.d("NoMoneyGlyphVoice", "speech final received: hasResult=${!finalResult.isNullOrBlank()}")
                    handleSpokenTranscript(finalResult)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            fun intentFor(language: String? = null) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                if (language != null) putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                // Prevent Android VAD from cutting off mid-sentence before the user releases the Glyph button.
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 10_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 10_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 10_000L)
            }
            fun begin(language: String?, selection: String) {
                if (!voiceActive || voiceReleased || voiceSession != session || listeningStarted) return
                supportTimeout?.let(mainHandler::removeCallbacks)
                supportTimeout = null
                listeningStarted = true
                Log.d("NoMoneyGlyphVoice", "speech locale selection=$selection")
                try {
                    recognizer.startListening(intentFor(language))
                } catch (e: RuntimeException) {
                    Log.w("NoMoneyGlyphVoice", "speech startup failed: ${e.javaClass.simpleName}")
                    clearVoiceSession()
                    showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
                }
            }
            fun beginFallback() {
                val language = fallbackVoiceLocale(Locale.getDefault())
                begin(language, if (language == null) "default" else "Spanish fallback")
            }
            if (Build.VERSION.SDK_INT >= 33) {
                val timeout = Runnable {
                    if (!voiceActive || voiceReleased || voiceSession != session || listeningStarted) return@Runnable
                    Log.d("NoMoneyGlyphVoice", "speech support query timeout")
                    beginFallback()
                }
                supportTimeout = timeout
                mainHandler.postDelayed(timeout, 1200L)
                try {
                    recognizer.checkRecognitionSupport(intentFor(), mainExecutor, object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            if (!voiceActive || voiceReleased || voiceSession != session || listeningStarted) return
                            val language = selectSpanishVoiceLocale(
                                recognitionSupport.installedOnDeviceLanguages,
                                emptyList(),
                            )
                            begin(language, if (language == null) "default" else "supported Spanish")
                        }
                        override fun onError(error: Int) {
                            if (!voiceActive || voiceReleased || voiceSession != session || listeningStarted) return
                            Log.d("NoMoneyGlyphVoice", "speech support query error=$error")
                            beginFallback()
                        }
                    })
                } catch (e: RuntimeException) {
                    Log.d("NoMoneyGlyphVoice", "speech support query unavailable: ${e.javaClass.simpleName}")
                    beginFallback()
                }
            } else {
                beginFallback()
            }
        } catch (e: RuntimeException) {
            Log.w("NoMoneyGlyphVoice", "speech startup failed: ${e.javaClass.simpleName}")
            clearVoiceSession()
            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
        }
    }

    private fun finishVoiceHold() {
        if (!voiceActive || voiceReleased) return
        voiceReleased = true
        isRecordingVoice = false
        if (!listeningStarted) {
            Log.d("NoMoneyGlyphVoice", "speech released before listening")
            clearVoiceSession()
            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
            return
        }
        isProcessingVoice = true
        val session = voiceSession
        try {
            speechRecognizer?.stopListening()
        } catch (e: RuntimeException) {
            Log.w("NoMoneyGlyphVoice", "speech stop failed: ${e.javaClass.simpleName}")
            handleSpokenTranscript(null)
            return
        }
        if (!voiceActive || voiceSession != session) return
        val timeout = Runnable {
            if (voiceActive && voiceSession == session) {
                Log.d("NoMoneyGlyphVoice", "speech final timeout")
                handleSpokenTranscript(null)
            }
        }
        voiceTimeout = timeout
        mainHandler.postDelayed(timeout, 5000L)
    }

    private fun cancelVoiceLifecycle() {
        voiceHold.cancel()
        clearVoiceSession()
    }

    private fun clearVoiceSession() {
        voiceActive = false
        voiceSession++
        isRecordingVoice = false
        isProcessingVoice = false
        voiceInterpretationJob?.cancel()
        voiceInterpretationJob = null
        voiceTimeout?.let(mainHandler::removeCallbacks)
        voiceTimeout = null
        supportTimeout?.let(mainHandler::removeCallbacks)
        supportTimeout = null
        listeningStarted = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        voiceProfileId = null
        val recognizer = speechRecognizer
        speechRecognizer = null
        try {
            recognizer?.cancel()
        } catch (e: RuntimeException) {
            Log.w("NoMoneyGlyphVoice", "speech cancellation failed: ${e.javaClass.simpleName}")
        }
        try {
            recognizer?.destroy()
        } catch (e: RuntimeException) {
            Log.w("NoMoneyGlyphVoice", "speech cleanup failed: ${e.javaClass.simpleName}")
        }
    }

    private fun showVoiceFeedback(state: GlyphVisualState) {
        voiceFeedback = VoiceFeedback(state, SystemClock.elapsedRealtime() + 2200L)
    }

    private fun handleSpokenTranscript(transcript: String?) {
        if (voiceHandled || !voiceActive) return
        voiceHandled = true
        val profileId = voiceProfileId
        clearVoiceSession()

        if (transcript == null || profileId == null) {
            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
            return
        }
        if (!toyBound || !glyphConnected) return
        val koin = GlobalContext.getOrNull()
        if (koin == null) {
            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
            return
        }
        val interpretingSession = voiceSession
        isProcessingVoice = true
        voiceInterpretationJob = serviceScope.launch {
            try {
                if (koin.get<ActiveProfileConfig>().activeProfileId != profileId) {
                    withContext(Dispatchers.Main.immediate) {
                        if (voiceSession == interpretingSession && toyBound && glyphConnected) {
                            voiceInterpretationJob = null
                            isProcessingVoice = false
                            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
                        }
                    }
                    return@launch
                }
                val accounts = koin.get<AccountRepository>().getActive().first()
                val categories = koin.get<CategoryRepository>().getActive().first()
                val context = quickEntryDraftContext(profileId, accounts, categories)
                val draft = VoiceExpenseParser.parseToDraft(transcript, context, koin.getOrNull<LocalFinancialModel>())
                withContext(Dispatchers.Main.immediate) {
                    val currentProfileId = koin.get<ActiveProfileConfig>().activeProfileId
                    val canProceed = GlyphVoiceSessionGuard.canProceed(
                        isBound = toyBound,
                        isConnected = glyphConnected,
                        expectedSession = interpretingSession,
                        currentSession = voiceSession,
                        expectedProfileId = profileId,
                        currentProfileId = currentProfileId,
                    )
                    if (!canProceed) {
                        if (voiceSession == interpretingSession && toyBound && glyphConnected) {
                            voiceInterpretationJob = null
                            isProcessingVoice = false
                            showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
                        }
                        return@withContext
                    }
                    val draftCanCommit = draft != null && GlyphVoiceSessionGuard.canCommitDraft(
                        isBound = toyBound,
                        isConnected = glyphConnected,
                        expectedSession = interpretingSession,
                        currentSession = voiceSession,
                        expectedProfileId = profileId,
                        currentProfileId = currentProfileId,
                        draftProfileId = draft.profileId,
                    )
                    val accepted = draftCanCommit && draft != null && BankNotificationDraftStore(applicationContext).addDraft(draft)
                    if (accepted && draft != null) {
                        BankDraftNotifier.notifyDraft(applicationContext, draft, showBankDetection = false)
                    }
                    voiceInterpretationJob = null
                    isProcessingVoice = false
                    showVoiceFeedback(if (accepted) GlyphVisualState.VOICE_DRAFT_READY else GlyphVisualState.VOICE_ERROR)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("NoMoneyGlyphVoice", "local interpretation failed: ${error.javaClass.simpleName}")
                withContext(Dispatchers.Main.immediate) {
                    if (voiceSession == interpretingSession && toyBound && glyphConnected) {
                        voiceInterpretationJob = null
                        isProcessingVoice = false
                        showVoiceFeedback(GlyphVisualState.VOICE_ERROR)
                    }
                }
            }
        }
    }

    private fun teardown() {
        toyBound = false
        connectionCoordinator.detach()
        cancelVoiceLifecycle()
        voiceFeedback = null
        mainHandler.removeCallbacksAndMessages(null)
        renderJob?.cancel()
        renderJob = null
        val gm = glyphManager
        if (gm != null) {
            runCatching { gm.turnOff() }
            runCatching { gm.unInit() }
        }
        glyphManager = null
    }
}
