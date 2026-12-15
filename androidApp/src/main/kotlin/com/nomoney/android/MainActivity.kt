package com.nomoney.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.android.feedback.AndroidNoMoneyFeedback
import com.nomoney.android.preferences.AppPreferences
import com.nomoney.android.shell.AccountsRoute as ShellAccountsRoute
import com.nomoney.android.shell.NoMoneyShell
import com.nomoney.android.shell.ConverterRoute as ShellConverterRoute
import com.nomoney.android.shell.QuickEntryNavRoute
import com.nomoney.android.startup.StartupState
import com.nomoney.android.startup.StartupViewModel
import com.nomoney.android.widget.NoMoneyWidgetUpdater
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.feature.accounts.AccountsRoute as AccountsFeatureRoute
import com.nomoney.feature.backup.BackupRoute as BackupFeatureRoute
import com.nomoney.feature.budgets.BudgetsRoute as BudgetsFeatureRoute
import com.nomoney.feature.categories.CategoriesRoute
import com.nomoney.feature.categories.CategoryEditRoute
import com.nomoney.feature.goals.GoalsRoute as GoalsFeatureRoute
import com.nomoney.feature.ledger.DashboardProfileOption
import com.nomoney.feature.ledger.DashboardRatesStrip
import com.nomoney.feature.ledger.DashboardRoute
import com.nomoney.feature.ledger.DashboardViewModel
import com.nomoney.feature.ledger.EditTransactionRoute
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
import com.nomoney.ui.button.FilledButton
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

/**
 * Main entry Activity and the app's composition root.
 *
 * Applies [NothingSurfaceStyle] and the full-bleed Nothing dot-matrix canvas,
 * hosts the startup gate + shell, handles Storage Access Framework (SAF)
 * backup export/import, and dispatches deep-link intents from Glance widgets.
 */
class MainActivity : ComponentActivity() {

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
    }

    private val launchActionState = mutableStateOf<Any?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchActionState.value = parseLaunchAction(intent)

        setContent {
            val appPreferences: AppPreferences = koinInject()
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val widgetPresets by appPreferences.widgetPresets.collectAsStateWithLifecycle()
            val favoriteAccountId by appPreferences.favoriteAccountId.collectAsStateWithLifecycle()
            val walletAccountIds by appPreferences.walletAccountIds.collectAsStateWithLifecycle()
            val accountVisuals by appPreferences.accountVisuals.collectAsStateWithLifecycle()
            val pagoMovilProfiles by appPreferences.pagoMovilProfiles.collectAsStateWithLifecycle()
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
            }

            val feedback = remember { AndroidNoMoneyFeedback(applicationContext) }
            CompositionLocalProvider(LocalNoMoneyFeedback provides feedback) {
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
                            StartupState.Loading -> Box(modifier = Modifier.fillMaxSize())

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
                                            restoreScope.launch {
                                                val result = runCatching { restoreBackupUseCase(content) }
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
                                var pendingCsvExportHandler by remember { mutableStateOf<(((String) -> Boolean) -> Unit)?>(null) }
                                var pendingImportHandler by remember { mutableStateOf<((String) -> Unit)?>(null) }

                                val exportLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.CreateDocument("application/json"),
                                ) { uri ->
                                    val handler = pendingExportHandler
                                    pendingExportHandler = null
                                    if (uri != null && handler != null) {
                                        handler { json ->
                                            runCatching {
                                                contentResolver.openOutputStream(uri)?.use { stream ->
                                                    stream.write(json.toByteArray(Charsets.UTF_8))
                                                } != null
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
                                            handler(content)
                                            dashboardViewModel.retry()
                                            NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                        }
                                    }
                                }

                                NoMoneyShell(
                                    dashboard = { onAddEntry, onEntryClick, onSeeAllTransactions, onOpenConverter, onOpenAccounts ->
                                        DashboardRoute(
                                            onAddEntry = onAddEntry,
                                            onEntryClick = onEntryClick,
                                            onSeeAllTransactions = onSeeAllTransactions,
                                            onOpenConverter = onOpenConverter,
                                            onOpenAccounts = onOpenAccounts,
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
                                            viewModel = dashboardViewModel,
                                        )
                                    },
                                    movements = { onEntryClick, onBack ->
                                        TransactionsListRoute(onEntryClick = onEntryClick, onBack = onBack)
                                    },
                                    settings = {
                                        SettingsRoute(
                                            themeMode = themeMode,
                                            onThemeModeSelected = appPreferences::setThemeMode,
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
                                        EditTransactionRoute(
                                            entryId = entryId,
                                            onBack = onBack,
                                            onSaved = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                feedback.success("Movimiento actualizado")
                                                onSaved()
                                            },
                                        )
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
                                        AccountsFeatureRoute(
                                            bcvUsdRate = converterState.rates.bcvUsd,
                                            bcvEurRate = converterState.rates.bcvEur,
                                            usdtRate = converterState.rates.usdt,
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
                                            },
                                        )
                                    },
                                    backup = { onBack ->
                                        BackupFeatureRoute(
                                            onRequestExport = { handler ->
                                                pendingExportHandler = handler
                                                exportLauncher.launch("nomoney-backup.json")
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
                                    quickEntry = { route, onClose, onSaved ->
                                        val mode = runCatching { QuickEntryMode.valueOf(route.mode) }
                                            .getOrDefault(QuickEntryMode.EXPENSE)
                                        QuickEntryFeatureRoute(
                                            prefill = QuickEntryPrefill(
                                                mode = mode,
                                                amount = route.amount,
                                                currencyCode = route.currency,
                                                categoryName = route.categoryName,
                                                accountName = route.accountName,
                                                favoriteAccountId = favoriteAccountId,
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
                                            onSaved = {
                                                dashboardViewModel.retry()
                                                NoMoneyWidgetUpdater.updateAllAsync(applicationContext)
                                                feedback.success("Movimiento registrado")
                                                onSaved()
                                            },
                                        )
                                    },
                                    initialLaunchAction = launchActionState.value,
                                )
                            }
                        }
                    }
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
        val target = intent?.getStringExtra(EXTRA_LAUNCH_TARGET) ?: return null
        return when (target) {
            TARGET_QUICK_ENTRY -> QuickEntryNavRoute(
                mode = intent.getStringExtra(EXTRA_QE_MODE) ?: "EXPENSE",
                amount = intent.getStringExtra(EXTRA_QE_AMOUNT) ?: "",
                currency = intent.getStringExtra(EXTRA_QE_CURRENCY) ?: "USD",
                categoryName = intent.getStringExtra(EXTRA_QE_CATEGORY),
                accountName = intent.getStringExtra(EXTRA_QE_ACCOUNT),
            )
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
