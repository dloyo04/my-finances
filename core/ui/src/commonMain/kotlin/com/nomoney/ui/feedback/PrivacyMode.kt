package com.nomoney.ui.feedback

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Global privacy flag provided by the composition root so the Dashboard eye toggle
 * consistently masks monetary amounts across Dashboard, Accounts, Movements, and Reports.
 */
val LocalPrivacyHidden = staticCompositionLocalOf { false }
