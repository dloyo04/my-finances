package com.nomoney.android.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Backspace
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Fingerprint
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.mascot.NoMoneyEmote
import com.nomoney.ui.mascot.NoMoneyMascot

fun canUseBiometrics(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    val res = manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK,
    )
    return res == BiometricManager.BIOMETRIC_SUCCESS
}

fun launchBiometricUnlock(
    activity: FragmentActivity,
    onAuthenticated: () -> Unit,
    onError: (String) -> Unit = {},
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onAuthenticated()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onError(errString.toString())
                }
            }
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Desbloquear NoMoney")
        .setSubtitle("Usa tu huella o rostro para acceder a tus finanzas")
        .setNegativeButtonText("Usar PIN")
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK,
        )
        .build()
    prompt.authenticate(info)
}

/**
 * Full-screen Nothing OS dot-matrix lock gate covering the app when [lockEnabled] is active.
 * Supports hardware biometric prompt (auto-launched once when enabled) + 4–8 digit PBKDF2 PIN.
 */
@Composable
fun SecurityGateOverlay(
    biometricAvailable: Boolean,
    biometricEnabled: Boolean,
    onRequestBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val feedback = LocalNoMoneyFeedback.current

    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricAvailable, biometricEnabled) {
        if (biometricAvailable && biometricEnabled) {
            onRequestBiometric()
        }
    }

    fun submitPin() {
        if (enteredPin.length < 4) {
            errorText = "Ingresa al menos 4 dígitos"
            feedback.error("Ingresa al menos 4 dígitos")
            return
        }
        if (onVerifyPin(enteredPin)) {
            errorText = null
            enteredPin = ""
            feedback.success("Desbloqueado")
            onUnlocked()
        } else {
            errorText = "PIN incorrecto"
            enteredPin = ""
            feedback.error("PIN incorrecto")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nothingDotMatrixBackground(NoMoneyTheme.isDark)
            .background(colors.background.copy(alpha = 0.85f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = spacing.xl, vertical = spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Spacer(modifier = Modifier.height(spacing.lg))
            NoMoneyMascot(emote = NoMoneyEmote.Resting, contentDescription = "NoMoney", size = 72.dp)
            BasicText(
                text = "NOMONEY",
                style = typography.display.copy(fontSize = 22.sp, color = colors.onSurface),
            )
            BasicText(
                text = errorText ?: "INGRESA TU PIN PARA CONTINUAR",
                style = typography.monoLabel.copy(
                    color = if (errorText != null) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                ),
            )
        }

        // PIN indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dotCount = enteredPin.length.coerceAtLeast(4).coerceAtMost(8)
            repeat(dotCount) { idx ->
                val filled = idx < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) colors.primary else colors.surfaceVariant.copy(alpha = 0.40f))
                        .border(
                            width = 1.dp,
                            color = if (filled) colors.primary else colors.onSurface3.copy(alpha = 0.40f),
                            shape = CircleShape,
                        ),
                )
            }
        }

        // Tactile Nothing OS numeric pad
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg, Alignment.CenterHorizontally),
                ) {
                    row.forEach { digit ->
                        PinDigitKey(
                            label = digit,
                            onClick = {
                                if (enteredPin.length < 8) {
                                    errorText = null
                                    enteredPin += digit
                                }
                            },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.lg, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Bottom-left: Biometrics (if available) or Backspace
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f), CircleShape)
                        .clickable {
                            if (biometricAvailable && biometricEnabled && enteredPin.isEmpty()) {
                                onRequestBiometric()
                            } else if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = if (biometricAvailable && biometricEnabled && enteredPin.isEmpty()) {
                            PhosphorIcons.Regular.Fingerprint
                        } else {
                            PhosphorIcons.Regular.Backspace
                        },
                        contentDescription = "Biometría o borrar",
                        tint = colors.onSurface,
                        size = 24.dp,
                    )
                }

                PinDigitKey(
                    label = "0",
                    onClick = {
                        if (enteredPin.length < 8) {
                            errorText = null
                            enteredPin += "0"
                        }
                    },
                )

                // Bottom-right: Confirm PIN
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.85f), CircleShape)
                        .clickable { submitPin() },
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.Check,
                        contentDescription = "Confirmar PIN",
                        tint = onColorFor(colors.primary),
                        size = 24.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    label: String,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = typography.display.copy(fontSize = 24.sp, color = colors.onSurface),
        )
    }
}
