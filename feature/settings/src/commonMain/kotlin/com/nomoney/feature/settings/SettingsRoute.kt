package com.nomoney.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The container half: resolves the ViewModel and hands its state to
 * [SettingsScreen]. Same container/presentational split every other feature
 * module in this repo uses.
 *
 * It takes no navigation callbacks at all, which is the whole shape of this
 * screen: it is a leaf. Everything reachable from the "Más" menu is reachable
 * from the menu, not from here — see [SettingsScreen]'s own note on why this
 * is not a second copy of it.
 */
@Composable
fun SettingsRoute(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeSelected: (AppThemeMode) -> Unit = {},
    feedbackSoundStyle: FeedbackSoundStyle = FeedbackSoundStyle.NOTHING_CHIME,
    onFeedbackSoundStyleSelected: (FeedbackSoundStyle) -> Unit = {},
    systemToneName: String? = null,
    onPickSystemTone: () -> Unit = {},
    onBaseCurrencySelected: (String) -> Unit = {},
    widgetPresets: List<WidgetPresetItem> = emptyList(),
    onWidgetPresetSaved: (index: Int, preset: WidgetPresetItem) -> Unit = { _, _ -> },
    security: SettingsSecurityUiState = SettingsSecurityUiState(),
    onToggleLock: (Boolean) -> Unit = {},
    onSavePin: (String) -> Unit = {},
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleHideInRecents: (Boolean) -> Unit = {},
    notificationListenerEnabled: Boolean = false,
    onOpenNotificationListenerSettings: () -> Unit = {},
    microphonePermissionGranted: Boolean = false,
    onRequestMicrophonePermission: () -> Unit = {},
    onOpenGlyphToysManager: () -> Unit = {},
    onPreviewGlyphAnimation: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
    localIntelligenceContent: (@Composable () -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SettingsScreen(
        state = state,
        themeMode = themeMode,
        onThemeModeSelected = onThemeModeSelected,
        feedbackSoundStyle = feedbackSoundStyle,
        onFeedbackSoundStyleSelected = onFeedbackSoundStyleSelected,
        systemToneName = systemToneName,
        onPickSystemTone = onPickSystemTone,
        onBaseCurrencySelected = onBaseCurrencySelected,
        widgetPresets = widgetPresets,
        onWidgetPresetSaved = onWidgetPresetSaved,
        security = security,
        onToggleLock = onToggleLock,
        onSavePin = onSavePin,
        onToggleBiometric = onToggleBiometric,
        onToggleHideInRecents = onToggleHideInRecents,
        notificationListenerEnabled = notificationListenerEnabled,
        onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
        microphonePermissionGranted = microphonePermissionGranted,
        onRequestMicrophonePermission = onRequestMicrophonePermission,
        onOpenGlyphToysManager = onOpenGlyphToysManager,
        onPreviewGlyphAnimation = onPreviewGlyphAnimation,
        modifier = modifier,
        localIntelligenceContent = localIntelligenceContent,
    )
}
