package com.nomoney.android

import com.nomoney.exchange.domain.VesQuoteTable
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.android.assistant.AssistantChatScreen
import com.nomoney.android.assistant.LocalFinancialChatService
import com.nomoney.android.ingestion.StatementImportPanel
import com.nomoney.android.mcp.McpServerController
import com.nomoney.android.mcp.McpServerScreen
import org.koin.core.context.GlobalContext
import com.nomoney.feature.quickentry.QuickEntryReview
import com.nomoney.android.feedback.AndroidNoMoneyFeedback
import com.nomoney.android.feedback.NoMoneyFeedbackBanner
import com.nomoney.android.glyph.ActiveGlyphAlert
import com.nomoney.android.glyph.ActiveGlyphAlertTracker
import com.nomoney.android.glyph.GlyphVisualState
import com.nomoney.android.glyph.GlyphMatrixShaderRenderer
import com.nomoney.android.glyph.NoMoneyAppGlyphController
import com.nomoney.android.notifications.BankDraftNotifier
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.android.notifications.BankNotificationListenerService
import com.nomoney.android.notifications.NoMoneyAlertEvaluator
import com.nomoney.android.notifications.NoMoneyAlertNotifier
import com.nomoney.android.notifications.quickEntryRouteFromIntent
import com.nomoney.android.notifications.savedDraftCallback
import com.nomoney.android.preferences.AppPreferences
import com.nomoney.android.security.ExportBackupEncryptionSheet
import com.nomoney.android.security.ImportBackupPassphraseSheet
import com.nomoney.android.security.SecurityGateOverlay
import com.nomoney.android.security.canUseBiometrics
import com.nomoney.android.security.launchBiometricUnlock
import com.nomoney.android.share.SharedReceiptParser
import com.nomoney.android.shell.AccountsRoute as ShellAccountsRoute
import com.nomoney.android.shell.NoMoneyShell
import com.nomoney.android.shell.PendingDraftsScreen
import com.nomoney.android.shell.StatementImportScreen
import com.nomoney.android.shell.ConverterRoute as ShellConverterRoute
import com.nomoney.android.shell.QuickEntryNavRoute
import com.nomoney.android.startup.StartupState
import com.nomoney.android.startup.StartupLoading
import com.nomoney.android.startup.StartupViewModel
import com.nomoney.android.widget.NoMoneyWidgetUpdater
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.feature.accounts.AccountsRoute as AccountsFeatureRoute
import com.nomoney.feature.backup.BackupRoute as BackupFeatureRoute
import com.nomoney.feature.budgets.BudgetsRoute as BudgetsFeatureRoute
import com.nomoney.feature.categories.CategoriesRoute
import com.nomoney.feature.categories.CategoryEditRoute
import com.nomoney.feature.goals.GoalsRoute as GoalsFeatureRoute
import com.nomoney.feature.ledger.DashboardBankDraftItem
import com.nomoney.feature.ledger.DashboardPagoMovilItem
import com.nomoney.feature.ledger.DashboardProfileOption
import com.nomoney.feature.ledger.DashboardRatesStrip
import com.nomoney.feature.ledger.DashboardRoute
import com.nomoney.feature.ledger.DashboardViewModel
import com.nomoney.feature.ledger.EditTransactionRoute
import com.nomoney.feature.ledger.debtposition.DebtPositionRoute
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.feature.ledger.TransactionDetailRoute
import com.nomoney.feature.ledger.TransactionsListRoute
import com.nomoney.feature.onboarding.OnboardingRoute
import com.nomoney.feature.onboarding.OnboardingViewModel
import com.nomoney.feature.quickentry.QuickEntryMode
import com.nomoney.feature.quickentry.QuickEntryPrefill
import com.nomoney.feature.quickentry.QuickEntryRoute as QuickEntryFeatureRoute
import com.nomoney.feature.quickentry.QuickEntryTemplate
import com.nomoney.feature.rates.ConverterRoute as RatesConverterRoute
import com.nomoney.feature.rates.ConverterViewModel
import com.nomoney.feature.recurring.RecurringRoute as RecurringFeatureRoute
import com.nomoney.feature.reports.ReportsRoute as ReportsFeatureRoute
import com.nomoney.feature.settings.AppThemeMode
import com.nomoney.feature.settings.SettingsRoute
import com.nomoney.android.intelligence.LocalIntelligenceSettings
import com.nomoney.android.intelligence.LocalIntelligenceManager
import com.nomoney.feature.sources.SourceEditRoute as SourceEditFeatureRoute
import com.nomoney.feature.sources.SourcesRoute as SourcesFeatureRoute
import com.nomoney.backup.domain.RestoreResult
import com.nomoney.backup.usecase.RestoreBackupUseCase
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.onboarding.domain.OnboardingStateRepository
import com.nomoney.feature.settings.SettingsSecurityUiState
import com.nomoney.security.port.BackupCryptoPort
import com.nomoney.security.port.SecurityStoragePort
import com.nomoney.ui.button.FilledButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

/**
 * Main entry Activity and the app's composition root.
 *
 * Applies [NothingSurfaceStyle] and the full-bleed Nothing dot-matrix canvas,
 * hosts the startup gate + shell, handles Storage Access Framework (SAF)
 * backup export/import, and dispatches deep-link intents from Glance widgets.
 */
class MainActivity : FragmentActivity() {

    companion object {
        const val EXTRA_LAUNCH_TARGET = "nomoney_launch_target"
        const val TARGET_QUICK_ENTRY = "quick_entry"
        const val TARGET_CONVERTER = "converter"
        const val TARGET_ACCOUNTS = "accounts"
        const val EXTRA_QE_MODE = "nomoney_qe_mode"
        const val EXTRA_QE_AMOUNT = "nomoney_qe_amount"
        const val EXTRA_QE_CURRENCY = "nomoney_qe_currency"
        const val EXTRA_QE_CATEGORY = "nomoney_qe_category"
        const val EXTRA_QE_ACCOUNT = "nomoney_qe_account"
        const val EXTRA_QE_NOTE = "nomoney_qe_note"
        const val EXTRA_BANK_DRAFT_ID = "nomoney_bank_draft_id"
    }

