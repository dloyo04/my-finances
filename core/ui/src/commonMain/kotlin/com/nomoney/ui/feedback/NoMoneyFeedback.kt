package com.nomoney.ui.feedback

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Multi-sensory operation confirmation contract (haptic + subtle tone + toast)
 * provided by the platform composition root so every create, edit, delete,
 * archive, and error action gives immediate tactile confirmation.
 */
interface NoMoneyFeedback {
    fun success(message: String)
    fun delete(message: String)
    fun error(message: String)
}

object NoOpNoMoneyFeedback : NoMoneyFeedback {
    override fun success(message: String) = Unit
    override fun delete(message: String) = Unit
    override fun error(message: String) = Unit
}

val LocalNoMoneyFeedback = staticCompositionLocalOf<NoMoneyFeedback> { NoOpNoMoneyFeedback }
