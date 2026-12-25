package com.nomoney.ui.modal

import androidx.compose.runtime.Composable

/**
 * Intercepts the platform system back gesture/button while an in-composition modal
 * overlay (bottom sheet, alert dialog, or full-screen form) is visible, closing the
 * overlay instead of popping the underlying screen or exiting the app.
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