    private fun confirmRestoreIfNeeded(
        content: String,
        useCase: RestoreBackupUseCase,
        onError: (String) -> Unit,
        onReady: (Boolean) -> Unit,
    ) {
        val needsConfirmation = try {
            useCase.requiresMetadataConfirmation(content)
        } catch (error: Exception) {
            onError(error.message ?: "Archivo de respaldo inválido.")
            return
        }
        if (!needsConfirmation) {
            onReady(false)
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Información de deudas y etiquetas incompleta")
            .setMessage("Este respaldo no contiene todos los datos de deudas y etiquetas. No se pueden recuperar de este archivo. Al restaurar se reemplazarán los datos actuales. ¿Deseas continuar?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Restaurar") { _, _ -> onReady(true) }
            .show()
    }

    private val launchActionState = mutableStateOf<Any?>(null)
    private val lockedState = mutableStateOf(false)
    private var backgroundedAtElapsedMs: Long = 0L
    private var securityStorageRef: SecurityStoragePort? = null

    override fun onStop() {
        super.onStop()
        backgroundedAtElapsedMs = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        val settings = securityStorageRef?.settings?.value ?: return
        if (settings.lockEnabled && backgroundedAtElapsedMs > 0L) {
            val elapsedSec = (SystemClock.elapsedRealtime() - backgroundedAtElapsedMs) / 1000L
            if (elapsedSec >= settings.autoLockTimeoutSeconds) {
                lockedState.value = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchActionState.value = parseLaunchAction(intent)

        setContent {
            val appPreferences: AppPreferences = koinInject()
            val securityStorage: SecurityStoragePort = koinInject()
            val backupCrypto: BackupCryptoPort = koinInject()
            securityStorageRef = securityStorage
            val securitySettings by securityStorage.settings.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (securityStorage.settings.value.lockEnabled) {
                    lockedState.value = true
                }
            }
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val widgetPresets by appPreferences.widgetPresets.collectAsStateWithLifecycle()
            val favoriteAccountId by appPreferences.favoriteAccountId.collectAsStateWithLifecycle()
            val walletAccountIds by appPreferences.walletAccountIds.collectAsStateWithLifecycle()
            val accountVisuals by appPreferences.accountVisuals.collectAsStateWithLifecycle()
            val pagoMovilProfiles by appPreferences.pagoMovilProfiles.collectAsStateWithLifecycle()
            val privacyHidden by appPreferences.privacyHidden.collectAsStateWithLifecycle()
            val feedbackSoundStyle by appPreferences.feedbackSoundStyle.collectAsStateWithLifecycle()
            val systemToneUri by appPreferences.systemToneUri.collectAsStateWithLifecycle()
            val systemToneName by appPreferences.systemToneName.collectAsStateWithLifecycle()
            val bankDraftStore = remember { BankNotificationDraftStore(applicationContext) }
            val draftScope = rememberCoroutineScope()
            val discardDraft: (String) -> Unit = { id ->
                draftScope.launch(Dispatchers.IO) {
                    if (bankDraftStore.removeDraft(id)) BankDraftNotifier.cancel(applicationContext, id)
                }
            }
            val pendingBankDrafts by bankDraftStore.drafts.collectAsStateWithLifecycle()
            // Statement imports stage drafts without posting a notification for every row.
            androidx.compose.runtime.LaunchedEffect(pendingBankDrafts) {
                ActiveGlyphAlertTracker.reconcileWithSystemShade(applicationContext)
            }
            var notificationAccessGranted by remember {
                mutableStateOf(BankNotificationListenerService.isNotificationAccessGranted(applicationContext))
            }
            var microphoneGranted by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(
                        applicationContext,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED,
                )
            }
            val activityLifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(activityLifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        notificationAccessGranted =
                            BankNotificationListenerService.isNotificationAccessGranted(applicationContext)
                        microphoneGranted = ContextCompat.checkSelfPermission(
                            applicationContext,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        ActiveGlyphAlertTracker.reconcileWithSystemShade(applicationContext)
                    }
                }
                activityLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { activityLifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            val view = LocalView.current
            SideEffect {
                val barColor = if (darkTheme) 0xFF000000.toInt() else 0xFFECECE9.toInt()
                @Suppress("DEPRECATION")
                window.statusBarColor = barColor
                @Suppress("DEPRECATION")
                window.navigationBarColor = barColor
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
                if (securitySettings.hideInRecents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val feedback = remember {
                AndroidNoMoneyFeedback(
                    context = applicationContext,
                    useSystemToast = false,
                    soundStyleProvider = { appPreferences.feedbackSoundStyle.value },
                    systemToneUriProvider = { appPreferences.systemToneUri.value },
                )
            }
            val postNotificationsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { }
            val recordAudioLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                microphoneGranted = granted
                if (granted) {
                    feedback.success("Micrófono listo para Glyph")
                }
            }
            androidx.compose.runtime.LaunchedEffect(notificationAccessGranted) {
                if (notificationAccessGranted &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !BankDraftNotifier.canPostNotifications(applicationContext)
                ) {
                    postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val systemTonePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                    }
                    val title = pickedUri?.let { uri ->
                        runCatching { RingtoneManager.getRingtone(applicationContext, uri)?.getTitle(applicationContext) }
                            .getOrNull()
                    }
                    appPreferences.setSystemTone(pickedUri?.toString(), title)
                    if (pickedUri != null) {
                        feedback.previewSoundStyle(com.nomoney.feature.settings.FeedbackSoundStyle.SYSTEM_TONE)
                    }
                }
            }
            val activeFeedbackBanner by feedback.banner.collectAsStateWithLifecycle()
            CompositionLocalProvider(
                LocalNoMoneyFeedback provides feedback,
                LocalPrivacyHidden provides privacyHidden,
            ) {
            NoMoneyTheme(darkTheme = darkTheme, surfaceStyle = NothingSurfaceStyle) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nothingDotMatrixBackground(darkTheme),
                ) {
                    val startupViewModel: StartupViewModel = koinViewModel()
                    val startup by startupViewModel.state.collectAsStateWithLifecycle()

                    val startupMotion = NoMoneyTheme.motion
                    Crossfade(
                        targetState = startup,
                        animationSpec = tween(startupMotion.standard, easing = startupMotion.enter),
                        label = "startup",
                    ) { startupState ->
                        when (startupState) {
                            StartupState.Loading -> StartupLoading(active = startup == StartupState.Loading)

                            StartupState.Failed -> StartupFailure(onRetry = startupViewModel::resolve)

                            StartupState.FirstRun -> {
                                val onboardingViewModel: OnboardingViewModel = koinViewModel()
                                val onboardingState by onboardingViewModel.state.collectAsStateWithLifecycle()
                                val restoreBackupUseCase: RestoreBackupUseCase = koinInject()
                                val onboardingStateRepository: OnboardingStateRepository = koinInject()
                                val restoreScope = rememberCoroutineScope()
                                var restoreError by remember { mutableStateOf<String?>(null) }

                                val firstRunRestoreLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.OpenDocument(),
                                ) { uri ->
                                    if (uri != null) {
                                        val content = runCatching {
                                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                                        }.getOrNull()
                                        if (content == null) {
                                            restoreError = "No se pudo leer el archivo seleccionado."
                                        } else {
                                            restoreError = null
                                            confirmRestoreIfNeeded(content, restoreBackupUseCase, { restoreError = it }) { confirmed ->
                                                restoreScope.launch {
                                                    val result = runCatching { restoreBackupUseCase(content, confirmed) }
                                                    result.onSuccess { res ->
                                                        when (res) {
                                                            is RestoreResult.Success -> {
                                                                onboardingStateRepository.markSetupComplete()
                                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                                feedback.success("Respaldo restaurado")
                                                                startupViewModel.resolve()
                                                            }
                                                            is RestoreResult.Failed -> {
                                                                restoreError = "No se pudo restaurar el respaldo."
                                                                feedback.error("No se pudo restaurar el respaldo")
                                                            }
                                                        }
                                                    }.onFailure { err ->
                                                        restoreError = err.message ?: "Archivo de respaldo inválido."
                                                        feedback.error("Archivo de respaldo inválido")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                BackHandler(enabled = onboardingState.canGoBack) {
                                    onboardingViewModel.goBack()
                                }
                                OnboardingRoute(
                                    onFinished = startupViewModel::resolve,
                                    onRestoreBackup = {
                                        restoreError = null
                                        firstRunRestoreLauncher.launch(arrayOf("application/json", "text/plain"))
                                    },
                                    restoreErrorMessage = restoreError,
                                    darkTheme = darkTheme,
                                    viewModel = onboardingViewModel,
                                )
                            }

                            StartupState.Ready -> {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                }
                                val converterViewModel: ConverterViewModel = koinViewModel()
                                val converterState by converterViewModel.state.collectAsStateWithLifecycle()
                                val dashboardViewModel: DashboardViewModel = koinViewModel()
                                val profileRepository: ProfileRepository = koinInject()
                                val activeProfileConfig: ActiveProfileConfig = koinInject()
                                val baseCurrencyConfig: BaseCurrencyConfig = koinInject()
                                val onboardingStateRepository: OnboardingStateRepository = koinInject()
                                val profiles by profileRepository.getActive().collectAsStateWithLifecycle(initialValue = emptyList())
                                val activeProfileId by activeProfileConfig.activeProfileIdFlow.collectAsStateWithLifecycle()
                                val profileScope = rememberCoroutineScope()
                                val visibleDrafts = pendingBankDrafts.filter { it.profileId == null || it.profileId == activeProfileId }
                                val profileOptions = remember(profiles) {
                                    profiles.map { profile ->
                                        DashboardProfileOption(
                                            id = profile.id,
                                            name = profile.name,
                                            defaultCurrency = profile.defaultCurrency.value,
                                            isDefault = profile.id == Profile.DEFAULT_PROFILE_ID,
                                        )
                                    }
                                }
                                val ratesStrip = DashboardRatesStrip(
                                    bcvUsd = converterState.rates.bcvUsdFormatted,
                                    bcvEur = converterState.rates.bcvEurFormatted,
                                    usdt = converterState.rates.usdtFormatted,
                                    bcvUsdRate = converterState.rates.bcvUsd,
                                    bcvEurRate = converterState.rates.bcvEur,
                                    usdtRate = converterState.rates.usdt,
                                )

                                var pendingExportHandler by remember { mutableStateOf<(((String) -> Boolean) -> Unit)?>(null) }
                                var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
                                var showExportEncryptionSheet by remember { mutableStateOf(false) }
                                var pendingCsvExportHandler by remember { mutableStateOf<(((String) -> Boolean) -> Unit)?>(null) }
                                val restoreBackupUseCase: RestoreBackupUseCase = koinInject()
                                var pendingImportHandler by remember { mutableStateOf<((String, Boolean) -> Unit)?>(null) }
                                var pendingEncryptedImportPayload by remember { mutableStateOf<String?>(null) }
                                var pendingEncryptedImportCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
                                var encryptedImportError by remember { mutableStateOf<String?>(null) }

                                val exportLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.CreateDocument("application/json"),
                                ) { uri ->
                                    val handler = pendingExportHandler
                                    val passphrase = pendingExportPassphrase
                                    pendingExportHandler = null
                                    pendingExportPassphrase = null
                                    if (uri != null && handler != null) {
                                        handler { json ->
                                            runCatching {
                                                val payload = if (!passphrase.isNullOrEmpty()) {
                                                    backupCrypto.encrypt(json, passphrase)
                                                } else {
                                                    json
                                                }
                                                contentResolver.openOutputStream(uri)?.use { stream ->
                                                    stream.write(payload.toByteArray(Charsets.UTF_8))
                                                } != null
                                            }.onSuccess { ok ->
                                                if (ok) {
                                                    feedback.success(
                                                        if (!passphrase.isNullOrEmpty()) "Respaldo cifrado guardado" else "Respaldo guardado",
                                                    )
                                                }
                                            }.getOrDefault(false)
                                        }
                                    }
                                }

                                val csvExportLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.CreateDocument("text/csv"),
                                ) { uri ->
                                    val handler = pendingCsvExportHandler
                                    pendingCsvExportHandler = null
                                    if (uri != null && handler != null) {
                                        handler { csv ->
                                            runCatching {
                                                contentResolver.openOutputStream(uri)?.use { stream ->
                                                    stream.write(csv.toByteArray(Charsets.UTF_8))
                                                } != null
                                            }.getOrDefault(false)
                                        }
                                    }
                                }

                                val importLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.OpenDocument(),
                                ) { uri ->
                                    val handler = pendingImportHandler
                                    pendingImportHandler = null
                                    if (uri != null && handler != null) {
                                        val content = runCatching {
                                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                                        }.getOrNull()
                                        if (content != null) {
                                            if (backupCrypto.isEncrypted(content)) {
                                                encryptedImportError = null
                                                pendingEncryptedImportPayload = content
                                                pendingEncryptedImportCallback = { decryptedJson ->
                                                    confirmRestoreIfNeeded(decryptedJson, restoreBackupUseCase, { feedback.error(it) }) { confirmed ->
                                                        handler(decryptedJson, confirmed)
                                                        dashboardViewModel.retry()
                                                        NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                    }
                                                }
                                            } else {
                                                confirmRestoreIfNeeded(content, restoreBackupUseCase, { feedback.error(it) }) { confirmed ->
                                                    handler(content, confirmed)
                                                    dashboardViewModel.retry()
                                                    NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                }
                                            }
                                        }
                                    }
                                }

                                NoMoneyShell(
                                    dashboard = { onAddEntry, onQuickAction, onConfirmBankDraft, onEntryClick, onSeeAllTransactions, onOpenConverter, onOpenAccounts, onOpenPendingDrafts ->
                                        DashboardRoute(
                                            onAddEntry = onAddEntry,
                                            onQuickAction = onQuickAction,
                                            onEntryClick = onEntryClick,
                                            onSeeAllTransactions = onSeeAllTransactions,
                                            onOpenConverter = onOpenConverter,
                                            onOpenAccounts = onOpenAccounts,
                                            onTogglePrivacy = appPreferences::togglePrivacyHidden,
                                            pagoMovilProfiles = pagoMovilProfiles.map { pm ->
                                                DashboardPagoMovilItem(
                                                    alias = pm.alias,
                                                    bank = pm.bank,
                                                    phone = pm.phone,
                                                    documentId = pm.documentId,
                                                )
                                            },
                                            onCopyText = { text ->
                                                copyToClipboard(text)
                                                feedback.success("Pago Móvil copiado")
                                            },
                                            onOpenPendingDrafts = onOpenPendingDrafts,
                                            pendingBankDrafts = visibleDrafts.map { draft ->
                                                DashboardBankDraftItem(
                                                    id = draft.id,
                                                    bankName = draft.bankName,
                                                    mode = draft.mode,
                                                    amount = draft.amount,
                                                    currency = draft.currency,
                                                    note = draft.note,
                                                )
                                            },
                                            onConfirmBankDraft = { draft ->
                                                onConfirmBankDraft(
                                                    draft.id,
                                                    draft.mode,
                                                    draft.amount,
                                                    draft.currency,
                                                    draft.bankName,
                                                    draft.note,
                                                )
                                            },
                                            onDismissBankDraft = discardDraft,
                                            ratesStrip = ratesStrip,
                                            profiles = profileOptions,
                                            activeProfileId = activeProfileId,
                                            onSelectProfile = { chosenId ->
                                                appPreferences.setActiveProfileId(chosenId)
                                                activeProfileConfig.selectProfile(chosenId)
                                                dashboardViewModel.retry()
                                            },
                                            onCreateProfile = { name, currency ->
                                                val newId = "profile-${Clock.System.now().toEpochMilliseconds()}"
                                                profileScope.launch {
                                                    profileRepository.create(
                                                        Profile(
                                                            id = newId,
                                                            name = name,
                                                            defaultCurrency = CurrencyCode(currency),
                                                        ),
                                                    )
                                                    appPreferences.setActiveProfileId(newId)
                                                    activeProfileConfig.selectProfile(newId)
                                                    dashboardViewModel.retry()
                                                    NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                    feedback.success("Perfil creado")
                                                }
                                            },
                                            onArchiveProfile = { profileId ->
                                                profileScope.launch {
                                                    profileRepository.archive(profileId)
                                                    if (activeProfileId == profileId) {
                                                        appPreferences.setActiveProfileId(Profile.DEFAULT_PROFILE_ID)
                                                        activeProfileConfig.selectProfile(Profile.DEFAULT_PROFILE_ID)
                                                        dashboardViewModel.retry()
                                                    }
                                                    NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                    feedback.delete("Perfil archivado")
                                                }
                                            },
                                            loadingContent = { StartupLoading(active = true) },
                                            viewModel = dashboardViewModel,
                                        )
                                    },
                                    movements = { onEntryClick, onBack ->
                                        TransactionsListRoute(onEntryClick = onEntryClick, onBack = onBack)
                                    },
                                    settings = {
                                        SettingsRoute(
                                            localIntelligenceContent = { LocalIntelligenceSettings(koinInject<LocalIntelligenceManager>()) },
                                            themeMode = themeMode,
                                            onThemeModeSelected = appPreferences::setThemeMode,
                                            feedbackSoundStyle = feedbackSoundStyle,
                                            onFeedbackSoundStyleSelected = { style ->
                                                appPreferences.setFeedbackSoundStyle(style)
                                                feedback.previewSoundStyle(style)
                                            },
                                            systemToneName = systemToneName,
                                            onPickSystemTone = {
                                                val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Elegir tono de confirmación")
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                                    val existing = systemToneUri?.let { Uri.parse(it) }
                                                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                                                }
                                                systemTonePickerLauncher.launch(pickerIntent)
                                            },
                                            onBaseCurrencySelected = { code ->
                                                val currency = CurrencyCode(code)
                                                baseCurrencyConfig.baseCurrency = currency
                                                profileScope.launch {
                                                    onboardingStateRepository.persistBaseCurrency(currency)
                                                    dashboardViewModel.retry()
                                                    NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                    feedback.success("Moneda principal: $code")
                                                }
                                            },
                                            widgetPresets = widgetPresets,
                                            onWidgetPresetSaved = { index, preset ->
                                                appPreferences.updateWidgetPreset(index, preset)
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                            },
                                            security = SettingsSecurityUiState(
                                                lockEnabled = securitySettings.lockEnabled,
                                                biometricEnabled = securitySettings.biometricEnabled,
                                                pinConfigured = securitySettings.pinConfigured,
                                                hideInRecents = securitySettings.hideInRecents,
                                                databaseEncrypted = securitySettings.databaseEncrypted,
                                            ),
                                            onToggleLock = securityStorage::setLockEnabled,
                                            onSavePin = { pin ->
                                                securityStorage.setPin(pin)
                                                securityStorage.setLockEnabled(true)
                                                feedback.success("PIN guardado")
                                            },
                                            onToggleBiometric = securityStorage::setBiometricEnabled,
                                            onToggleHideInRecents = securityStorage::setHideInRecents,
                                            notificationListenerEnabled = notificationAccessGranted,
                                            onOpenNotificationListenerSettings = {
                                                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                            },
                                            microphonePermissionGranted = microphoneGranted,
                                            onRequestMicrophonePermission = {
                                                if (!microphoneGranted) {
                                                    recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            onOpenGlyphToysManager = {
                                                val glyphIntent = Intent().setComponent(
                                                    ComponentName(
                                                        "com.nothing.thirdparty",
                                                        "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity",
                                                    ),
                                                )
                                                runCatching { startActivity(glyphIntent) }.onFailure {
                                                    feedback.error("Gestor de Glyph Toys no disponible en este equipo")
                                                }
                                            },
                                            onPreviewGlyphAnimation = { key ->
                                                val visual = when (key) {
                                                    "VOICE" -> GlyphVisualState.VOICE_RECORDING
                                                    "PROCESS" -> GlyphVisualState.VOICE_PROCESSING
                                                    "DRAFT" -> GlyphVisualState.VOICE_DRAFT_READY
                                                    "SAVED" -> GlyphVisualState.TRANSACTION_SAVED
                                                    "ERROR" -> GlyphVisualState.VOICE_ERROR
                                                    "BANK" -> GlyphVisualState.NOTIF_BANK
                                                    "PENDING" -> GlyphVisualState.PAYMENT_PENDING
                                                    "BUDGET" -> GlyphVisualState.NOTIF_BUDGET
                                                    "GOAL" -> GlyphVisualState.NOTIF_GOAL
                                                    "DUE" -> GlyphVisualState.NOTIF_DUE
                                                    else -> GlyphVisualState.IDLE
                                                }
                                                NoMoneyAppGlyphController.playTemporaryAnimation(
                                                    context = applicationContext,
                                                    state = visual,
                                                    durationMs = GlyphMatrixShaderRenderer.durationMs(visual),
                                                    budgetPercent = if (visual == GlyphVisualState.NOTIF_BUDGET) 75 else null,
                                                )
                                            },
                                        )
                                    },
                                    categories = { onEditCategory, onCreateCategory ->
                                        CategoriesRoute(
                                            onEditCategory = onEditCategory,
                                            onCreateCategory = onCreateCategory,
                                        )
                                    },
                                    sources = { onAddClick, onEditSource ->
                                        SourcesFeatureRoute(onAddClick = onAddClick, onEditSource = onEditSource)
                                    },
                                    categoryForm = { categoryId, creationKind, onClose, onSaved ->
                                        CategoryEditRoute(
                                            categoryId = categoryId,
                                            creationKind = creationKind,
                                            onClose = onClose,
                                            onSaved = {
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                feedback.success(
                                                    if (categoryId == null) "Categoría creada" else "Categoría actualizada",
                                                )
                                                onSaved()
                                            },
                                        )
                                    },
                                    sourceForm = { sourceId, onClose, onSaved ->
                                        SourceEditFeatureRoute(
                                            sourceId = sourceId,
                                            onClose = onClose,
                                            onSaved = {
                                                feedback.success(
                                                    if (sourceId == null) "Fuente creada" else "Fuente actualizada",
                                                )
                                                onSaved()
                                            },
                                        )
                                    },
                                    debt = { onBack, onLegacy, onEdit ->
                                        val debtDailyRate = rememberTrustedDebtDailyRate()
                                        DebtPositionRoute(
                                            onBack = onBack,
                                            onOpenLegacyMovements = onLegacy,
                                            onEditEntry = onEdit,
                                            dailyRate = debtDailyRate,
                                            onSaved = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                            },
                                        )
                                    },
                                    shoppingList = { onBack ->
                                        val shoppingStore = remember {
                                            com.nomoney.android.shell.ShoppingListStore(applicationContext)
                                        }
                                        com.nomoney.android.shell.ShoppingListScreen(
                                            store = shoppingStore,
                                            onBack = onBack,
                                        )
                                    },
                                    transactionDetail = { entryId, onBack, onEdit ->
                                        TransactionDetailRoute(
                                            entryId = entryId,
                                            onBack = onBack,
                                            onEdit = onEdit,
                                            onDeleted = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                feedback.delete("Movimiento eliminado")
                                                onBack()
                                            },
                                        )
                                    },
                                    editTransaction = { entryId, onBack, onSaved ->
                                        val debts: DebtRepository = koinInject()
                                        val records by remember(debts, activeProfileId) {
                                            debts.observe(activeProfileId)
                                        }.collectAsStateWithLifecycle(initialValue = null)
                                        val linked = records?.any { record ->
                                            record.links.any { it.movement.ledgerEntryId == entryId }
                                        }
                                        val refresh = {
                                            dashboardViewModel.retry()
                                            NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                            NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                            feedback.success("Movimiento actualizado")
                                        }
                                        if (linked == true) {
                                            val debtDailyRate = rememberTrustedDebtDailyRate()
                                            DebtPositionRoute(
                                                onBack = onBack,
                                                onOpenLegacyMovements = onBack,
                                                onEditEntry = {},
                                                editEntryId = entryId,
                                                dailyRate = debtDailyRate,
                                                onSaved = refresh,
                                            )
                                        } else if (linked == false) {
                                            EditTransactionRoute(
                                                entryId = entryId,
                                                onBack = onBack,
                                                onSaved = { refresh(); onSaved() },
                                            )
                                        }
                                    },
                                    converter = { onLogAmount ->
                                        RatesConverterRoute(
                                            onLogAmount = onLogAmount,
                                            onCopyText = { text ->
                                                copyToClipboard(text)
                                                feedback.success("Copiado al portapapeles")
                                            },
                                            onShareText = { text -> sharePlainText(text) },
                                            pagoMovilProfiles = pagoMovilProfiles,
                                            onSavePagoMovilProfile = { profile ->
                                                appPreferences.savePagoMovilProfile(profile)
                                                feedback.success("Pago Móvil guardado")
                                            },
                                            onDeletePagoMovilProfile = { id ->
                                                appPreferences.deletePagoMovilProfile(id)
                                                feedback.delete("Pago Móvil eliminado")
                                            },
                                            viewModel = converterViewModel,
                                        )
                                    },
                                    accounts = { initialCurrencyFilter, onCurrencyFilterConsumed ->
                                        val quoteRepo: com.nomoney.exchange.repository.ExchangeRateQuoteRepository = koinInject()
                                        val allQuotes by remember(quoteRepo) {
                                            quoteRepo.getAllQuotes()
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        val freshness = remember { com.nomoney.exchange.domain.RateFreshnessPolicy() }
                                        val nowInstant = remember(allQuotes) {
                                            kotlinx.datetime.Instant.fromEpochMilliseconds(kotlin.time.Clock.System.now().toEpochMilliseconds())
                                        }
                                        val verifiedBcvUsd = remember(allQuotes, nowInstant) {
                                            allQuotes
                                                .filter {
                                                    it.sourceId == "default-bcv" &&
                                                        it.baseCurrency.value == "USD" &&
                                                        it.quoteCurrency.value == "VES" &&
                                                        freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
                                                }
                                                .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
                                                ?.rate
                                        }
                                        val verifiedBcvEur = remember(allQuotes, nowInstant) {
                                            allQuotes
                                                .filter {
                                                    (it.sourceId == "default-eur-bcv" || it.sourceId == "default-bcv") &&
                                                        it.baseCurrency.value == "EUR" &&
                                                        it.quoteCurrency.value == "VES" &&
                                                        freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
                                                }
                                                .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
                                                ?.rate
                                        }
                                        val verifiedUsdt = remember(allQuotes, nowInstant) {
                                            allQuotes
                                                .filter {
                                                    it.sourceId == "default-binance-usdt" &&
                                                        it.baseCurrency.value == "USDT" &&
                                                        it.quoteCurrency.value == "VES" &&
                                                        freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
                                                }
                                                .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
                                                ?.rate
                                        }
                                        AccountsFeatureRoute(
                                            bcvUsdRate = converterState.rates.bcvUsd,
                                            bcvEurRate = converterState.rates.bcvEur,
                                            usdtRate = converterState.rates.usdt,
                                            verifiedBcvUsdRate = verifiedBcvUsd,
                                            verifiedBcvEurRate = verifiedBcvEur,
                                            verifiedUsdtRate = verifiedUsdt,
                                            favoriteAccountId = favoriteAccountId,
                                            onToggleFavorite = appPreferences::toggleFavoriteAccount,
                                            walletAccountIds = walletAccountIds,
                                            onSetAccountWalletFlag = appPreferences::setAccountWalletFlag,
                                            accountVisuals = accountVisuals,
                                            onSetAccountVisual = appPreferences::setAccountVisual,
                                            initialCurrencyFilter = initialCurrencyFilter,
                                            onCurrencyFilterConsumed = onCurrencyFilterConsumed,
                                            onMutated = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                            },
                                        )
                                    },
                                    backup = { onBack ->
                                        BackupFeatureRoute(
                                            onRequestExport = { handler ->
                                                pendingExportHandler = handler
                                                showExportEncryptionSheet = true
                                            },
                                            onRequestCsvExport = { handler ->
                                                pendingCsvExportHandler = handler
                                                csvExportLauncher.launch("nomoney-movimientos.csv")
                                            },
                                            onRequestImport = { handler ->
                                                pendingImportHandler = handler
                                                importLauncher.launch(arrayOf("application/json", "text/plain"))
                                            },
                                            onBack = onBack,
                                        )
                                    },
                                    budgets = { onBack ->
                                        BudgetsFeatureRoute(onBack = onBack)
                                    },
                                    reports = { onBack ->
                                        ReportsFeatureRoute(onBack = onBack)
                                    },
                                    recurring = { onBack ->
                                        RecurringFeatureRoute(
                                            onBack = onBack,
                                            onMutated = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                            },
                                        )
                                    },
                                    goals = { onBack ->
                                        GoalsFeatureRoute(onBack = onBack)
                                    },
                                    pendingDrafts = { onBack, onConfirm ->
                                        PendingDraftsScreen(
                                            drafts = visibleDrafts,
                                            onBack = onBack,
                                            onConfirm = { draft ->
                                                onConfirm(QuickEntryNavRoute(
                                                    mode = draft.mode, amount = draft.amount,
                                                    currency = draft.currency, accountName = draft.bankName,
                                                    note = draft.note, draftId = draft.id,
                                                ))
                                            },
                                            onDiscard = discardDraft,
                                        )
                                    },
                                    statementImport = { onBack ->
                                        StatementImportScreen(onBack = onBack) {
                                            StatementImportPanel(activeProfileId, bankDraftStore)
                                        }
                                    },
                                    assistantChat = { onBack ->
                                        val chatService = remember { GlobalContext.get().get<LocalFinancialChatService>() }
                                        val intelState by GlobalContext.get().get<LocalIntelligenceManager>().state.collectAsStateWithLifecycle()
                                        AssistantChatScreen(
                                            activeProfileId = activeProfileId,
                                            chatService = chatService,
                                            hasActiveLocalModel = intelState.active != null,
                                            onBack = onBack,
                                        )
                                    },
                                    mcpServer = { onBack ->
                                        val mcpController = remember { GlobalContext.get().get<McpServerController>() }
                                        McpServerScreen(
                                            controller = mcpController,
                                            onCopyText = { text ->
                                                val cm = getSystemService(android.content.ClipboardManager::class.java)
                                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("NoMoney MCP", text))
                                            },
                                            onBack = onBack,
                                        )
                                    },
                                    quickEntry = { route, onClose, onSaved ->
                                        val persisted = visibleDrafts.firstOrNull { it.id == route.draftId }
                                        val unavailable = route.draftId != null && persisted == null
                                        val strict = persisted?.source != null || unavailable
                                        val mode = runCatching { QuickEntryMode.valueOf(persisted?.mode ?: route.mode) }
                                            .getOrDefault(QuickEntryMode.EXPENSE)
                                        QuickEntryFeatureRoute(
                                            prefill = QuickEntryPrefill(
                                                mode = mode,
                                                amount = if (unavailable) "" else persisted?.amount ?: route.amount,
                                                currencyCode = if (unavailable) "USD" else persisted?.currency ?: route.currency,
                                                categoryName = route.categoryName,
                                                accountName = if (unavailable) null else route.accountName,
                                                note = if (unavailable) null else persisted?.note ?: route.note,
                                                favoriteAccountId = favoriteAccountId,
                                                review = if (strict) QuickEntryReview(
                                                    draftId = requireNotNull(route.draftId),
                                                    profileId = persisted?.profileId,
                                                    accountId = persisted?.reviewAccountId,
                                                    date = persisted?.reviewDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                                                    currency = persisted?.currency ?: "USD",
                                                    fromStatement = persisted?.source == "STATEMENT",
                                                    categoryId = persisted?.reviewCategoryId,
                                                ) else null,
                                            ),
                                            templates = widgetPresets.map { preset ->
                                                QuickEntryTemplate(
                                                    title = preset.title,
                                                    amount = preset.amount,
                                                    currency = preset.currency,
                                                    categoryName = preset.category,
                                                )
                                            },
                                            onClose = onClose,
                                            onSaved = savedDraftCallback(
                                                route = route,
                                                store = bankDraftStore,
                                                cancelNotification = { BankDraftNotifier.cancel(applicationContext, it) },
                                            ) {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                                feedback.success("Movimiento registrado")
                                                NoMoneyAppGlyphController.playSavedFeedback(applicationContext)
                                                onSaved()
                                            },
                                        )
                                    },
                                    initialLaunchAction = launchActionState.value,
                                )

                                ExportBackupEncryptionSheet(
                                    visible = showExportEncryptionSheet,
                                    onDismiss = {
                                        showExportEncryptionSheet = false
                                        pendingExportHandler = null
                                        pendingExportPassphrase = null
                                    },
                                    onConfirmEncrypted = { passphrase ->
                                        showExportEncryptionSheet = false
                                        pendingExportPassphrase = passphrase
                                        exportLauncher.launch("nomoney-backup-cifrado.json")
                                    },
                                    onConfirmPlaintext = {
                                        showExportEncryptionSheet = false
                                        pendingExportPassphrase = null
                                        exportLauncher.launch("nomoney-backup.json")
                                    },
                                )

                                ImportBackupPassphraseSheet(
                                    visible = pendingEncryptedImportPayload != null,
                                    errorMessage = encryptedImportError,
                                    onDismiss = {
                                        pendingEncryptedImportPayload = null
                                        pendingEncryptedImportCallback = null
                                        encryptedImportError = null
                                    },
                                    onConfirmPassphrase = { passphrase ->
                                        val payload = pendingEncryptedImportPayload ?: return@ImportBackupPassphraseSheet
                                        val decrypted = backupCrypto.decrypt(payload, passphrase)
                                        decrypted.onSuccess { plainJson ->
                                            val cb = pendingEncryptedImportCallback
                                            pendingEncryptedImportPayload = null
                                            pendingEncryptedImportCallback = null
                                            encryptedImportError = null
                                            cb?.invoke(plainJson)
                                        }.onFailure {
                                            encryptedImportError = "Contraseña incorrecta o archivo dañado."
                                            feedback.error("Contraseña incorrecta")
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (lockedState.value && securitySettings.lockEnabled) {
                        val biometricAvailable = remember { canUseBiometrics(this@MainActivity) }
                        SecurityGateOverlay(
                            biometricAvailable = biometricAvailable,
                            biometricEnabled = securitySettings.biometricEnabled,
                            onRequestBiometric = {
                                launchBiometricUnlock(
                                    activity = this@MainActivity,
                                    onAuthenticated = {
                                        lockedState.value = false
                                        feedback.success("Desbloqueado")
                                    },
                                    onError = { msg -> feedback.error(msg) },
                                )
                            },
                            onVerifyPin = { pin -> securityStorage.verifyPin(pin) },
                            onUnlocked = { lockedState.value = false },
                        )
                    }
                    NoMoneyFeedbackBanner(
                        message = activeFeedbackBanner,
                        onDismiss = feedback::dismissBanner,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchActionState.value = parseLaunchAction(intent)
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("NoMoney", text))
    }

    private fun sharePlainText(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(sendIntent, "Compartir"))
    }

    private fun parseLaunchAction(intent: Intent?): Any? {
        if (intent == null) return null
        intent.getStringExtra(NoMoneyAlertNotifier.EXTRA_ALERT_TYPE)?.let { raw ->
            runCatching { ActiveGlyphAlert.valueOf(raw) }.getOrNull()?.let { alert ->
                ActiveGlyphAlertTracker.clear(applicationContext, alert)
            }
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = listOfNotNull(
                intent.getStringExtra(Intent.EXTRA_SUBJECT),
                intent.getStringExtra(Intent.EXTRA_TEXT),
            ).joinToString("\n").trim()
            val parsed = SharedReceiptParser.parse(sharedText)
            if (parsed != null) {
                return QuickEntryNavRoute(
                    mode = parsed.mode,
                    amount = parsed.amount,
                    currency = parsed.currency,
                    accountName = parsed.bankHint,
                    note = parsed.note,
                )
            }
        }
        val target = intent.getStringExtra(EXTRA_LAUNCH_TARGET) ?: return null
        return when (target) {
            TARGET_QUICK_ENTRY -> quickEntryRouteFromIntent(intent)
            TARGET_CONVERTER -> ShellConverterRoute
            TARGET_ACCOUNTS -> ShellAccountsRoute
            else -> null
        }
    }
}

@Composable
private fun StartupFailure(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(NoMoneyTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(NoMoneyTheme.spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = "No se pudieron cargar los datos",
            style = NoMoneyTheme.typography.title.copy(color = NoMoneyTheme.colors.onSurface),
        )
        BasicText(
            text = "Intenta de nuevo. Si el problema persiste, reinicia la aplicación.",
            style = NoMoneyTheme.typography.body.copy(color = NoMoneyTheme.colors.onSurfaceVariant),
        )
        FilledButton(label = "Reintentar", onClick = onRetry)
    }
}

private val debtSuggestionRateMode = com.ionspin.kotlin.bignum.decimal.DecimalMode(
    decimalPrecision = 16,
    roundingMode = com.ionspin.kotlin.bignum.decimal.RoundingMode.ROUND_HALF_TO_EVEN,
    scale = 6L,
)

@Composable
private fun rememberTrustedDebtDailyRate(): (com.nomoney.money.CurrencyCode, com.nomoney.money.CurrencyCode) -> String? {
    val quoteRepo: com.nomoney.exchange.repository.ExchangeRateQuoteRepository = koinInject()
    val allQuotes by remember(quoteRepo) {
        quoteRepo.getAllQuotes()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val freshness = remember { com.nomoney.exchange.domain.RateFreshnessPolicy() }
    val nowInstant = remember(allQuotes) {
        kotlinx.datetime.Instant.fromEpochMilliseconds(kotlin.time.Clock.System.now().toEpochMilliseconds())
    }
    return remember(allQuotes, nowInstant) {
        val bcvUsd = allQuotes
            .filter {
                it.sourceId == "default-bcv" &&
                    it.baseCurrency.value == "USD" &&
                    it.quoteCurrency.value == "VES" &&
                    freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
            }
            .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
            ?.rate
        val bcvEur = allQuotes
            .filter {
                (it.sourceId == "default-eur-bcv" || it.sourceId == "default-bcv") &&
                    it.baseCurrency.value == "EUR" &&
                    it.quoteCurrency.value == "VES" &&
                    freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
            }
            .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
            ?.rate
        val usdt = allQuotes
            .filter {
                it.sourceId == "default-binance-usdt" &&
                    it.baseCurrency.value == "USDT" &&
                    it.quoteCurrency.value == "VES" &&
                    freshness.isEligibleForAccountDisplay(it.verifiedAt, nowInstant)
            }
            .maxByOrNull { it.verifiedAt ?: kotlinx.datetime.Instant.DISTANT_PAST }
            ?.rate

        val quotes = VesQuoteTable(bcvUsd, bcvEur, usdt)
        return@remember { from, to ->
            if (from == to) {
                null
            } else {
                val fromVes = quotes.vesPerUnit(from.value)
                val toVes = quotes.vesPerUnit(to.value)
                if (fromVes == null || toVes == null || toVes <= com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) {
                    null
                } else {
                    fromVes.divide(toVes, debtSuggestionRateMode)
                        .toStringExpanded()
                        .let { raw -> if ('.' in raw) raw.trimEnd('0').trimEnd('.') else raw }
                }
            }
        }
    }
}
